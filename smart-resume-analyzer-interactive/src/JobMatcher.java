import java.util.*;

/** Scores resumes against a job and ranks candidates using configurable weights. */
public class JobMatcher {
    private final SkillExtractor skills;
    private double wSkills = 0.60;
    private double wExperience = 0.25;
    private double wEducation = 0.15;

    public JobMatcher(SkillExtractor skills) {
        this.skills = skills;
    }

    public JobMatcher(SkillExtractor skills, double wSkills, double wExperience, double wEducation) {
        this.skills = skills;
        setWeights(wSkills, wExperience, wEducation);
    }

    public void setWeights(double wSkills, double wExperience, double wEducation) {
        double sum = wSkills + wExperience + wEducation;
        if (sum <= 0) throw new IllegalArgumentException("Weights must sum to a positive number.");
        this.wSkills = wSkills / sum;
        this.wExperience = wExperience / sum;
        this.wEducation = wEducation / sum;
    }

    public double getSkillWeight() { return wSkills; }
    public double getExperienceWeight() { return wExperience; }
    public double getEducationWeight() { return wEducation; }

    public MatchResult match(Resume r, Job j) {
        MatchResult m = new MatchResult();
        m.resume = r;
        for (String s : j.requiredSkills) {
            (r.skills.contains(s) ? m.matched : m.missing).add(s);
        }
        for (String s : r.skills) {
            if (!j.requiredSkills.contains(s)) m.extra.add(s);
        }

        m.skillScore = j.requiredSkills.isEmpty() ? 100 : 100.0 * m.matched.size() / j.requiredSkills.size();
        m.experienceScore = j.minExperience <= 0 ? 100 : Math.min(1.0, r.experienceYears / j.minExperience) * 100;
        m.educationScore = j.minEducationLevel <= 0 || r.educationLevel >= j.minEducationLevel
                ? 100 : 100.0 * r.educationLevel / j.minEducationLevel;

        m.finalScore = round(wSkills * m.skillScore + wExperience * m.experienceScore + wEducation * m.educationScore);
        m.skillScore = round(m.skillScore);
        m.experienceScore = round(m.experienceScore);
        m.educationScore = round(m.educationScore);

        boolean irrelevant = !j.requiredSkills.isEmpty() && m.skillScore < 25;
        m.verdict = irrelevant ? "Weak match"
                : m.finalScore >= 80 ? "Excellent match"
                : m.finalScore >= 60 ? "Good match"
                : m.finalScore >= 40 ? "Partial match" : "Weak match";

        for (String s : m.missing) {
            m.recommendations.add("Learn " + s + " (" + skills.category(s) + ")");
        }
        if (r.experienceYears < j.minExperience) {
            m.recommendations.add(String.format("Gain about %.1f more year(s) of experience (needs %.1f, has %.1f)",
                    j.minExperience - r.experienceYears, j.minExperience, r.experienceYears));
        }
        if (r.educationLevel < j.minEducationLevel) {
            m.recommendations.add("Education: job asks for " + EducationExtractor.LEVEL_NAMES[j.minEducationLevel]
                    + " or higher, resume shows " + EducationExtractor.LEVEL_NAMES[r.educationLevel]);
        }
        return m;
    }

    /** Best candidate first; ties broken by experience. */
    public List<MatchResult> rank(List<Resume> resumes, Job job) {
        List<MatchResult> list = new ArrayList<>();
        for (Resume r : resumes) list.add(match(r, job));
        list.sort((a, b) -> {
            int c = Double.compare(b.finalScore, a.finalScore);
            return c != 0 ? c : Double.compare(b.resume.experienceYears, a.resume.experienceYears);
        });
        return list;
    }

    private static double round(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
