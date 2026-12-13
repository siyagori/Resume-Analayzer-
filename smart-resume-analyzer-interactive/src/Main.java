import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * Interactive Smart Resume Analyzer & Job Matcher
 * Supports full user input for skills, job descriptions, resumes (typed/pasted or loaded from files),
 * scoring weights, random resume generation, and CSV export with safe input handling.
 */
public class Main {
    private static final Scanner SC = new Scanner(System.in);

    public static void main(String[] args) throws IOException {
        System.out.println("============================================================");
        System.out.println("        SMART RESUME ANALYZER & JOB MATCHER (INTERACTIVE)   ");
        System.out.println("============================================================");

        SkillExtractor skillExtractor = setupSkillExtractor();
        JobMatcher matcher = new JobMatcher(skillExtractor);
        Job currentJob = null;
        List<Resume> resumes = new ArrayList<>();

        while (true) {
            System.out.println("\n------------------------ MAIN MENU -------------------------");
            System.out.println("Current Job     : " + (currentJob == null ? "[Not set]" : currentJob.title
                    + " (" + currentJob.requiredSkills.size() + " skills, "
                    + currentJob.minExperience + " yrs, "
                    + EducationExtractor.LEVEL_NAMES[currentJob.minEducationLevel] + ")"));
            System.out.println("Loaded Resumes  : " + resumes.size());
            System.out.printf("Scoring Weights : Skills %.0f%% | Experience %.0f%% | Education %.0f%%%n",
                    matcher.getSkillWeight() * 100, matcher.getExperienceWeight() * 100, matcher.getEducationWeight() * 100);
            System.out.println("------------------------------------------------------------");
            System.out.println("1. Enter / Load Job Description");
            System.out.println("2. Add Resume (Type/Paste Resume Details)");
            System.out.println("3. Load Resumes from Folder (.txt files)");
            System.out.println("4. Generate Random Sample Resumes");
            System.out.println("5. Add Custom Skill to Dictionary");
            System.out.println("6. Configure Scoring Weights");
            System.out.println("7. View Loaded Resumes & Clear List");
            System.out.println("8. Run Matching, Show Ranking & Export CSV");
            System.out.println("0. Exit");
            System.out.print("Choose an option: ");

            String choice = SC.nextLine().trim();
            switch (choice) {
                case "1":
                    currentJob = inputJob(skillExtractor);
                    break;
                case "2":
                    Resume manual = inputManualResume(skillExtractor, resumes.size() + 1);
                    resumes.add(manual);
                    System.out.println("Added resume for: " + manual.name
                            + " (Skills: " + manual.skills.size()
                            + ", Exp: " + manual.experienceYears + " yrs, Edu: "
                            + EducationExtractor.LEVEL_NAMES[manual.educationLevel] + ")");
                    break;
                case "3":
                    resumes.addAll(loadResumesFromFolder(skillExtractor));
                    break;
                case "4":
                    generateAndOptionallyLoad(skillExtractor, resumes);
                    break;
                case "5":
                    addCustomSkill(skillExtractor);
                    break;
                case "6":
                    configureWeights(matcher);
                    break;
                case "7":
                    manageResumes(resumes);
                    break;
                case "8":
                    if (currentJob == null) {
                        System.out.println("Please enter or load a Job Description first (Option 1).");
                        break;
                    }
                    if (resumes.isEmpty()) {
                        System.out.println("Please add or load at least one resume first (Options 2, 3, or 4).");
                        break;
                    }
                    runAndExport(currentJob, resumes, matcher);
                    break;
                case "0":
                    System.out.println("Exiting Smart Resume Analyzer. Goodbye!");
                    return;
                default:
                    System.out.println("Invalid option. Please enter a number from 0 to 8.");
            }
        }
    }

    private static int readIntInRange(String prompt, int min, int max, Integer defaultVal) {
        while (true) {
            System.out.print(prompt);
            String raw = SC.nextLine().trim();
            if (raw.isEmpty() && defaultVal != null) {
                return defaultVal;
            }
            try {
                int val = Integer.parseInt(raw);
                if (val < min || val > max) {
                    System.out.println("Please enter a whole number between " + min + " and " + max + ".");
                    continue;
                }
                return val;
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number. Please enter a valid integer.");
            }
        }
    }

