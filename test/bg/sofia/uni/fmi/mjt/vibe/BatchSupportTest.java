package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BatchSupportTest {

    private static final double DELTA = 1e-9;

    @Mock
    private ScoringStrategy strategy;

    private final Model coding = model("coding", Set.of(Capability.CODING), 2);
    private final Model vision = model("vision", Set.of(Capability.VISION), 3);
    private final Prompt needsCoding = prompt("p1", Set.of(Capability.CODING));
    private final Prompt needsVision = prompt("p2", Set.of(Capability.VISION));

    @Test
    void testCandidateListSkipsIneligiblePairs() {
        List<Candidate> candidates = BatchSupport.buildSortedCandidateList(
                List.of(coding, vision), List.of(needsCoding), strategy);

        assertEquals(List.of("p1/coding"), describe(candidates), "The VISION model cannot serve a CODING prompt");
        verify(strategy, never()).score(vision, needsCoding);
    }

    @Test
    void testCandidateListIsSortedForGreedy() {
        Model second = model("second", Set.of(Capability.CODING), 1);
        when(strategy.score(coding, needsCoding)).thenReturn(0.5);
        when(strategy.score(second, needsCoding)).thenReturn(0.5);
        when(strategy.score(vision, needsVision)).thenReturn(0.9);

        List<Candidate> candidates = BatchSupport.buildSortedCandidateList(
                List.of(second, coding, vision), List.of(needsCoding, needsVision), strategy);

        assertEquals(List.of("p2/vision", "p1/coding", "p1/second"), describe(candidates),
                "Candidates should be sorted by score, then prompt id, then model id");
    }

    @Test
    void testCandidateListCarriesTheScore() {
        when(strategy.score(coding, needsCoding)).thenReturn(0.42);

        List<Candidate> candidates = BatchSupport.buildSortedCandidateList(List.of(coding), List.of(needsCoding), strategy);

        assertEquals(0.42, candidates.getFirst().score(), DELTA, "The candidate should keep the strategy's score");
    }

    @Test
    void testCapacityMapUsesModelCapacities() {
        assertEquals(Map.of("coding", 2, "vision", 3), BatchSupport.buildCapacityMap(List.of(coding, vision)),
                "Each model id should map to its capacity");
    }

    @Test
    void testResultListsUnassignedPromptsInInputOrder() {
        Prompt last = prompt("a-last", Set.of(Capability.CODING));
        List<Prompt> prompts = List.of(needsVision, needsCoding, last);

        BatchAssignment result = BatchSupport.buildResult(prompts, Map.of("p1", "coding"), 0.5);

        assertEquals(List.of("p2", "a-last"), result.unassignedPromptIds(),
                "Unassigned prompts should follow the input order, not alphabetical order");
        assertEquals(Map.of("p1", "coding"), result.promptToModel(), "The assignment map should be kept");
        assertEquals(0.5, result.totalScore(), DELTA, "The total score should be kept");
    }

    private static List<String> describe(List<Candidate> candidates) {
        List<String> pairs = new ArrayList<>();
        for (Candidate candidate : candidates) {
            pairs.add(candidate.prompt().id() + "/" + candidate.model().id());
        }
        return pairs;
    }

    private static Model model(String id, Set<Capability> capabilities, int capacity) {
        return new Model(id, capabilities, new BigDecimal("1.00"), 100, 10_000, 0.5, capacity);
    }

    private static Prompt prompt(String id, Set<Capability> required) {
        return new Prompt(id, required, 100, new BigDecimal("10.00"), 1000);
    }
}
