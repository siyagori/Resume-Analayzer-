import java.util.*;

/** Parsed information extracted from one resume (file or user input). */
public class Resume {
    public String fileName;
    public String name = "Unknown";
    public String email = "-";
    public String phone = "-";
    public Set<String> skills = new TreeSet<>();
    public List<String> education = new ArrayList<>();
    public int educationLevel;          // 0 = none found, 1..5 (see EducationExtractor)
    public double experienceYears;
}