    private static double readDoubleMin(String prompt, double minVal, Double defaultVal) {
        while (true) {
            System.out.print(prompt);
            String raw = SC.nextLine().trim();
            if (raw.isEmpty() && defaultVal != null) {
                return defaultVal;
            }
            try {
                double val = Double.parseDouble(raw);
                if (Double.isNaN(val) || Double.isInfinite(val) || val < minVal) {
                    System.out.println("Please enter a valid number >= " + minVal + ".");
                    continue;
                }
                return val;
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number. Please enter a valid decimal or whole number.");
            }
        }
    }

    private static Path readSafePath(String prompt, String defaultPath) {
        while (true) {
            System.out.print(prompt);
            String raw = SC.nextLine().trim();
            String chosen = raw.isEmpty() ? defaultPath : raw;
            try {
                return Paths.get(chosen);
            } catch (InvalidPathException ex) {
                System.out.println("Invalid file/folder path: " + chosen + ". Please try again.");
            }
        }
    }

    private static SkillExtractor setupSkillExtractor() throws IOException {
        System.out.println("\n[Step 1] Skill Dictionary Setup");
        System.out.println("1. Load skills from file (default: data/skills.txt)");
        System.out.println("2. Enter skills manually via user input");
        int opt = readIntInRange("Choose [1/2, default 1]: ", 1, 2, 1);

        if (opt == 2) {
            SkillExtractor se = new SkillExtractor(Collections.emptyList());
            System.out.println("Enter skills in format: Skill Name | Category | alias1, alias2");
            System.out.println("Type END on a new line when finished:");
            while (true) {
                String line = SC.nextLine().trim();
                if (line.equalsIgnoreCase("END")) break;
                if (line.isEmpty()) continue;
                String[] p = line.split("\\|");
                String name = p[0].trim();
                String cat = p.length > 1 ? p[1].trim() : "General";
                List<String> aliases = new ArrayList<>();
                if (p.length > 2) {
                    for (String a : p[2].split(",")) {
                        if (!a.trim().isEmpty()) aliases.add(a.trim());
                    }
                }
                se.addSkill(name, cat, aliases);
            }
            System.out.println("Loaded " + se.allKnownSkills().size() + " custom skills.");
            return se;
        }

        Path path = readSafePath("Enter path to skills file [default data/skills.txt]: ", "data/skills.txt");
        while (!Files.exists(path) || Files.isDirectory(path)) {
            System.out.println("File not found (" + path + ").");
            path = readSafePath("Enter a valid skills file path [default data/skills.txt]: ", "data/skills.txt");
        }
        SkillExtractor se = new SkillExtractor(path);
        System.out.println("Loaded " + se.allKnownSkills().size() + " skills from " + path);
        return se;
    }

    private static Job inputJob(SkillExtractor se) throws IOException {
        System.out.println("\n--- Job Description Input ---");
        System.out.println("1. Enter Job details interactively");
        System.out.println("2. Paste full Job Description text");
        System.out.println("3. Load Job Description from a file");
        int mode = readIntInRange("Choose [1/2/3]: ", 1, 3, null);

        JobParser parser = new JobParser(se);

        if (mode == 3) {
            Path jobPath = readSafePath("Enter job file path [default data/job.txt]: ", "data/job.txt");
            if (!Files.exists(jobPath) || Files.isDirectory(jobPath)) {
                System.out.println("File not found: " + jobPath);
                return null;
            }
            Job j = parser.parse(jobPath);
            printJob(j);
            return j;
        }

        if (mode == 2) {
            System.out.println("Paste the Job Description below. Type END on a new line when done:");
            String text = readMultilineUntilEnd();
            Job j = parser.parseText(text);
            printJob(j);
            return j;
        }

        Job j = new Job();
        System.out.print("Job Title: ");
        String title = SC.nextLine().trim();
        j.title = title.isEmpty() ? "Untitled Job" : title;

        System.out.print("Required Skills (comma-separated, e.g. Java, Spring Boot, SQL, Docker): ");
        String skillsLine = SC.nextLine();
        j.requiredSkills = se.extract(skillsLine);
        for (String rawSkill : skillsLine.split(",")) {
            String trimmed = rawSkill.trim();
            if (!trimmed.isEmpty() && j.requiredSkills.stream().noneMatch(s -> s.equalsIgnoreCase(trimmed))) {
                se.addSkill(trimmed, "Custom", Collections.emptyList());
                j.requiredSkills.add(trimmed);
            }
        }

        j.minExperience = readDoubleMin("Minimum Experience in years (e.g. 2.5 or 0): ", 0.0, 0.0);

        System.out.println("Minimum Education Level:");
        System.out.println("  0 = Not specified | 1 = High School | 2 = Diploma | 3 = Bachelor's | 4 = Master's | 5 = PhD");
        j.minEducationLevel = readIntInRange("Choose level [0-5, default 0]: ", 0, 5, 0);

        printJob(j);
        return j;
    }

