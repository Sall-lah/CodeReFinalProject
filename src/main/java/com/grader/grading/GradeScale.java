package com.grader.grading;

/**
 * Encapsulates letter-grade band thresholds so scoring orchestration does not
 * hardcode magic percentage cutoffs.
 */
public class GradeScale {

    /** Minimum percentage required to earn an A. */
    public static final double GRADE_A_THRESHOLD = 85.0;

    /** Minimum percentage required to earn a B. */
    public static final double GRADE_B_THRESHOLD = 70.0;

    /** Minimum percentage required to earn a C. */
    public static final double GRADE_C_THRESHOLD = 60.0;

    /**
     * Maps a raw percentage score to its corresponding letter grade.
     *
     * @param percentage earned score percentage in the range [0, 100]
     * @return letter grade ("A", "B", "C", or "F")
     */
    public String letterGrade(double percentage) {
        if (percentage >= GRADE_A_THRESHOLD) {
            return "A";
        }
        if (percentage >= GRADE_B_THRESHOLD) {
            return "B";
        }
        if (percentage >= GRADE_C_THRESHOLD) {
            return "C";
        }
        return "F";
    }
}
