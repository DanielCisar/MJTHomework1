package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CandidateTest {
    private final Prompt p1 = prompt("p1");
    private final Prompt p2 = prompt("p2");
    private final Model a = model("a");
    private final Model b = model("b");

    @Test
    void testHigherScoreComesFirst() {
        Candidate high = new Candidate(p2, b, 0.9);
        Candidate low = new Candidate(p1, a, 0.1);

        assertTrue(high.compareTo(low) < 0, "A higher score should come first, whatever the ids");
    }

    @Test
    void testEqualScoresAreOrderedByPromptId() {
        Candidate first = new Candidate(p1, b, 0.5);
        Candidate second = new Candidate(p2, a, 0.5);

        assertTrue(first.compareTo(second) < 0, "With equal scores p1 should come before p2");
    }

    @Test
    void testEqualScoresAndPromptsAreOrderedByModelId() {
        Candidate first = new Candidate(p1, a, 0.5);
        Candidate second = new Candidate(p1, b, 0.5);

        assertTrue(first.compareTo(second) < 0, "With equal score and prompt, model a should come before b");
    }

    @Test
    void testIdenticalCandidatesCompareAsZero() {
        assertEquals(0, new Candidate(p1, a, 0.5).compareTo(new Candidate(p1, a, 0.5)),
                "Candidates with the same score, prompt and model should compare as 0");
    }

    @Test
    void testSortingFollowsGreedyOrder() {
        Candidate p2a = new Candidate(p2, a, 0.5);
        Candidate p1b = new Candidate(p1, b, 0.5);
        Candidate p1a = new Candidate(p1, a, 0.5);
        Candidate best = new Candidate(p2, b, 0.9);
        List<Candidate> candidates = new ArrayList<>(List.of(p2a, p1b, p1a, best));

        Collections.sort(candidates);

        assertEquals(List.of(best, p1a, p1b, p2a), candidates,
                "Order should be score descending, then prompt id, then model id");
    }

    private static Prompt prompt(String id) {
        return new Prompt(id, Set.of(Capability.CODING), 100, new BigDecimal("10.00"), 1000);
    }

    private static Model model(String id) {
        return new Model(id, Set.of(Capability.CODING), new BigDecimal("1.00"), 100, 10_000, 0.5, 1);
    }
}
