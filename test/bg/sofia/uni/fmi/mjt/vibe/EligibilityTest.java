package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EligibilityTest {
    private static final Set<Capability> CAPABILITIES = Set.of(Capability.CODING, Capability.REASONING);
    private static final String COST = "2.00";
    private static final int LATENCY = 500;
    private static final int CONTEXT = 10_000;

    private static final Set<Capability> REQUIRED = Set.of(Capability.CODING);
    private static final int TOKENS = 5_000;
    private static final String MAX_COST = "5.00";
    private static final int MAX_LATENCY = 1000;

    private final Model model = model();
    private final Prompt prompt = prompt(REQUIRED, TOKENS, MAX_COST, MAX_LATENCY);

    @Test
    void testRequirementsAreMetWhenRequirementsAreSubset() {
        assertTrue(Eligibility.requirementsAreMet(Set.of(Capability.CODING), CAPABILITIES),
                "CODING is among the model's capabilities");
    }

    @Test
    void testRequirementsAreMetWhenSetsAreEqual() {
        assertTrue(Eligibility.requirementsAreMet(CAPABILITIES, CAPABILITIES),
                "A model that has exactly the required capabilities meets them");
    }

    @Test
    void testRequirementsAreNotMetWhenOneIsMissing() {
        assertFalse(Eligibility.requirementsAreMet(Set.of(Capability.CODING, Capability.VISION), CAPABILITIES),
                "VISION is missing, so the requirements are not met");
    }

    @Test
    void testConstraintsAreMetWhenEverythingFits() {
        assertFalse(Eligibility.constraintsAreNotMet(prompt, model),
                "The default model fits the default prompt");
    }

    @Test
    void testConstraintsAreNotMetWhenCapabilityIsMissing() {
        Prompt needsVision = prompt(Set.of(Capability.VISION), TOKENS, MAX_COST, MAX_LATENCY);

        assertTrue(Eligibility.constraintsAreNotMet(needsVision, model), "The model lacks VISION");
    }

    @Test
    void testConstraintsAreNotMetWhenContextIsTooSmall() {
        Prompt tooLarge = prompt(REQUIRED, CONTEXT + 1, MAX_COST, MAX_LATENCY);

        assertTrue(Eligibility.constraintsAreNotMet(tooLarge, model),
                "A prompt larger than the context window cannot be served");
    }

    @Test
    void testConstraintsAreMetWhenContextEqualsTokens() {
        Prompt exactFit = prompt(REQUIRED, CONTEXT, MAX_COST, MAX_LATENCY);

        assertFalse(Eligibility.constraintsAreNotMet(exactFit, model),
                "contextWindowTokens >= estimatedTokens, so an exact fit is allowed");
    }

    @Test
    void testConstraintsAreNotMetWhenModelIsTooExpensive() {
        Prompt cheapOnly = prompt(REQUIRED, TOKENS, "1.99", MAX_LATENCY);

        assertTrue(Eligibility.constraintsAreNotMet(cheapOnly, model),
                "A model costing more than the prompt allows is not eligible");
    }

    @Test
    void testConstraintsAreMetWhenCostEqualsMaxCostWithDifferentScale() {
        Prompt sameCost = prompt(REQUIRED, TOKENS, "2.0", MAX_LATENCY);

        assertFalse(Eligibility.constraintsAreNotMet(sameCost, model),
                "2.0 and 2.00 are the same amount: compareTo must be used, not equals");
    }

    @Test
    void testConstraintsAreNotMetWhenModelIsTooSlow() {
        Prompt fastOnly = prompt(REQUIRED, TOKENS, MAX_COST, LATENCY - 1);

        assertTrue(Eligibility.constraintsAreNotMet(fastOnly, model),
                "A model slower than the prompt allows is not eligible");
    }

    @Test
    void testConstraintsAreMetWhenLatencyEqualsMaxLatency() {
        Prompt exactLatency = prompt(REQUIRED, TOKENS, MAX_COST, LATENCY);

        assertFalse(Eligibility.constraintsAreNotMet(exactLatency, model),
                "latencyMillis <= maxLatencyMillis, so an exact match is allowed");
    }

    @Test
    void testLatencyCostTokensIgnoreMissingCapabilities() {
        Prompt needsVision = prompt(Set.of(Capability.VISION), TOKENS, MAX_COST, MAX_LATENCY);

        assertFalse(Eligibility.latencyCostTokensAreNotMet(needsVision, model),
                "Only the limits are checked here, not the capabilities");
    }

    @Test
    void testLatencyCostTokensAreNotMetWhenContextIsTooSmall() {
        Prompt tooLarge = prompt(REQUIRED, CONTEXT + 1, MAX_COST, MAX_LATENCY);

        assertTrue(Eligibility.latencyCostTokensAreNotMet(tooLarge, model),
                "The context window limit is still checked");
    }

    @Test
    void testSingleMissingCapabilityIsNullWhenNothingIsMissing() {
        assertNull(Eligibility.returnSingleMissingCapability(prompt, model),
                "The model has every required capability");
    }

    @Test
    void testSingleMissingCapabilityIsReturnedWhenExactlyOneIsMissing() {
        Prompt needsVision = prompt(Set.of(Capability.CODING, Capability.VISION), TOKENS, MAX_COST, MAX_LATENCY);

        assertEquals(Capability.VISION, Eligibility.returnSingleMissingCapability(needsVision, model),
                "VISION is the only missing capability");
    }

    @Test
    void testSingleMissingCapabilityIsNullWhenTwoAreMissing() {
        Prompt needsTwo = prompt(Set.of(Capability.VISION, Capability.AUDIO), TOKENS, MAX_COST, MAX_LATENCY);

        assertNull(Eligibility.returnSingleMissingCapability(needsTwo, model),
                "With two missing capabilities there is no single one to return");
    }

    private static Model model() {
        return new Model("m", EligibilityTest.CAPABILITIES, new BigDecimal(EligibilityTest.COST), EligibilityTest.LATENCY, EligibilityTest.CONTEXT, 0.5, 1);
    }

    private static Prompt prompt(Set<Capability> required, int tokens, String maxCost, int maxLatency) {
        return new Prompt("p", required, tokens, new BigDecimal(maxCost), maxLatency);
    }
}
