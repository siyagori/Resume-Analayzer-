import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;

/** Extracts name, contact, skills, education and experience from a plain-text resume (file or text). */
public class ResumeParser {
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern PHONE = Pattern.compile("\\+?\\d[\\d\\s().-]{8,}\\d");
    private static final Pattern YEARS = Pattern.compile("(\\d+(?:\\.\\d+)?)\\+?\\s*(?:years?|yrs?)", Pattern.CASE_INSENSITIVE);
    private static final String MON = "(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\.,?\\s+";
    private static final Pattern RANGE = Pattern.compile(
        "(?:" + MON + ")?((?:19|20)\\d{2})\\s*(?:-|–|—|to)\\s*(?:" + MON + ")?((?:19|20)\\d{2}|present|current|now|till date|ongoing)",
        Pattern.CASE_INSENSITIVE);
    private static final String MONTHS = "janfebmaraprmayjunjulaugsepoctnovdec";

    private static final Set<String> EXP_HDR = Set.of("experience", "work experience", "professional experience",
        "employment", "employment history", "work history", "internships", "internship");
    private static final Set<String> EDU_HDR = Set.of("education", "academic background", "academics",
        "qualifications", "educational qualification", "educational qualifications");
    private static final Set<String> OTHER_HDR = Set.of("skills", "technical skills", "key skills", "projects",
        "summary", "objective", "profile", "certifications", "achievements", "awards", "languages", "interests", "contact");

    private final SkillExtractor skillExtractor;

    public ResumeParser(SkillExtractor se) {
        this.skillExtractor = se;
    }

    public Resume parse(Path file) throws IOException {
        return parseLines(Files.readAllLines(file), file.getFileName().toString());
    }

    public Resume parseText(String text, String sourceLabel) {
        return parseLines(Arrays.asList(text.split("\\R")), sourceLabel);
    }

    public Resume parseLines(List<String> lines, String sourceLabel) {
        String text = String.join("\n", lines);
        Resume r = new Resume();
        r.fileName = sourceLabel;

        Map<String, List<String>> sec = new HashMap<>();
        String cur = "header";
        for (String line : lines) {
            String key = line.trim().toLowerCase().replaceAll("[:\\-=_*#\\s]+$", "").replaceAll("^[#*\\s]+", "");
            if (!key.isEmpty() && key.length() <= 35) {
                if (EXP_HDR.contains(key)) { cur = "exp"; continue; }
                if (EDU_HDR.contains(key)) { cur = "edu"; continue; }
                if (OTHER_HDR.contains(key)) { cur = "other"; continue; }
            }
            sec.computeIfAbsent(cur, k -> new ArrayList<>()).add(line);
        }

        r.name = findName(lines);
        Matcher em = EMAIL.matcher(text);
        if (em.find()) r.email = em.group();
        r.phone = findPhone(text);
        r.skills = skillExtractor.extract(text);

        List<String> eduSource = sec.getOrDefault("edu", List.of());
        if (eduSource.stream().noneMatch(l -> EducationExtractor.maxLevel(l) > 0)) eduSource = lines;
        for (String l : eduSource) {
            if (!l.trim().isEmpty() && EducationExtractor.maxLevel(l) > 0) {
                r.education.add(l.trim());
                r.educationLevel = Math.max(r.educationLevel, EducationExtractor.maxLevel(l));
            }
        }

        List<String> expLines = sec.getOrDefault("exp", new ArrayList<>());
        List<String> nonEdu = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : sec.entrySet()) {
            if (!e.getKey().equals("edu")) nonEdu.addAll(e.getValue());
        }
        double stated = 0;
        for (String l : nonEdu) {
            if (l.toLowerCase().contains(" old")) continue;
            Matcher m = YEARS.matcher(l);
            while (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if (v <= 40) stated = Math.max(stated, v);
            }
        }
        double computed = rangeYears(expLines.isEmpty() ? nonEdu : expLines);
        r.experienceYears = Math.round(Math.max(stated, computed) * 10) / 10.0;
        return r;
    }

    private String findName(List<String> lines) {
        for (String l : lines) {
            if (l.toLowerCase().startsWith("name:")) return l.substring(5).trim();
        }
        for (String l : lines) {
            String t = l.trim();
            if (!t.isEmpty()) return (t.contains("@") || t.matches(".*\\d.*")) ? "Unknown" : t;
        }
        return "Unknown";
    }

    private String findPhone(String text) {
        Matcher m = PHONE.matcher(text);
        while (m.find()) {
            int digits = m.group().replaceAll("\\D", "").length();
            if (digits >= 10 && digits <= 13) return m.group().trim();
        }
        return "-";
    }

    private static int month(String m) {
        return m == null ? 0 : MONTHS.indexOf(m.toLowerCase().substring(0, 3)) / 3;
    }

    private double rangeYears(List<String> lines) {
        List<int[]> iv = new ArrayList<>();
        LocalDate now = LocalDate.now();
        for (String l : lines) {
            Matcher m = RANGE.matcher(l);
            while (m.find()) {
                int s = Integer.parseInt(m.group(2)) * 12 + month(m.group(1));
                String end = m.group(4).toLowerCase();
                int e = end.matches("\\d{4}")
                    ? Integer.parseInt(end) * 12 + month(m.group(3))
                    : now.getYear() * 12 + now.getMonthValue() - 1;
                if (e > s) iv.add(new int[]{s, e});
            }
        }
        iv.sort(Comparator.comparingInt(a -> a[0]));
        int total = 0, curS = -1, curE = -1;
        for (int[] a : iv) {
            if (curS < 0) { curS = a[0]; curE = a[1]; }
            else if (a[0] <= curE) curE = Math.max(curE, a[1]);
            else { total += curE - curS; curS = a[0]; curE = a[1]; }
        }
        if (curS >= 0) total += curE - curS;
        return total / 12.0;
    }
}
