package com.grader.model;

import java.util.Collections;
import java.util.List;

/**
 * Represents a student's quiz submission.
 * Encapsulates response lookup so callers do not duplicate bounds checks.
 */
public class Submission {

    private final String student;
    private final List<String> responses;

    /**
     * Creates an immutable submission for a student.
     *
     * @param student   student identifier or name
     * @param responses ordered list of raw answers matching quiz questions
     */
    public Submission(String student, List<String> responses) {
        this.student = student;
        this.responses = responses == null ? Collections.emptyList() : List.copyOf(responses);
    }

    /**
     * Returns the student's name.
     *
     * @return student name
     */
    public String getStudent() {
        return student;
    }

    /**
     * Safely retrieves the response at the given question index, returning an
     * empty string when a student leaves trailing questions unanswered.
     *
     * @param index zero-based question index
     * @return student's response or empty string if absent
     */
    public String responseAt(int index) {
        if (index < 0 || index >= responses.size()) {
            return "";
        }
        String value = responses.get(index);
        return value == null ? "" : value;
    }
}
