package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.CapabilityGap;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapabilityGapAnalyzerTest {

    private static final int TOKENS = 10_000;
    private static final String MAX_COST = "10.0";
    private static final int MAX_LATENCY = 2000;

    private final ModelRegistry registry = new ModelRegistry();
    private final CapabilityGapAnalyzer analyzer = new CapabilityGapAnalyzer(registry);

    @Test
    void testMatchesSpecExample() {
        registerSpecFleet();

        assertEquals(List.of(new CapabilityGap(Capability.VISION, 2), new CapabilityGap(Capability.FUNCTION_CALLING, 1)),
                analyzer.analyzeCapabilityGaps(specPrompts(), 10),
                "VISION unlocks q1 and q2, FUNCTION_CALLING unlocks q3");
    }

    @Test
    void testRespectsLimit() {
        registerSpecFleet();

        assertEquals(List.of(new CapabilityGap(Capability.VISION, 2)), analyzer.analyzeCapabilityGaps(specPrompts(), 1),
                "Only the top gap should be returned when the limit is 1");
    }

    @Test
    void testIgnoresRoutablePrompts() {
        registerSpecFleet();

        assertTrue(analyzer.analyzeCapabilityGaps(List.of(prompt("q4", Set.of(Capability.CODING))), 10).isEmpty(),
                "A routable prompt does not need any new capability");
    }

    @Test
    void testIgnoresPromptMissingTwoCapabilities() {
        registerSpecFleet();
        Prompt missingTwo = prompt("q5", Set.of(Capability.VISION, Capability.FUNCTION_CALLING));

        assertTrue(analyzer.analyzeCapabilityGaps(List.of(missingTwo), 10).isEmpty(),
                "No single capability can unlock a prompt that misses two");
    }

    @Test
    void testIgnoresCapabilitiesThatTheFleetAlreadyHas() {
        registerSpecFleet();
        Prompt tooFastForCodeModel = new Prompt("slow", Set.of(Capability.CODING, Capability.REASONING), TOKENS,
                new BigDecimal(MAX_COST), 450);

        assertTrue(analyzer.analyzeCapabilityGaps(List.of(tooFastForCodeModel), 10).isEmpty(),
                "m-lang lacks REASONING, but m-code has it, so REASONING is not missing from the fleet");
    }

    @Test
    void testIgnoresModelsThatBreakTheLimits() {
        registerSpecFleet();
        Prompt tooFastForEveryone = new Prompt("fast", Set.of(Capability.VISION), TOKENS,
                new BigDecimal(MAX_COST), 100);

        assertTrue(analyzer.analyzeCapabilityGaps(List.of(tooFastForEveryone), 10).isEmpty(),
                "Adding VISION would not help: no model meets the latency limit anyway");
    }

    @Test
    void testEmptyRegistryHasNoGaps() {
        assertTrue(analyzer.analyzeCapabilityGaps(specPrompts(), 10).isEmpty(),
                "Without models no single capability can make a prompt routable");
    }

    private void registerSpecFleet() {
        registry.add(new Model("m-code", Set.of(Capability.CODING, Capability.REASONING),
                new BigDecimal("2.0"), 500, 100_000, 0.90, 3));
        registry.add(new Model("m-lang", Set.of(Capability.MULTILINGUAL, Capability.CODING),
                new BigDecimal("1.0"), 400, 50_000, 0.80, 3));
    }

    private static List<Prompt> specPrompts() {
        return List.of(
                prompt("q1", Set.of(Capability.CODING, Capability.VISION)),
                prompt("q2", Set.of(Capability.VISION)),
                prompt("q3", Set.of(Capability.CODING, Capability.FUNCTION_CALLING)),
                prompt("q4", Set.of(Capability.CODING)),
                prompt("q5", Set.of(Capability.VISION, Capability.FUNCTION_CALLING)));
    }

    private static Prompt prompt(String id, Set<Capability> required) {
        return new Prompt(id, required, TOKENS, new BigDecimal(MAX_COST), MAX_LATENCY);
    }
}