    private static Resume inputManualResume(SkillExtractor se, int index) {
        System.out.println("\n--- Add Candidate Resume ---");
        System.out.println("1. Enter fields step-by-step (Name, Email, Phone, Skills, Experience, Education)");
        System.out.println("2. Paste raw resume text");
        int mode = readIntInRange("Choose [1/2]: ", 1, 2, null);

        ResumeParser parser = new ResumeParser(se);

        if (mode == 2) {
            System.out.println("Paste the resume text below. Type END on a new line when finished:");
            String raw = readMultilineUntilEnd();
            return parser.parseText(raw, "user_input_" + index + ".txt");
        }

        Resume r = new Resume();
        r.fileName = "user_input_" + index + ".txt";

        System.out.print("Candidate Full Name: ");
        String name = SC.nextLine().trim();
        r.name = name.isEmpty() ? "Candidate " + index : name;

        System.out.print("Email Address: ");
        String email = SC.nextLine().trim();
        r.email = email.isEmpty() ? "-" : email;

        System.out.print("Phone Number: ");
        String phone = SC.nextLine().trim();
        r.phone = phone.isEmpty() ? "-" : phone;

        System.out.print("Candidate Skills (comma-separated): ");
        String skillsInput = SC.nextLine();
        r.skills = se.extract(skillsInput);
        for (String rawSkill : skillsInput.split(",")) {
            String trimmed = rawSkill.trim();
            if (!trimmed.isEmpty() && r.skills.stream().noneMatch(s -> s.equalsIgnoreCase(trimmed))) {
                r.skills.add(trimmed);
            }
        }

        r.experienceYears = readDoubleMin("Total Experience (in years, e.g. 3.5 or 0 for fresher): ", 0.0, 0.0);

        System.out.println("Highest Education Level:");
        System.out.println("  0 = Not specified | 1 = High School | 2 = Diploma | 3 = Bachelor's | 4 = Master's | 5 = PhD");
        r.educationLevel = readIntInRange("Choose level [0-5, default 0]: ", 0, 5, 0);

        System.out.print("Degree / Institution details (optional): ");
        String eduDetail = SC.nextLine().trim();
        if (!eduDetail.isEmpty()) {
            r.education.add(eduDetail);
            r.educationLevel = Math.max(r.educationLevel, EducationExtractor.maxLevel(eduDetail));
        } else if (r.educationLevel > 0) {
            r.education.add(EducationExtractor.LEVEL_NAMES[r.educationLevel]);
        }

        return r;
    }

