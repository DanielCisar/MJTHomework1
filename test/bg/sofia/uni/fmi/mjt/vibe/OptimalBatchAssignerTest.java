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
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OptimalBatchAssignerTest {

    private static final double DELTA = 1e-9;

    @Mock
    private ScoringStrategy strategy;

    private final ModelRegistry registry = new ModelRegistry();
    private final OptimalBatchAssigner assigner = new OptimalBatchAssigner(registry);

    @Test
    void testFindsAssignmentThatGreedyMisses() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 1));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.CODING));
        Prompt p2 = prompt("p2", Set.of(Capability.VISION));
        when(strategy.score(a, p1)).thenReturn(0.90);
        when(strategy.score(b, p1)).thenReturn(0.85);
        when(strategy.score(a, p2)).thenReturn(0.80);

        BatchAssignment result = assigner.routeBatchOptimal(List.of(p1, p2), strategy);

        assertEquals(Map.of("p1", "B", "p2", "A"), result.promptToModel(),
                "Moving p1 to B frees A for p2 and gives a higher total");
        assertEquals(List.of(), result.unassignedPromptIds(), "Both prompts are served");
        assertEquals(1.65, result.totalScore(), DELTA, "0.85 + 0.80 beats greedy's 0.90");
    }

    @Test
    void testPicksGreedyPreferredSolutionAmongEqualOptima() {
        Model a = register(model("A", Set.of(Capability.VISION, Capability.AUDIO), 1));
        Model b = register(model("B", Set.of(Capability.VISION, Capability.REASONING), 1));
        Model c = register(model("C", Set.of(Capability.REASONING, Capability.AUDIO), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.VISION));
        Prompt p2 = prompt("p2", Set.of(Capability.REASONING));
        Prompt p3 = prompt("p3", Set.of(Capability.AUDIO));
        when(strategy.score(a, p1)).thenReturn(0.5);
        when(strategy.score(b, p1)).thenReturn(0.9);
        when(strategy.score(b, p2)).thenReturn(0.5);
        when(strategy.score(c, p2)).thenReturn(0.3);
        when(strategy.score(a, p3)).thenReturn(0.3);
        when(strategy.score(c, p3)).thenReturn(0.5);

        BatchAssignment result = assigner.routeBatchOptimal(List.of(p1, p2, p3), strategy);

        assertEquals(Map.of("p1", "B", "p2", "C", "p3", "A"), result.promptToModel(),
                "Both {p1=A, p2=B, p3=C} and {p1=B, p2=C, p3=A} sum to 1.5; greedy order prefers (p1, B)");
        assertEquals(1.5, result.totalScore(), DELTA, "The optimum is 1.5");
    }

    @Test
    void testUsesCapacityAboveOne() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 2));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.VISION));
        Prompt p2 = prompt("p2", Set.of(Capability.CODING));
        Prompt p3 = prompt("p3", Set.of(Capability.CODING));
        when(strategy.score(a, p1)).thenReturn(0.90);
        when(strategy.score(a, p2)).thenReturn(0.80);
        when(strategy.score(b, p2)).thenReturn(0.75);
        when(strategy.score(a, p3)).thenReturn(0.70);
        when(strategy.score(b, p3)).thenReturn(0.60);

        BatchAssignment result = assigner.routeBatchOptimal(List.of(p1, p2, p3), strategy);

        assertEquals(Map.of("p1", "A", "p2", "B", "p3", "A"), result.promptToModel(),
                "Sending p2 to B and p3 to A gives 2.35, more than greedy's 2.30");
        assertEquals(2.35, result.totalScore(), DELTA, "0.90 + 0.75 + 0.70");
    }

    @Test
    void testLeavesPromptUnassignedWhenServingItLowersTheTotal() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 1));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.CODING));
        Prompt p2 = prompt("p2", Set.of(Capability.VISION));
        when(strategy.score(a, p1)).thenReturn(1.00);
        when(strategy.score(b, p1)).thenReturn(0.10);
        when(strategy.score(a, p2)).thenReturn(0.10);

        BatchAssignment result = assigner.routeBatchOptimal(List.of(p1, p2), strategy);

        assertEquals(Map.of("p1", "A"), result.promptToModel(), "Serving both would give only 0.20");
        assertEquals(List.of("p2"), result.unassignedPromptIds(), "p2 stays without a model");
        assertEquals(1.0, result.totalScore(), DELTA, "1.00 alone is the maximum");
    }

    @Test
    void testScoresEachEligiblePairOnceAndSkipsIneligibleOnes() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 1));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt needsVision = prompt("p", Set.of(Capability.VISION));

        assigner.routeBatchOptimal(List.of(needsVision), strategy);

        verify(strategy, times(1)).score(a, needsVision);
        verify(strategy, never()).score(b, needsVision);
    }

    @Test
    void testEmptyRegistryLeavesEveryPromptUnassigned() {
        List<Prompt> batch = List.of(prompt("p1", Set.of(Capability.CODING)), prompt("p2", Set.of(Capability.CODING)));

        BatchAssignment result = assigner.routeBatchOptimal(batch, strategy);

        assertEquals(Map.of(), result.promptToModel(), "Nothing can be assigned without models");
        assertEquals(List.of("p1", "p2"), result.unassignedPromptIds(), "Every prompt stays unassigned, in input order");
        assertEquals(0.0, result.totalScore(), DELTA, "The total of no assignments is 0");
    }

    private Model register(Model model) {
        registry.add(model);
        return model;
    }

    private static Model model(String id, Set<Capability> capabilities, int capacity) {
        return new Model(id, capabilities, new BigDecimal("1.00"), 100, 10_000, 0.5, capacity);
    }

    private static Prompt prompt(String id, Set<Capability> required) {
        return new Prompt(id, required, 100, new BigDecimal("10.00"), 1000);
    }
}
