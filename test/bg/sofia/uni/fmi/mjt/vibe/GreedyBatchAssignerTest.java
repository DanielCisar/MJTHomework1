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
class GreedyBatchAssignerTest {

    private static final double DELTA = 1e-9;

    @Mock
    private ScoringStrategy strategy;

    private final ModelRegistry registry = new ModelRegistry();
    private final GreedyBatchAssigner assigner = new GreedyBatchAssigner(registry);

    @Test
    void testTakesBestPairFirstEvenWhenItIsNotOptimal() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 1));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.CODING));
        Prompt p2 = prompt("p2", Set.of(Capability.VISION));
        when(strategy.score(a, p1)).thenReturn(0.90);
        when(strategy.score(b, p1)).thenReturn(0.85);
        when(strategy.score(a, p2)).thenReturn(0.80);

        BatchAssignment result = assigner.routeBatch(List.of(p1, p2), strategy);

        assertEquals(Map.of("p1", "A"), result.promptToModel(), "Greedy gives A to p1 because (p1, A) is the best pair");
        assertEquals(List.of("p2"), result.unassignedPromptIds(), "p2 can only use A, which is already full");
        assertEquals(0.90, result.totalScore(), DELTA, "Only (p1, A) was assigned");
    }

    @Test
    void testRespectsModelCapacity() {
        Model a = register(model("A", Set.of(Capability.CODING), 2));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.CODING));
        Prompt p2 = prompt("p2", Set.of(Capability.CODING));
        Prompt p3 = prompt("p3", Set.of(Capability.CODING));
        when(strategy.score(a, p1)).thenReturn(0.9);
        when(strategy.score(a, p2)).thenReturn(0.8);
        when(strategy.score(a, p3)).thenReturn(0.7);
        when(strategy.score(b, p1)).thenReturn(0.1);
        when(strategy.score(b, p2)).thenReturn(0.1);
        when(strategy.score(b, p3)).thenReturn(0.6);

        BatchAssignment result = assigner.routeBatch(List.of(p1, p2, p3), strategy);

        assertEquals(Map.of("p1", "A", "p2", "A", "p3", "B"), result.promptToModel(),
                "A takes the first two prompts and is then full, so p3 goes to B");
        assertEquals(2.3, result.totalScore(), DELTA, "0.9 + 0.8 + 0.6");
    }

    @Test
    void testBreaksScoreTiesByPromptId() {
        Model a = register(model("A", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.CODING));
        Prompt p2 = prompt("p2", Set.of(Capability.CODING));
        when(strategy.score(a, p1)).thenReturn(0.5);
        when(strategy.score(a, p2)).thenReturn(0.5);

        BatchAssignment result = assigner.routeBatch(List.of(p2, p1), strategy);

        assertEquals(Map.of("p1", "A"), result.promptToModel(), "With equal scores p1 wins because of its id");
        assertEquals(List.of("p2"), result.unassignedPromptIds(), "p2 is left without a model");
    }

    @Test
    void testScoresEachEligiblePairOnceAndSkipsIneligibleOnes() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 1));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt needsVision = prompt("p", Set.of(Capability.VISION));

        assigner.routeBatch(List.of(needsVision), strategy);

        verify(strategy, times(1)).score(a, needsVision);
        verify(strategy, never()).score(b, needsVision);
    }

    @Test
    void testEmptyRegistryLeavesEveryPromptUnassigned() {
        List<Prompt> batch = List.of(prompt("p1", Set.of(Capability.CODING)), prompt("p2", Set.of(Capability.CODING)));

        BatchAssignment result = assigner.routeBatch(batch, strategy);

        assertEquals(Map.of(), result.promptToModel(), "Nothing can be assigned without models");
        assertEquals(List.of("p1", "p2"), result.unassignedPromptIds(), "Every prompt stays unassigned, in input order");
        assertEquals(0.0, result.totalScore(), DELTA, "The total of no assignments is 0");
    }

    @Test
    void testEmptyBatchGivesEmptyAssignment() {
        register(model("A", Set.of(Capability.CODING), 1));

        BatchAssignment result = assigner.routeBatch(List.of(), strategy);

        assertEquals(Map.of(), result.promptToModel(), "An empty batch assigns nothing");
        assertEquals(List.of(), result.unassignedPromptIds(), "An empty batch has nothing unassigned");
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
