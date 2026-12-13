import java.util.*;
import java.util.regex.*;

/** Detects education level: 1 High School, 2 Diploma, 3 Bachelor, 4 Master, 5 PhD. */
public class EducationExtractor {
    public static final String[] LEVEL_NAMES = {
        "Not specified", "High School", "Diploma", "Bachelor's", "Master's", "PhD"
    };
    private static final Pattern[] P = new Pattern[6];
    static {
        P[1] = make("high school|12th|hsc|ssc|secondary school");
        P[2] = make("diploma");
        P[3] = make("bachelors?|b\\.?\s?tech|b\\.?\s?sc|bca|b\\.e|b\\.s|b\\.?\s?com|undergraduate");
        P[4] = make("masters?|m\\.?\s?tech|m\\.?\s?sc|mba|mca|m\\.e|m\\.s|postgraduate");
        P[5] = make("ph\\.?\s?d|doctorate");
    }

    private static Pattern make(String alt) {
        return Pattern.compile("(?<![A-Za-z])(?:" + alt + ")(?![A-Za-z])", Pattern.CASE_INSENSITIVE);
    }

    /** All education levels mentioned in the text. */
    public static Set<Integer> levels(String text) {
        Set<Integer> s = new TreeSet<>();
        for (int i = 1; i <= 5; i++) {
            if (P[i].matcher(text).find()) s.add(i);
        }
        return s;
    }

    public static int maxLevel(String text) {
        Set<Integer> s = levels(text);
        return s.isEmpty() ? 0 : Collections.max(s);
    }

    /** For job ads like "Bachelor's or Master's" the lowest level is the real requirement. */
    public static int minLevel(String text) {
        Set<Integer> s = levels(text);
        return s.isEmpty() ? 0 : Collections.min(s);
    }
}