    private static List<Resume> loadResumesFromFolder(SkillExtractor se) throws IOException {
        Path dir = readSafePath("Enter resumes directory path [default data/resumes]: ", "data/resumes");
        if (!Files.exists(dir) || !Files.isDirectory(dir)) {
            System.out.println("Directory not found: " + dir);
            return Collections.emptyList();
        }
        ResumeParser parser = new ResumeParser(se);
        List<Resume> loaded = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path p : files.filter(f -> !Files.isDirectory(f) && f.toString().endsWith(".txt")).sorted().collect(Collectors.toList())) {
                loaded.add(parser.parse(p));
            }
        }
        System.out.println("Loaded " + loaded.size() + " resume(s) from " + dir);
        return loaded;
    }

    private static void generateAndOptionallyLoad(SkillExtractor se, List<Resume> resumes) throws IOException {
        int count = readIntInRange("How many random resumes to generate? [default 5]: ", 1, 500, 5);
        Path dir = readSafePath("Save to directory [default data/resumes]: ", "data/resumes");

        RandomResumeGenerator.generate(count, dir);
        System.out.println(count + " random resumes created in " + dir);

        System.out.print("Load these resumes into the current session now? [Y/n]: ");
        String ans = SC.nextLine().trim();
        if (!ans.equalsIgnoreCase("n")) {
            ResumeParser parser = new ResumeParser(se);
            try (Stream<Path> files = Files.list(dir)) {
                List<Resume> all = new ArrayList<>();
                for (Path p : files.filter(f -> !Files.isDirectory(f) && f.toString().endsWith(".txt")).sorted().collect(Collectors.toList())) {
                    all.add(parser.parse(p));
                }
                resumes.addAll(all);
                System.out.println("Added " + all.size() + " resume(s) from " + dir);
            }
        }
    }

    private static void addCustomSkill(SkillExtractor se) {
        System.out.print("Skill Name (e.g. GraphQL): ");
        String name = SC.nextLine().trim();
        if (name.isEmpty()) {
            System.out.println("Skill name cannot be empty.");
            return;
        }
        System.out.print("Category (e.g. Backend, Cloud, Frontend): ");
        String cat = SC.nextLine().trim();
        System.out.print("Comma-separated aliases (optional, e.g. gql, graph ql): ");
        String aliasLine = SC.nextLine().trim();
        List<String> aliases = new ArrayList<>();
        if (!aliasLine.isEmpty()) {
            for (String a : aliasLine.split(",")) {
                if (!a.trim().isEmpty()) aliases.add(a.trim());
            }
        }
        se.addSkill(name, cat, aliases);
        System.out.println("Added skill '" + name + "' (" + se.category(name) + ") to dictionary.");
    }

    private static void configureWeights(JobMatcher matcher) {
        while (true) {
            double ws = readDoubleMin("Enter Skills weight (e.g. 60): ", 0.0, null);
            double we = readDoubleMin("Enter Experience weight (e.g. 25): ", 0.0, null);
            double wed = readDoubleMin("Enter Education weight (e.g. 15): ", 0.0, null);
            try {
                matcher.setWeights(ws, we, wed);
                System.out.printf("Updated weights -> Skills: %.1f%%, Experience: %.1f%%, Education: %.1f%%%n",
                        matcher.getSkillWeight() * 100, matcher.getExperienceWeight() * 100, matcher.getEducationWeight() * 100);
                return;
            } catch (IllegalArgumentException ex) {
                System.out.println(ex.getMessage() + " Please try again.");
            }
        }
    }

    private static void manageResumes(List<Resume> resumes) {
        if (resumes.isEmpty()) {
            System.out.println("No resumes currently loaded.");
            return;
        }
        for (int i = 0; i < resumes.size(); i++) {
            Resume r = resumes.get(i);
            System.out.printf("%d. %s (%s) | Exp: %.1f yrs | Edu: %s | Skills: %s%n",
                    i + 1, r.name, r.fileName, r.experienceYears,
                    EducationExtractor.LEVEL_NAMES[r.educationLevel],
                    String.join(", ", r.skills));
        }
        System.out.print("Clear all loaded resumes? [y/N]: ");
        if (SC.nextLine().trim().equalsIgnoreCase("y")) {
            resumes.clear();
            System.out.println("All resumes cleared.");
        }
    }

    private static void runAndExport(Job job, List<Resume> resumes, JobMatcher matcher) throws IOException {
        List<MatchResult> ranked = matcher.rank(resumes, job);
        System.out.println();
        printJob(job, matcher);
        printRanking(ranked);
        for (int i = 0; i < ranked.size(); i++) {
            printDetail(i + 1, ranked.get(i));
        }

        System.out.print("Enter output CSV path [default output/ranking.csv, or 'skip']: ");
        String outStr = SC.nextLine().trim();
        if (!outStr.equalsIgnoreCase("skip")) {
            while (true) {
                String target = outStr.isEmpty() ? "output/ranking.csv" : outStr;
                try {
                    Path outPath = Paths.get(target);
                    writeCsv(ranked, outPath);
                    System.out.println("CSV report written to " + outPath);
                    break;
                } catch (InvalidPathException | IOException ex) {
                    System.out.println("Could not write CSV (" + ex.getMessage() + ").");
                    System.out.print("Enter a valid output CSV path [default output/ranking.csv, or 'skip']: ");
                    outStr = SC.nextLine().trim();
                    if (outStr.equalsIgnoreCase("skip")) break;
                }
            }
        }
    }

    private static String readMultilineUntilEnd() {
        StringBuilder sb = new StringBuilder();
        while (true) {
            String line = SC.nextLine();
            if (line.trim().equalsIgnoreCase("END")) break;
            sb.append(line).append("\n");
        }
        return sb.toString();
    }

    static void printJob(Job j) {
        System.out.println("==================== JOB ====================");
        System.out.println("Title             : " + j.title);
        System.out.println("Required skills   : " + String.join(", ", j.requiredSkills));
        System.out.println("Min experience    : " + j.minExperience + " years");
        System.out.println("Min education     : " + EducationExtractor.LEVEL_NAMES[j.minEducationLevel]);
        System.out.println();
    }

    static void printJob(Job j, JobMatcher matcher) {
        System.out.println("==================== JOB ====================");
        System.out.println("Title             : " + j.title);
        System.out.println("Required skills   : " + String.join(", ", j.requiredSkills));
        System.out.println("Min experience    : " + j.minExperience + " years");
        System.out.println("Min education     : " + EducationExtractor.LEVEL_NAMES[j.minEducationLevel]);
        System.out.printf("Weights           : skills %.0f%%, experience %.0f%%, education %.0f%%%n%n",
                matcher.getSkillWeight() * 100, matcher.getExperienceWeight() * 100, matcher.getEducationWeight() * 100);
    }

    static void printRanking(List<MatchResult> ranked) {
        System.out.println("================== RANKING ==================");
        System.out.printf("%-4s %-22s %7s %7s %7s %7s  %s%n", "Rank", "Candidate", "Total", "Skills", "Exp", "Edu", "Verdict");
        int i = 1;
        for (MatchResult m : ranked) {
            System.out.printf("%-4d %-22s %7.1f %7.1f %7.1f %7.1f  %s%n", i++, trim(m.resume.name, 22),
                    m.finalScore, m.skillScore, m.experienceScore, m.educationScore, m.verdict);
        }
        System.out.println();
    }

    static void printDetail(int rank, MatchResult m) {
        Resume r = m.resume;
        System.out.println("---------- #" + rank + " " + r.name + " (" + r.fileName + ") ----------");
        System.out.println("Contact          : " + r.email + " | " + r.phone);
        System.out.println("Skills found     : " + (r.skills.isEmpty() ? "-" : String.join(", ", r.skills)));
        System.out.println("Education        : " + (r.education.isEmpty() ? "-" : String.join(" ; ", r.education))
                + "  [level: " + EducationExtractor.LEVEL_NAMES[r.educationLevel] + "]");
        System.out.println("Experience       : " + r.experienceYears + " years");
        System.out.println("Matched skills   : " + (m.matched.isEmpty() ? "-" : String.join(", ", m.matched)));
        System.out.println("Missing skills   : " + (m.missing.isEmpty() ? "none" : String.join(", ", m.missing)));
        System.out.printf("Score            : %.1f / 100  (%s)%n", m.finalScore, m.verdict);
        if (!m.recommendations.isEmpty()) {
            System.out.println("Recommendations  :");
            for (String s : m.recommendations) System.out.println("   - " + s);
        }
        System.out.println();
    }

    static void writeCsv(List<MatchResult> ranked, Path out) throws IOException {
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        List<String> rows = new ArrayList<>();
        rows.add("rank,file,name,email,total,skills,experience,education,experience_years,verdict,missing_skills");
        int i = 1;
        for (MatchResult m : ranked) {
            Resume r = m.resume;
            rows.add(String.join(",", String.valueOf(i++), q(r.fileName), q(r.name), q(r.email),
                    String.valueOf(m.finalScore), String.valueOf(m.skillScore), String.valueOf(m.experienceScore),
                    String.valueOf(m.educationScore), String.valueOf(r.experienceYears), q(m.verdict),
                    q(String.join("; ", m.missing))));
        }
        Files.write(out, rows);
    }

    private static String q(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }
    private static String trim(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1) + "~"; }
}
