package bg.sofia.uni.fmi.mjt.vibe.entity;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.CapabilityGap;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CapabilityGapTest {

    @Test
    void testConstructorAcceptsZeroCount() {
        assertDoesNotThrow(() -> new CapabilityGap(Capability.VISION, 0),
                "A count of 0 is valid for the record itself");
    }

    @Test
    void testConstructorThrowsWhenCapabilityIsNull() {
        assertThrows(IllegalArgumentException.class, () -> new CapabilityGap(null, 1),
                "Null capability should be rejected");
    }

    @Test
    void testConstructorThrowsWhenCountIsNegative() {
        assertThrows(IllegalArgumentException.class, () -> new CapabilityGap(Capability.VISION, -1),
                "Negative unlocked prompt count should be rejected");
    }

    @Test
    void testHigherCountComesFirst() {
        CapabilityGap more = new CapabilityGap(Capability.WEB_SEARCH, 3);
        CapabilityGap fewer = new CapabilityGap(Capability.CODING, 1);

        assertTrue(more.compareTo(fewer) < 0,
                "A gap that unlocks more prompts should come first");
    }

    @Test
    void testEqualCountsAreOrderedByDeclarationOrder() {
        CapabilityGap vision = new CapabilityGap(Capability.VISION, 2);
        CapabilityGap audio = new CapabilityGap(Capability.AUDIO, 2);

        assertTrue(vision.compareTo(audio) < 0,
                "With equal counts, VISION should come first");
    }

    @Test
    void testCompareToIsZeroForEqualGaps() {
        CapabilityGap first = new CapabilityGap(Capability.VISION, 2);
        CapabilityGap second = new CapabilityGap(Capability.VISION, 2);

        assertEquals(0, first.compareTo(second), "Equal gaps should compare as 0");
    }

    @Test
    void testSortingProducesExpectedOrder() {
        List<CapabilityGap> gaps = new ArrayList<>(List.of(
                new CapabilityGap(Capability.FUNCTION_CALLING, 1),
                new CapabilityGap(Capability.AUDIO, 2),
                new CapabilityGap(Capability.WEB_SEARCH, 1),
                new CapabilityGap(Capability.VISION, 2)));

        Collections.sort(gaps);

        assertEquals(List.of(
                        new CapabilityGap(Capability.VISION, 2),
                        new CapabilityGap(Capability.AUDIO, 2),
                        new CapabilityGap(Capability.FUNCTION_CALLING, 1),
                        new CapabilityGap(Capability.WEB_SEARCH, 1)), gaps,
                "Sorting should order by count descending, then by declaration order");
    }

}
