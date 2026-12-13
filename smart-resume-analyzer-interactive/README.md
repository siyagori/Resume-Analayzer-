# Smart Resume Analyzer & Job Matcher (Final Interactive Edition)

Complete interactive Java project for VS Code with user-driven inputs, input validation/exception handling, resume/job/skill parsing, candidate scoring, and CSV export.

## Project Structure

```text
smart-resume-analyzer-interactive/
├── src/
│   ├── Main.java
│   ├── Job.java
│   ├── Resume.java
│   ├── MatchResult.java
│   ├── JobParser.java
│   ├── ResumeParser.java
│   ├── SkillExtractor.java
│   ├── EducationExtractor.java
│   └── RandomResumeGenerator.java
├── data/
│   ├── job.txt
│   ├── skills.txt
│   └── resumes/
│       ├── 01_aarav_sharma.txt
│       └── 02_priya_verma.txt
├── output/
└── README.md
```

## Run in VS Code Terminal

```bash
mkdir -p out && javac -d out src/*.java && java -cp out Main
```
