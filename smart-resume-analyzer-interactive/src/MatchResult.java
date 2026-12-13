import java.util.*;

/** Result of matching one resume against one job. */
public class MatchResult {
    public Resume resume;
    public double skillScore, experienceScore, educationScore, finalScore;
    public List<String> matched = new ArrayList<>();
    public List<String> missing = new ArrayList<>();
    public List<String> extra = new ArrayList<>();
    public List<String> recommendations = new ArrayList<>();
    public String verdict;
}
