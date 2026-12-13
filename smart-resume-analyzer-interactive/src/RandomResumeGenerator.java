import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Interactive & CLI random resume generator.
 * Creates random plain-text resumes in a user-chosen output directory.
 */
public class RandomResumeGenerator {
    static final String[] FIRST = {"Aarav", "Priya", "Rohan", "Neha", "Karan", "Simran", "Arjun", "Meera", "Vikram",
        "Anjali", "Rahul", "Sneha", "John", "Emma", "Liam", "Olivia", "Noah", "Sophia"};
    static final String[] LAST = {"Sharma", "Verma", "Singh", "Gupta", "Mehta", "Kapoor", "Reddy", "Nair", "Patel",
        "Smith", "Brown", "Wilson", "Taylor", "Clark", "Lewis", "Walker"};
    static final String[] SKILLS = {"Java", "Spring Boot", "Hibernate", "REST API", "MySQL", "PostgreSQL", "SQL",
        "Docker", "Git", "Maven", "JUnit", "Microservices", "Kafka", "AWS", "Agile", "Kubernetes", "React",
        "Python", "Pandas", "Machine Learning", "HTML", "CSS", "JavaScript", "Linux", "Communication"};
    static final String[] DEGREES = {"B.Tech in Computer Science", "BCA", "B.Sc in Information Technology",
        "M.Tech in Software Engineering", "MCA", "MBA", "Diploma in Computer Engineering"};
    static final String[] ROLES = {"Software Engineer", "Backend Developer", "Java Developer", "Data Analyst", "QA Engineer"};

    public static int generate(int count, Path dir) throws IOException {
        Random rnd = new Random();
        Files.createDirectories(dir);
        int year = LocalDate.now().getYear();

        for (int i = 0; i < count; i++) {
            String name = FIRST[rnd.nextInt(FIRST.length)] + " " + LAST[rnd.nextInt(LAST.length)];
            List<String> pool = new ArrayList<>(Arrays.asList(SKILLS));
            Collections.shuffle(pool, rnd);
            String skills = String.join(", ", pool.subList(0, 3 + rnd.nextInt(10)));
            int expYears = rnd.nextInt(11);
            int endEdu = year - expYears;
            String degree = DEGREES[rnd.nextInt(DEGREES.length)];
            String email = name.toLowerCase().replace(" ", ".") + "@example.com";
            String phone = "+91 9" + (100000000 + rnd.nextInt(899999999));

            StringBuilder sb = new StringBuilder();
            sb.append(name).append("\n").append(email).append(" | ").append(phone).append("\n\n");
            sb.append("Skills\n").append(skills).append("\n\n");
            sb.append("Experience\n");
            if (expYears > 0) {
                sb.append(ROLES[rnd.nextInt(ROLES.length)]).append(", Company ").append(rnd.nextInt(90) + 10)
                  .append("    Jan ").append(endEdu).append(" - Present\n");
            } else {
                sb.append("Fresher\n");
            }
            sb.append("\nEducation\n").append(degree).append(", Some University, ")
              .append(endEdu - 4).append(" - ").append(endEdu).append("\n");

            Files.writeString(dir.resolve("random_" + (i + 1) + "_" + name.replace(" ", "_").toLowerCase() + ".txt"), sb.toString());
        }
        return count;
    }

    public static void main(String[] args) throws IOException {
        Scanner sc = new Scanner(System.in);
        int count;
        Path dir;
        if (args.length > 0) {
            count = Integer.parseInt(args[0]);
            dir = Paths.get(args.length > 1 ? args[1] : "data/resumes");
        } else {
            System.out.print("How many random resumes do you want to generate? [default 5]: ");
            String countIn = sc.nextLine().trim();
            count = countIn.isEmpty() ? 5 : Integer.parseInt(countIn);

            System.out.print("Target directory [default data/resumes]: ");
            String dirIn = sc.nextLine().trim();
            dir = Paths.get(dirIn.isEmpty() ? "data/resumes" : dirIn);
        }
        int created = generate(count, dir);
        System.out.println(created + " random resumes created in " + dir);
    }
}
