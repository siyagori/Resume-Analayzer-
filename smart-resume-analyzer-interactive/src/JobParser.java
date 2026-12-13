import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Turns a job description (file or raw text) into a Job (skills, min experience, min education). */
public class JobParser {
    private static final Pattern YEARS = Pattern.compile("(\\d+(?:\\.\\d+)?)\\+?\\s*(?:years?|yrs?)", Pattern.CASE_INSENSITIVE);
    private final SkillExtractor skillExtractor;

    public JobParser(SkillExtractor se) {
        this.skillExtractor = se;
    }

    public Job parse(Path file) throws IOException {
        return parseLines(Files.readAllLines(file));
    }

    public Job parseText(String text) {
        return parseLines(Arrays.asList(text.split("\\R")));
    }

    public Job parseLines(List<String> lines) {
        String text = String.join("\n", lines);
        Job j = new Job();
        j.title = "Untitled Job";
        for (String l : lines) {
            String t = l.trim();
            if (t.isEmpty()) continue;
            j.title = t.toLowerCase().matches("(job )?title:.*") ? t.substring(t.indexOf(':') + 1).trim() : t;
            break;
        }
        j.requiredSkills = skillExtractor.extract(text);
        Matcher m = YEARS.matcher(text);
        while (m.find()) {
            j.minExperience = Math.max(j.minExperience, Double.parseDouble(m.group(1)));
        }
        j.minEducationLevel = EducationExtractor.minLevel(text);
        return j;
    }
}
