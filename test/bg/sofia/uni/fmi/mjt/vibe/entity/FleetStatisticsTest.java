package bg.sofia.uni.fmi.mjt.vibe.entity;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.FleetStatistics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class FleetStatisticsTest {
    @Test
    void testConstructorAcceptsNullableFieldsForEmptyFleet() {
        assertDoesNotThrow(() -> new FleetStatistics(0, null, null, null, 0.0),
                "An empty fleet has no most common, most demanded or cheapest model, so null is valid");
    }

    @Test
    void testConstructorAcceptsFullStatistics() {
        assertDoesNotThrow(() -> new FleetStatistics(4, Capability.CODING, Capability.VISION, "spark", 98_000.0),
                "Fully filled statistics should be valid");
    }

    @Test
    void testConstructorThrowsWhenTotalModelsIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new FleetStatistics(-1, null, null, null, 0.0),
                "Negative total models should be rejected");
    }

    @Test
    void testConstructorThrowsWhenCheapestModelIdIsBlank() {
        assertThrows(IllegalArgumentException.class,
                () -> new FleetStatistics(1, Capability.CODING, null, "  ", 1000.0),
                "A blank cheapest model id should be rejected; only null is allowed");
    }

    @Test
    void testConstructorThrowsWhenAverageContextWindowIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new FleetStatistics(1, Capability.CODING, null, "m", -1.0),
                "Negative average context window should be rejected");
    }
}
