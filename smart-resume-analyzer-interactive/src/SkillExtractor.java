import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Finds skills in free text using a skill dictionary (file or user-supplied lines).
 * Dictionary line format:  Canonical Name | Category | alias1, alias2
 */
public class SkillExtractor {
    private final Map<String, List<Pattern>> patterns = new LinkedHashMap<>();
    private final Map<String, String> categories = new HashMap<>();

    private static final String[][] IMPLIES = {
        {"MySQL", "SQL"}, {"PostgreSQL", "SQL"}, {"Oracle", "SQL"}, {"Spring Boot", "Spring"},
        {"Hibernate", "Java"}, {"Spring", "Java"}, {"Django", "Python"}, {"Flask", "Python"},
        {"Pandas", "Python"}, {"React", "JavaScript"}, {"Angular", "TypeScript"}, {"Node.js", "JavaScript"}
    };

    public SkillExtractor(Path file) throws IOException {
        loadLines(Files.readAllLines(file));
    }

    public SkillExtractor(List<String> lines) {
        loadLines(lines);
    }

    public void addSkill(String canonicalName, String category, List<String> extraAliases) {
        String skill = canonicalName.trim();
        if (skill.isEmpty()) return;
        categories.put(skill, (category == null || category.trim().isEmpty()) ? "General" : category.trim());
        List<String> aliases = new ArrayList<>();
        aliases.add(skill);
        if (extraAliases != null) {
            for (String a : extraAliases) {
                if (!a.trim().isEmpty()) aliases.add(a.trim());
            }
        }
        List<Pattern> list = new ArrayList<>();
        for (String a : aliases) list.add(toPattern(a));
        patterns.put(skill, list);
    }

    private void loadLines(List<String> lines) {
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] p = line.split("\\|");
            String skill = p[0].trim();
            String cat = p.length > 1 ? p[1].trim() : "General";
            List<String> aliases = new ArrayList<>();
            if (p.length > 2) {
                for (String a : p[2].split(",")) {
                    if (!a.trim().isEmpty()) aliases.add(a.trim());
                }
            }
            addSkill(skill, cat, aliases);
        }
    }

    /** Whole-word match that also copes with C++, C#, Node.js, "spring boot" / "spring-boot". */
    private static Pattern toPattern(String alias) {
        String[] parts = alias.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append("[\\s-]+");
            sb.append(Pattern.quote(parts[i]));
        }
        return Pattern.compile("(?<![A-Za-z0-9+#.])" + sb + "(?![A-Za-z0-9+#])", Pattern.CASE_INSENSITIVE);
    }

    public Set<String> extract(String text) {
        Set<String> found = new TreeSet<>();
        for (Map.Entry<String, List<Pattern>> e : patterns.entrySet()) {
            for (Pattern p : e.getValue()) {
                if (p.matcher(text).find()) {
                    found.add(e.getKey());
                    break;
                }
            }
        }
        for (String[] imp : IMPLIES) {
            if (found.contains(imp[0]) && patterns.containsKey(imp[1])) {
                found.add(imp[1]);
            }
        }
        return found;
    }

    public String category(String skill) {
        return categories.getOrDefault(skill, "General");
    }

    public Set<String> allKnownSkills() {
        return Collections.unmodifiableSet(patterns.keySet());
    }
}
