package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.CapabilityGap;
import bg.sofia.uni.fmi.mjt.vibe.entity.FleetStatistics;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.entity.RoutingResult;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelAlreadyExistsException;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelNotFoundException;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.NoEligibleModelException;
import bg.sofia.uni.fmi.mjt.vibe.scoring.BalancedScoringStrategy;
import bg.sofia.uni.fmi.mjt.vibe.scoring.CheapestScoringStrategy;
import bg.sofia.uni.fmi.mjt.vibe.scoring.FastestScoringStrategy;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VibeOrchestratorTest {

    private static final double DELTA = 1e-4;

    private static final String DEFAULT_COST = "1.00";
    private static final int DEFAULT_LATENCY = 100;
    private static final int DEFAULT_CONTEXT = 100_000;
    private static final double DEFAULT_QUALITY = 0.5;

    private static final int DEFAULT_TOKENS = 100;
    private static final String DEFAULT_MAX_COST = "10.00";
    private static final int DEFAULT_MAX_LATENCY = 1000;

    @Mock
    private ScoringStrategy strategy;

    private final VibeOrchestrator orchestrator = new VibeOrchestrator();
    private final ScoringStrategy cheapest = new CheapestScoringStrategy();

    @Test
    void testRegisterModelReturnsSameInstance() {
        Model model = model("a", Set.of(Capability.CODING), 1);

        assertSame(model, orchestrator.registerModel(model), "registerModel should return the instance passed in");
    }

    @Test
    void testRegisterModelThrowsWhenModelIsNull() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.registerModel(null),
                "Null model should be rejected");
    }

    @Test
    void testRegisterModelThrowsWhenIdAlreadyExists() {
        orchestrator.registerModel(model("a", Set.of(Capability.CODING), 1));
        Model sameId = model("a", Set.of(Capability.VISION), 5);

        assertThrows(ModelAlreadyExistsException.class, () -> orchestrator.registerModel(sameId),
                "A second model with the same id should be rejected");
    }

    @Test
    void testDeregisterModelReturnsRemovedModel() {
        Model model = model("a", Set.of(Capability.CODING), 1);
        orchestrator.registerModel(model);

        assertSame(model, orchestrator.deregisterModel("a"), "deregisterModel should return the removed model");
    }

    @Test
    void testDeregisterModelThrowsWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.deregisterModel(null),
                "Null id should be rejected");
    }

    @Test
    void testDeregisterModelThrowsWhenIdIsBlank() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.deregisterModel("   "),
                "Blank id should be rejected");
    }

    @Test
    void testDeregisterModelThrowsWhenModelIsMissing() {
        assertThrows(ModelNotFoundException.class, () -> orchestrator.deregisterModel("missing"),
                "Removing an unknown id should throw ModelNotFoundException");
    }

    @Test
    void testModelCanBeRegisteredAgainAfterDeregistration() {
        orchestrator.registerModel(model("a", Set.of(Capability.CODING), 1));
        orchestrator.deregisterModel("a");
        Model again = model("a", Set.of(Capability.CODING), 1);

        assertSame(again, orchestrator.registerModel(again), "A removed id should be free to register again");
    }

    @Test
    void testFindEligibleModelsMatchesSpecExample() {
        registerSpecFleet();

        assertEquals(List.of("atlas", "bolt", "pebble"), ids(orchestrator.findEligibleModels(specPrompt())),
                "spark should be excluded because its context window is smaller than the prompt");
    }

    @Test
    void testFindEligibleModelsIsSortedById() {
        orchestrator.registerModel(model("zeta", Set.of(Capability.CODING), 1));
        orchestrator.registerModel(model("Beta", Set.of(Capability.CODING), 1));
        orchestrator.registerModel(model("alpha", Set.of(Capability.CODING), 1));

        assertEquals(List.of("Beta", "alpha", "zeta"),
                ids(orchestrator.findEligibleModels(prompt("p", Set.of(Capability.CODING)))),
                "Eligible models should be sorted by id, case-sensitive (uppercase before lowercase)");
    }

    @Test
    void testFindEligibleModelsReturnsEmptyListWhenNoneIsEligible() {
        orchestrator.registerModel(model("a", Set.of(Capability.CODING), 1));

        assertTrue(orchestrator.findEligibleModels(prompt("p", Set.of(Capability.VISION))).isEmpty(),
                "No model has VISION, so the result should be empty");
    }

    @Test
    void testFindEligibleModelsIsUnmodifiable() {
        Model model = model("a", Set.of(Capability.CODING), 1);
        orchestrator.registerModel(model);
        List<Model> eligible = orchestrator.findEligibleModels(prompt("p", Set.of(Capability.CODING)));

        assertThrows(UnsupportedOperationException.class, () -> eligible.add(model),
                "The returned list should be unmodifiable");
    }

    @Test
    void testFindEligibleModelsThrowsWhenPromptIsNull() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.findEligibleModels(null),
                "Null prompt should be rejected");
    }

    @Test
    void testDeregisteredModelIsNoLongerEligible() {
        orchestrator.registerModel(model("a", Set.of(Capability.CODING), 1));
        orchestrator.deregisterModel("a");

        assertTrue(orchestrator.findEligibleModels(prompt("p", Set.of(Capability.CODING))).isEmpty(),
                "A deregistered model should not be eligible anymore");
    }

    @Test
    void testRouteWithCheapestMatchesSpecExample() {
        registerSpecFleet();

        RoutingResult result = orchestrator.route(specPrompt(), cheapest);

        assertEquals("pebble", result.chosenModel().id(), "Cheapest should choose pebble");
        assertEquals(0.6667, result.score(), DELTA, "pebble's cheapest score should be 0.6667");
        assertEquals(List.of("atlas", "bolt"), ids(result.alternatives()), "Alternatives should be ranked by score");
    }

    @Test
    void testRouteWithFastestMatchesSpecExample() {
        registerSpecFleet();

        RoutingResult result = orchestrator.route(specPrompt(), new FastestScoringStrategy());

        assertEquals("bolt", result.chosenModel().id(), "Fastest should choose bolt");
        assertEquals(0.8333, result.score(), DELTA, "bolt's fastest score should be 0.8333");
        assertEquals(List.of("atlas", "pebble"), ids(result.alternatives()), "Alternatives should be ranked by score");
    }

    @Test
    void testRouteWithBalancedMatchesSpecExample() {
        registerSpecFleet();

        RoutingResult result = orchestrator.route(specPrompt(), new BalancedScoringStrategy());

        assertEquals("atlas", result.chosenModel().id(), "Balanced should choose atlas");
        assertEquals(0.6850, result.score(), DELTA, "atlas's balanced score should be 0.6850");
        assertEquals(List.of("bolt", "pebble"), ids(result.alternatives()), "Alternatives should be ranked by score");
    }

    @Test
    void testRouteBreaksScoreTiesById() {
        orchestrator.registerModel(model("b", Set.of(Capability.CODING), 1));
        orchestrator.registerModel(model("a", Set.of(Capability.CODING), 1));

        RoutingResult result = orchestrator.route(prompt("p", Set.of(Capability.CODING)), cheapest);

        assertEquals("a", result.chosenModel().id(), "With equal scores the smaller id should win");
        assertEquals(List.of("b"), ids(result.alternatives()), "The other model should be the only alternative");
    }

    @Test
    void testRouteThrowsWhenNoModelIsEligible() {
        orchestrator.registerModel(model("a", Set.of(Capability.CODING), 1));
        Prompt vision = prompt("p", Set.of(Capability.VISION));

        assertThrows(NoEligibleModelException.class, () -> orchestrator.route(vision, cheapest),
                "Routing without an eligible model should throw NoEligibleModelException");
    }

    @Test
    void testRouteThrowsWhenPromptIsNull() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.route(null, cheapest),
                "Null prompt should be rejected");
    }

    @Test
    void testRouteThrowsWhenStrategyIsNull() {
        Prompt prompt = prompt("p", Set.of(Capability.CODING));

        assertThrows(IllegalArgumentException.class, () -> orchestrator.route(prompt, null),
                "Null strategy should be rejected");
    }

    @Test
    void testRouteBatchFollowsGreedyAlgorithm() {
        BatchAssignment result = orchestrator.routeBatch(greedyTrap(), strategy);

        assertAssignment(Map.of("p1", "A"), List.of("p2"), 0.90, result);
    }

    @Test
    void testRouteBatchRespectsCapacity() {
        BatchAssignment result = orchestrator.routeBatch(capacityTwoCase(), strategy);

        assertAssignment(Map.of("p1", "A", "p2", "A", "p3", "B"), List.of(), 2.30, result);
    }

    @Test
    void testRouteBatchKeepsUnassignedInInputOrder() {
        BatchAssignment result = orchestrator.routeBatch(unassignedOrderCase(), strategy);

        assertAssignment(Map.of("mid", "A"), List.of("zeta", "alpha"), 0.5, result);
    }

    @Test
    void testRouteBatchWithoutModelsLeavesEveryPromptUnassigned() {
        List<Prompt> batch = List.of(prompt("p1", Set.of(Capability.CODING)), prompt("p2", Set.of(Capability.CODING)));

        assertAssignment(Map.of(), List.of("p1", "p2"), 0.0, orchestrator.routeBatch(batch, cheapest));
    }

    @Test
    void testRouteBatchThrowsWhenPromptsAreNull() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.routeBatch(null, cheapest),
                "Null prompts should be rejected");
    }

    @Test
    void testRouteBatchThrowsWhenPromptsContainNull() {
        List<Prompt> withNull = Arrays.asList(prompt("p", Set.of(Capability.CODING)), null);

        assertThrows(IllegalArgumentException.class, () -> orchestrator.routeBatch(withNull, cheapest),
                "A list containing null should be rejected");
    }

    @Test
    void testRouteBatchThrowsWhenStrategyIsNull() {
        List<Prompt> batch = List.of(prompt("p", Set.of(Capability.CODING)));

        assertThrows(IllegalArgumentException.class, () -> orchestrator.routeBatch(batch, null),
                "Null strategy should be rejected");
    }

    @Test
    void testRouteBatchOptimalBeatsGreedy() {
        BatchAssignment result = orchestrator.routeBatchOptimal(greedyTrap(), strategy);

        assertAssignment(Map.of("p1", "B", "p2", "A"), List.of(), 1.65, result);
    }

    @Test
    void testRouteBatchOptimalBreaksTiesLikeGreedy() {
        BatchAssignment result = orchestrator.routeBatchOptimal(tieBreakCase(), strategy);

        assertAssignment(Map.of("p1", "B", "p2", "C", "p3", "A"), List.of(), 1.5, result);
    }

    @Test
    void testRouteBatchOptimalRespectsCapacity() {
        BatchAssignment result = orchestrator.routeBatchOptimal(capacityTwoCase(), strategy);

        assertAssignment(Map.of("p1", "A", "p2", "B", "p3", "A"), List.of(), 2.35, result);
    }

    @Test
    void testRouteBatchOptimalSkipsUnprofitableAssignment() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 1));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.CODING));
        Prompt p2 = prompt("p2", Set.of(Capability.VISION));
        when(strategy.score(a, p1)).thenReturn(1.00);
        when(strategy.score(b, p1)).thenReturn(0.10);
        when(strategy.score(a, p2)).thenReturn(0.10);

        assertAssignment(Map.of("p1", "A"), List.of("p2"), 1.0, orchestrator.routeBatchOptimal(List.of(p1, p2), strategy));
    }

    @Test
    void testRouteBatchOptimalKeepsUnassignedInInputOrder() {
        BatchAssignment result = orchestrator.routeBatchOptimal(unassignedOrderCase(), strategy);

        assertAssignment(Map.of("mid", "A"), List.of("zeta", "alpha"), 0.5, result);
    }

    @Test
    void testRouteBatchOptimalThrowsWhenPromptsContainNull() {
        List<Prompt> withNull = Arrays.asList(prompt("p", Set.of(Capability.CODING)), null);

        assertThrows(IllegalArgumentException.class, () -> orchestrator.routeBatchOptimal(withNull, cheapest),
                "A list containing null should be rejected");
    }

    @Test
    void testRouteBatchOptimalThrowsWhenStrategyIsNull() {
        List<Prompt> batch = List.of(prompt("p", Set.of(Capability.CODING)));

        assertThrows(IllegalArgumentException.class, () -> orchestrator.routeBatchOptimal(batch, null),
                "Null strategy should be rejected");
    }

    @Test
    void testAnalyzeCapabilityGapsMatchesSpecExample() {
        registerGapFleet();

        assertEquals(List.of(new CapabilityGap(Capability.VISION, 2), new CapabilityGap(Capability.FUNCTION_CALLING, 1)),
                orchestrator.analyzeCapabilityGaps(gapPrompts(), 10),
                "VISION unlocks q1 and q2, FUNCTION_CALLING unlocks q3; q4 is routable and q5 misses two");
    }

    @Test
    void testAnalyzeCapabilityGapsRespectsLimit() {
        registerGapFleet();

        assertEquals(List.of(new CapabilityGap(Capability.VISION, 2)), orchestrator.analyzeCapabilityGaps(gapPrompts(), 1),
                "Only the first gap should be returned when the limit is 1");
    }

    @Test
    void testAnalyzeCapabilityGapsIgnoresCapabilitiesTheFleetHas() {
        registerGapFleet();
        Prompt tooFastForCodeModel = prompt("slow", Set.of(Capability.CODING, Capability.REASONING),
                10_000, "10.0", 450);

        assertTrue(orchestrator.analyzeCapabilityGaps(List.of(tooFastForCodeModel), 10).isEmpty(),
                "REASONING exists in the fleet (m-code), so it is not a gap even if m-lang lacks it");
    }

    @Test
    void testAnalyzeCapabilityGapsIsUnmodifiable() {
        registerGapFleet();
        List<CapabilityGap> gaps = orchestrator.analyzeCapabilityGaps(gapPrompts(), 10);

        assertThrows(UnsupportedOperationException.class, () -> gaps.add(new CapabilityGap(Capability.AUDIO, 1)),
                "The returned list should be unmodifiable");
    }

    @Test
    void testAnalyzeCapabilityGapsThrowsWhenLimitIsZero() {
        List<Prompt> prompts = gapPrompts();

        assertThrows(IllegalArgumentException.class, () -> orchestrator.analyzeCapabilityGaps(prompts, 0),
                "A non-positive limit should be rejected");
    }

    @Test
    void testAnalyzeCapabilityGapsThrowsWhenPromptsAreNull() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.analyzeCapabilityGaps(null, 5),
                "Null prompts should be rejected");
    }

    @Test
    void testAnalyzeCapabilityGapsThrowsWhenPromptsContainNull() {
        List<Prompt> withNull = Arrays.asList(prompt("p", Set.of(Capability.CODING)), null);

        assertThrows(IllegalArgumentException.class, () -> orchestrator.analyzeCapabilityGaps(withNull, 5),
                "A list containing null should be rejected");
    }

    @Test
    void testGetFleetStatisticsComputesAllFields() {
        orchestrator.registerModel(model("atlas", Set.of(Capability.CODING, Capability.REASONING),
                "1.50", 1500, 200_000, 0.95, 1));
        orchestrator.registerModel(model("bolt", Set.of(Capability.CODING, Capability.FUNCTION_CALLING),
                "4.00", 200, 100_000, 0.70, 2));
        orchestrator.registerModel(model("pebble", Set.of(Capability.MULTILINGUAL, Capability.FUNCTION_CALLING),
                "0.50", 2500, 60_000, 0.55, 3));
        List<Prompt> observed = List.of(
                prompt("a", Set.of(Capability.VISION, Capability.CODING)),
                prompt("b", Set.of(Capability.VISION)));

        FleetStatistics statistics = orchestrator.getFleetStatistics(observed);

        assertEquals(3, statistics.totalModels(), "There are three registered models");
        assertEquals(Capability.CODING, statistics.mostCommonCapability(),
                "CODING and FUNCTION_CALLING both appear twice; CODING is declared first");
        assertEquals(Capability.VISION, statistics.mostDemandedCapability(), "VISION is requested twice");
        assertEquals("pebble", statistics.cheapestModelId(), "pebble has the lowest cost");
        assertEquals(120_000.0, statistics.averageContextWindow(), DELTA, "(200000 + 100000 + 60000) / 3");
    }

    @Test
    void testGetFleetStatisticsBreaksCapabilityTiesByDeclarationOrder() {
        orchestrator.registerModel(model("x", Set.of(Capability.AUDIO, Capability.VISION), 1));

        assertEquals(Capability.VISION, orchestrator.getFleetStatistics(List.of()).mostCommonCapability(),
                "VISION is declared before AUDIO, so it wins the tie");
    }

    @Test
    void testGetFleetStatisticsForEmptyFleet() {
        FleetStatistics statistics = orchestrator.getFleetStatistics(List.of());

        assertEquals(0, statistics.totalModels(), "An empty fleet has no models");
        assertNull(statistics.mostCommonCapability(), "An empty fleet has no most common capability");
        assertNull(statistics.mostDemandedCapability(), "No observed prompts means no most demanded capability");
        assertNull(statistics.cheapestModelId(), "An empty fleet has no cheapest model");
        assertEquals(0.0, statistics.averageContextWindow(), DELTA, "An empty fleet has an average of 0");
    }

    @Test
    void testGetFleetStatisticsReflectsRegistrationChanges() {
        orchestrator.registerModel(model("a", Set.of(Capability.CODING), 1));
        orchestrator.registerModel(model("b", Set.of(Capability.CODING), 1));
        orchestrator.deregisterModel("a");

        assertEquals(1, orchestrator.getFleetStatistics(List.of()).totalModels(),
                "Statistics should see registrations and removals made after construction");
    }

    @Test
    void testGetFleetStatisticsThrowsWhenPromptsAreNull() {
        assertThrows(IllegalArgumentException.class, () -> orchestrator.getFleetStatistics(null),
                "Null prompts should be rejected");
    }

    @Test
    void testGetFleetStatisticsThrowsWhenPromptsContainNull() {
        List<Prompt> withNull = Arrays.asList(prompt("p", Set.of(Capability.CODING)), null);

        assertThrows(IllegalArgumentException.class, () -> orchestrator.getFleetStatistics(withNull),
                "A list containing null should be rejected");
    }

    @Test
    void testBatchRoutingSeesModelRegisteredLater() {
        Prompt prompt = prompt("p", Set.of(Capability.CODING));
        List<Prompt> batch = List.of(prompt);
        orchestrator.routeBatch(batch, strategy);

        Model late = register(model("late", Set.of(Capability.CODING), 1));
        when(strategy.score(late, prompt)).thenReturn(0.5);

        assertAssignment(Map.of("p", "late"), List.of(), 0.5, orchestrator.routeBatch(batch, strategy));
        assertAssignment(Map.of("p", "late"), List.of(), 0.5, orchestrator.routeBatchOptimal(batch, strategy));
    }

    private void registerSpecFleet() {
        orchestrator.registerModel(model("atlas", Set.of(Capability.CODING, Capability.REASONING,
                Capability.STRUCTURED_OUTPUT), "1.50", 1500, 200_000, 0.95, 1));
        orchestrator.registerModel(model("bolt", Set.of(Capability.CODING, Capability.FUNCTION_CALLING),
                "4.00", 200, 100_000, 0.70, 2));
        orchestrator.registerModel(model("pebble", Set.of(Capability.CODING, Capability.MULTILINGUAL),
                "0.50", 2500, 60_000, 0.55, 3));
        orchestrator.registerModel(model("spark", Set.of(Capability.CODING, Capability.FUNCTION_CALLING),
                "0.10", 100, 32_000, 0.60, 4));
    }

    private static Prompt specPrompt() {
        return prompt("p1", Set.of(Capability.CODING), 40_000, "5.00", 3000);
    }

    private List<Prompt> greedyTrap() {
        Model a = register(model("A", Set.of(Capability.CODING, Capability.VISION), 1));
        Model b = register(model("B", Set.of(Capability.CODING), 1));
        Prompt p1 = prompt("p1", Set.of(Capability.CODING));
        Prompt p2 = prompt("p2", Set.of(Capability.VISION));
        when(strategy.score(a, p1)).thenReturn(0.90);
        when(strategy.score(b, p1)).thenReturn(0.85);
        when(strategy.score(a, p2)).thenReturn(0.80);
        return List.of(p1, p2);
    }

    private List<Prompt> capacityTwoCase() {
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
        return List.of(p1, p2, p3);
    }

    private List<Prompt> tieBreakCase() {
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
        return List.of(p1, p2, p3);
    }

    private List<Prompt> unassignedOrderCase() {
        Model a = register(model("A", Set.of(Capability.CODING), 1));
        Prompt mid = prompt("mid", Set.of(Capability.CODING));
        when(strategy.score(a, mid)).thenReturn(0.5);
        return List.of(
                prompt("zeta", Set.of(Capability.WEB_SEARCH)),
                prompt("alpha", Set.of(Capability.WEB_SEARCH)),
                mid);
    }

    private Model register(Model model) {
        orchestrator.registerModel(model);
        return model;
    }

    private void registerGapFleet() {
        orchestrator.registerModel(model("m-code", Set.of(Capability.CODING, Capability.REASONING),
                "2.0", 500, 100_000, 0.90, 3));
        orchestrator.registerModel(model("m-lang", Set.of(Capability.MULTILINGUAL, Capability.CODING),
                "1.0", 400, 50_000, 0.80, 3));
    }

    private static List<Prompt> gapPrompts() {
        return List.of(
                prompt("q1", Set.of(Capability.CODING, Capability.VISION), 10_000, "10.0", 2000),
                prompt("q2", Set.of(Capability.VISION), 10_000, "10.0", 2000),
                prompt("q3", Set.of(Capability.CODING, Capability.FUNCTION_CALLING), 10_000, "10.0", 2000),
                prompt("q4", Set.of(Capability.CODING), 10_000, "10.0", 2000),
                prompt("q5", Set.of(Capability.VISION, Capability.FUNCTION_CALLING), 10_000, "10.0", 2000));
    }

    private static void assertAssignment(Map<String, String> expectedPromptToModel, List<String> expectedUnassigned,
                                         double expectedTotalScore, BatchAssignment actual) {
        assertEquals(expectedPromptToModel, actual.promptToModel(), "Unexpected prompt-to-model assignment");
        assertEquals(expectedUnassigned, actual.unassignedPromptIds(),
                "Unexpected unassigned prompts (they should be in input order)");
        assertEquals(expectedTotalScore, actual.totalScore(), DELTA, "Unexpected total score");
    }

    private static Model model(String id, Set<Capability> capabilities, String cost, int latency, int context,
                               double quality, int capacity) {
        return new Model(id, capabilities, new BigDecimal(cost), latency, context, quality, capacity);
    }

    private static Model model(String id, Set<Capability> capabilities, int capacity) {
        return model(id, capabilities, DEFAULT_COST, DEFAULT_LATENCY, DEFAULT_CONTEXT, DEFAULT_QUALITY, capacity);
    }

    private static Prompt prompt(String id, Set<Capability> required, int tokens, String maxCost, int maxLatency) {
        return new Prompt(id, required, tokens, new BigDecimal(maxCost), maxLatency);
    }

    private static Prompt prompt(String id, Set<Capability> required) {
        return prompt(id, required, DEFAULT_TOKENS, DEFAULT_MAX_COST, DEFAULT_MAX_LATENCY);
    }

    private static List<String> ids(List<Model> models) {
        List<String> ids = new ArrayList<>();
        for (Model model : models) {
            ids.add(model.id());
        }
        return ids;
    }
}
