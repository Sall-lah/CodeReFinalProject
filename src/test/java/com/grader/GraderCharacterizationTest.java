package com.grader;

import com.grader.model.Submission;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Characterization tests that pin the exact legacy behavior of {@link Grader}
 * before any refactoring is performed.
 */
class GraderCharacterizationTest {

    private Grader createSampleGrader() {
        Grader grader = new Grader();
        grader.add(new Question("mc", "2+2?", "4", 10));
        grader.add(new Question("tf", "Java is OO?", "true", 5));
        grader.add(new Question("short", "Capital of France?", "Paris", 15));
        grader.add(new Question("multi", "Even numbers?", "2,4,6", 20));
        return grader;
    }

    @Test
    void sampleSubmissionsMatchLegacyOutput() {
        Grader grader = createSampleGrader();

        String anaReport = grader.report(new Submission("Ana", Arrays.asList("4", "true", "paris", "6,2,4")));
        String budiReport = grader.report(new Submission("Budi", Arrays.asList("3", "true", "London", "2,4")));

        assertEquals("Ana: 50/50 (100.0%) -> A", anaReport);
        assertEquals("Budi: 5/50 (10.0%) -> F", budiReport);
    }

    @Test
    void multipleChoiceIsCaseInsensitive() {
        Grader grader = new Grader();
        grader.add(new Question("mc", "Pick A", "A", 10));

        assertEquals(10, grader.score(new Submission("S1", List.of("a"))));
        assertEquals(0, grader.score(new Submission("S2", List.of("B"))));
    }

    @Test
    void trueFalseIsCaseInsensitive() {
        Grader grader = new Grader();
        grader.add(new Question("tf", "Earth is round?", "true", 5));

        assertEquals(5, grader.score(new Submission("S1", List.of("TRUE"))));
        assertEquals(0, grader.score(new Submission("S2", List.of("false"))));
    }

    @Test
    void shortAnswerTrimsWhitespaceAndIgnoresCase() {
        Grader grader = new Grader();
        grader.add(new Question("short", "Capital of Japan?", "  Tokyo  ", 15));

        assertEquals(15, grader.score(new Submission("S1", List.of("  tokyo "))));
        assertEquals(0, grader.score(new Submission("S2", List.of("Osaka"))));
    }

    @Test
    void multiSelectIsOrderIndependentAndAllOrNothing() {
        Grader grader = new Grader();
        grader.add(new Question("multi", "Primes?", "2,3,5", 20));

        assertEquals(20, grader.score(new Submission("S1", List.of("5,2,3"))));
        assertEquals(0, grader.score(new Submission("S2", List.of("2,3"))));
        assertEquals(0, grader.score(new Submission("S3", List.of("2,3,5,7"))));
    }

    @Test
    void missingResponsesDefaultToEmptyAndScoreZero() {
        Grader grader = createSampleGrader();

        assertEquals(10, grader.score(new Submission("Partial", List.of("4"))));
        assertEquals(0, grader.score(new Submission("Empty", Collections.emptyList())));
    }

    @Test
    void emptyQuizProducesZeroPercentAndGradeF() {
        Grader grader = new Grader();

        assertEquals(0, grader.maxScore());
        assertEquals("Nobody: 0/0 (0.0%) -> F", grader.report(new Submission("Nobody", Collections.emptyList())));
    }

    @Test
    void gradeBandBoundariesMatchLegacyThresholds() {
        Grader grader = new Grader();
        grader.add(new Question("mc", "Q1", "a", 85));
        grader.add(new Question("mc", "Q2", "a", 15));
        assertEquals("A85: 85/100 (85.0%) -> A", grader.report(new Submission("A85", Arrays.asList("a", "x"))));

        Grader bGrader = new Grader();
        bGrader.add(new Question("mc", "Q1", "a", 84));
        bGrader.add(new Question("mc", "Q2", "a", 16));
        assertEquals("B84: 84/100 (84.0%) -> B", bGrader.report(new Submission("B84", Arrays.asList("a", "x"))));

        Grader b70Grader = new Grader();
        b70Grader.add(new Question("mc", "Q1", "a", 70));
        b70Grader.add(new Question("mc", "Q2", "a", 30));
        assertEquals("B70: 70/100 (70.0%) -> B", b70Grader.report(new Submission("B70", Arrays.asList("a", "x"))));

        Grader cGrader = new Grader();
        cGrader.add(new Question("mc", "Q1", "a", 60));
        cGrader.add(new Question("mc", "Q2", "a", 40));
        assertEquals("C60: 60/100 (60.0%) -> C", cGrader.report(new Submission("C60", Arrays.asList("a", "x"))));

        Grader fGrader = new Grader();
        fGrader.add(new Question("mc", "Q1", "a", 59));
        fGrader.add(new Question("mc", "Q2", "a", 41));
        assertEquals("F59: 59/100 (59.0%) -> F", fGrader.report(new Submission("F59", Arrays.asList("a", "x"))));
    }
}
