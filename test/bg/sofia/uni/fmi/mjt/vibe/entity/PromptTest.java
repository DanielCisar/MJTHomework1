package bg.sofia.uni.fmi.mjt.vibe.entity;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PromptTest {
    private static final Set<Capability> REQUIRED = Set.of(Capability.CODING);
    private static final BigDecimal MAX_COST = new BigDecimal("5.00");
    private static final int MAX_LATENCY = 1000;
    private static final int TOKENS = 1000;

    @Test
    void testConstructorAcceptsBoundaryValues() {
        assertDoesNotThrow(() -> new Prompt("p", REQUIRED, 1, BigDecimal.ZERO, 0),
                "Boundry values are accepted");
    }

    @Test
    void testConstructorThrowsWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt(null, REQUIRED, TOKENS, MAX_COST, MAX_LATENCY),
                "Null id should be rejected");
    }

    @Test
    void testConstructorThrowsWhenIdIsBlank() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("", REQUIRED, TOKENS, MAX_COST, MAX_LATENCY),
                "Blank id should be rejected");
    }

    @Test
    void testConstructorThrowsWhenRequiredCapabilitiesAreNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("p", null, TOKENS, MAX_COST, MAX_LATENCY),
                "Null required capabilities should be rejected");
    }

    @Test
    void testConstructorThrowsWhenRequiredCapabilitiesAreEmpty() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("p", Set.of(), TOKENS, MAX_COST, MAX_LATENCY),
                "Empty required capabilities should be rejected");
    }

    @Test
    void testConstructorThrowsWhenEstimatedTokensAreZero() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("p", REQUIRED, 0, MAX_COST, MAX_LATENCY),
                "Estimated tokens must be positive");
    }

    @Test
    void testConstructorThrowsWhenMaxCostIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("p", REQUIRED, TOKENS, null, MAX_LATENCY),
                "Null max cost should be rejected with IllegalArgumentException, not NullPointerException");
    }

    @Test
    void testConstructorThrowsWhenMaxCostIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("p", REQUIRED, TOKENS, new BigDecimal("-1"), MAX_LATENCY),
                "Negative max cost should be rejected");
    }

    @Test
    void testConstructorThrowsWhenMaxLatencyIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("p", REQUIRED, TOKENS, MAX_COST, -1),
                "Negative max latency should be rejected");
    }

    @Test
    void testRequiredCapabilitiesAreCopiedDefensively() {
        Set<Capability> required = EnumSet.of(Capability.CODING);
        Prompt prompt = new Prompt("p", required, TOKENS, MAX_COST, MAX_LATENCY);

        required.add(Capability.VISION);

        assertFalse(prompt.requiredCapabilities().contains(Capability.VISION),
                "Changing the original set should not change the prompt");
    }

    @Test
    void testRequiredCapabilitiesAreUnmodifiable() {
        Prompt prompt = new Prompt("p", REQUIRED, TOKENS, MAX_COST, MAX_LATENCY);

        assertThrows(UnsupportedOperationException.class,
                () -> prompt.requiredCapabilities().add(Capability.VISION),
                "The required capabilities returned by the prompt should be unmodifiable");
    }

    @Test
    void testConstructorThrowsWhenRequiredCapabilitiesContainNull() {
        Set<Capability> withNull = new HashSet<>();
        withNull.add(Capability.CODING);
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new Prompt("p", withNull, TOKENS, MAX_COST, MAX_LATENCY),
                "Required capabilities containing null should be rejected");
    }
}