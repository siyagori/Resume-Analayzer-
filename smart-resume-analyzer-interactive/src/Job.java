import java.util.*;

/** Requirements extracted from a job description. */
public class Job {
    public String title;
    public Set<String> requiredSkills = new TreeSet<>();
    public double minExperience;        // years
    public int minEducationLevel;       // 0 = not specified
}
