package examples;


public class GradeCalculator {
    public boolean isPassed(int marks) {
        return marks >= 40;
    }

    public String grade(int marks) {
        if (marks < 0 || marks > 100) throw new IllegalArgumentException("Marks out of range");
        if (marks >= 80) return "A";
        if (marks >= 60) return "B";
        return isPassed(marks) ? "C" : "F";
    }
}
