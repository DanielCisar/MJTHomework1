package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.FleetStatistics;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FleetStatisticsCalculatorTest {

    private static final double DELTA = 1e-9;

    private final ModelRegistry registry = new ModelRegistry();
    private final FleetStatisticsCalculator calculator = new FleetStatisticsCalculator(registry);

    @Test
    void testCountsModels() {
        registry.add(model("a", Set.of(Capability.CODING), "1.00", 1000));
        registry.add(model("b", Set.of(Capability.CODING), "1.00", 1000));

        assertEquals(2, calculator.getFleetStatistics(List.of()).totalModels(), "Two models are registered");
    }

    @Test
    void testFindsMostCommonCapability() {
        registry.add(model("a", Set.of(Capability.AUDIO, Capability.CODING), "1.00", 1000));
        registry.add(model("b", Set.of(Capability.AUDIO), "1.00", 1000));

        assertEquals(Capability.AUDIO, calculator.getFleetStatistics(List.of()).mostCommonCapability(),
                "AUDIO appears in both models");
    }

    @Test
    void testMostCommonCapabilityTieIsBrokenByDeclarationOrder() {
        registry.add(model("a", Set.of(Capability.AUDIO, Capability.VISION), "1.00", 1000));

        assertEquals(Capability.VISION, calculator.getFleetStatistics(List.of()).mostCommonCapability(),
                "VISION and AUDIO tie; VISION is declared first");
    }

    @Test
    void testFindsMostDemandedCapability() {
        registry.add(model("a", Set.of(Capability.CODING), "1.00", 1000));
        List<Prompt> observed = List.of(
                prompt("p1", Set.of(Capability.VISION, Capability.CODING)),
                prompt("p2", Set.of(Capability.VISION)));

        assertEquals(Capability.VISION, calculator.getFleetStatistics(observed).mostDemandedCapability(),
                "VISION is requested by both prompts");
    }

    @Test
    void testMostDemandedCapabilityIsNullWithoutPrompts() {
        registry.add(model("a", Set.of(Capability.CODING), "1.00", 1000));

        assertNull(calculator.getFleetStatistics(List.of()).mostDemandedCapability(),
                "Without observed prompts nothing is demanded");
    }

    @Test
    void testFindsCheapestModel() {
        registry.add(model("expensive", Set.of(Capability.CODING), "4.00", 1000));
        registry.add(model("cheap", Set.of(Capability.CODING), "0.10", 1000));

        assertEquals("cheap", calculator.getFleetStatistics(List.of()).cheapestModelId(),
                "cheap has the lowest cost per token");
    }

    @Test
    void testCheapestModelTieIsBrokenById() {
        registry.add(model("b", Set.of(Capability.CODING), "1.0", 1000));
        registry.add(model("a", Set.of(Capability.CODING), "1.00", 1000));

        assertEquals("a", calculator.getFleetStatistics(List.of()).cheapestModelId(),
                "1.0 and 1.00 are the same cost, so the smaller id wins");
    }

    @Test
    void testComputesAverageContextWindow() {
        registry.add(model("a", Set.of(Capability.CODING), "1.00", 1000));
        registry.add(model("b", Set.of(Capability.CODING), "1.00", 2000));

        assertEquals(1500.0, calculator.getFleetStatistics(List.of()).averageContextWindow(), DELTA,
                "(1000 + 2000) / 2");
    }

    @Test
    void testEmptyFleetHasZeroOrNullEverywhere() {
        FleetStatistics statistics = calculator.getFleetStatistics(List.of());

        assertEquals(0, statistics.totalModels(), "No models are registered");
        assertNull(statistics.mostCommonCapability(), "No capability is common in an empty fleet");
        assertNull(statistics.cheapestModelId(), "An empty fleet has no cheapest model");
        assertEquals(0.0, statistics.averageContextWindow(), DELTA, "The average of an empty fleet is 0");
    }

    private static Model model(String id, Set<Capability> capabilities, String cost, int context) {
        return new Model(id, capabilities, new BigDecimal(cost), 100, context, 0.5, 1);
    }

    private static Prompt prompt(String id, Set<Capability> required) {
        return new Prompt(id, required, 100, new BigDecimal("10.00"), 1000);
    }
}
