package bg.sofia.uni.fmi.mjt.vibe.entity;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {
    private static final Set<Capability> CAPABILITIES = Set.of(Capability.CODING);
    private static final BigDecimal COST = new BigDecimal("1.00");

    @Test
    void testConstructorAcceptsBoundaryValues() {
        assertDoesNotThrow(() -> new Model("m", CAPABILITIES, BigDecimal.ZERO, 0, 1, 0.0, 1),
                "Zero cost, zero latency, context 1, quality 0 and capacity 1 are all valid");
        assertDoesNotThrow(() -> new Model("m", CAPABILITIES, COST, 100, 1000, 1.0, 1),
                "Quality 1.0 is valid");
    }

    @Test
    void testConstructorThrowsWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model(null, CAPABILITIES, COST, 100, 1000, 0.5, 1),
                "Null id should be rejected");
    }

    @Test
    void testConstructorThrowsWhenIdIsBlank() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("  ", CAPABILITIES, COST, 100, 1000, 0.5, 1),
                "Blank id should be rejected");
    }

    @Test
    void testConstructorThrowsWhenCapabilitiesAreNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", null, COST, 100, 1000, 0.5, 1),
                "Null capabilities should be rejected");
    }

    @Test
    void testConstructorThrowsWhenCapabilitiesAreEmpty() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", Set.of(), COST, 100, 1000, 0.5, 1),
                "Empty capabilities should be rejected");
    }

    @Test
    void testConstructorThrowsWhenCostIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", CAPABILITIES, null, 100, 1000, 0.5, 1),
                "Null cost should be rejected with IllegalArgumentException, not NullPointerException");
    }

    @Test
    void testConstructorThrowsWhenCostIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", CAPABILITIES, new BigDecimal("-0.01"), 100, 1000, 0.5, 1),
                "Negative cost should be rejected");
    }

    @Test
    void testConstructorThrowsWhenLatencyIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", CAPABILITIES, COST, -1, 1000, 0.5, 1),
                "Negative latency should be rejected");
    }

    @Test
    void testConstructorThrowsWhenContextWindowIsZero() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", CAPABILITIES, COST, 100, 0, 0.5, 1),
                "Context window must be positive");
    }

    @Test
    void testConstructorThrowsWhenQualityIsBelowZero() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", CAPABILITIES, COST, 100, 1000, -0.1, 1),
                "Quality below 0 should be rejected");
    }

    @Test
    void testConstructorThrowsWhenQualityIsAboveOne() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", CAPABILITIES, COST, 100, 1000, 1.1, 1),
                "Quality above 1 should be rejected");
    }

    @Test
    void testConstructorThrowsWhenCapacityIsZero() {
        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", CAPABILITIES, COST, 100, 1000, 0.5, 0),
                "Capacity must be at least 1");
    }

    @Test
    void testCapabilitiesAreCopiedDefensively() {
        Set<Capability> capabilities = EnumSet.of(Capability.CODING);
        Model model = new Model("m", capabilities, COST, 100, 1000, 0.5, 1);

        capabilities.add(Capability.VISION);

        assertFalse(model.capabilities().contains(Capability.VISION),
                "Changing the original set should not change the model");
    }

    @Test
    void testCapabilitiesAreUnmodifiable() {
        Model model = new Model("m", CAPABILITIES, COST, 100, 1000, 0.5, 1);

        assertThrows(UnsupportedOperationException.class,
                () -> model.capabilities().add(Capability.VISION),
                "The capabilities returned by the model should be unmodifiable");
    }

    @Test
    void testModelsWithSameIdAreEqual() {
        Model first = new Model("same", Set.of(Capability.CODING), COST, 100, 1000, 0.5, 1);
        Model second = new Model("same", Set.of(Capability.VISION), new BigDecimal("9.00"), 900, 9000, 0.9, 9);

        assertEquals(first, second, "Two models with the same id should be equal, whatever their other fields");
        assertEquals(first.hashCode(), second.hashCode(), "Equal models should have the same hash code");
    }

    @Test
    void testModelsWithDifferentIdsAreNotEqual() {
        Model first = new Model("a", CAPABILITIES, COST, 100, 1000, 0.5, 1);
        Model second = new Model("b", CAPABILITIES, COST, 100, 1000, 0.5, 1);

        assertNotEquals(first, second, "Models with different ids should not be equal");
    }

    @Test
    void testConstructorThrowsWhenCapabilitiesContainNull() {
        Set<Capability> withNull = new HashSet<>();
        withNull.add(Capability.CODING);
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new Model("m", withNull, COST, 100, 1000, 0.5, 1),
                "Capabilities containing null should be rejected");
    }
}
