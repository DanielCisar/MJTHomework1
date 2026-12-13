package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CapabilityCounterTest {
    private final CapabilityCounter counter = new CapabilityCounter();

    @Test
    void testNewCounterStartsAtZeroForEveryCapability() {
        for (Capability capability : Capability.values()) {
            assertEquals(0, counter.get(capability), capability + " should start at 0");
        }
    }

    @Test
    void testMostCommonIsNullWhenNothingWasCounted() {
        assertNull(counter.mostCommon(), "An empty counter has no most common capability");
    }

    @Test
    void testAddIncrementsOnlyTheGivenCapability() {
        counter.add(Capability.VISION);
        counter.add(Capability.VISION);

        assertEquals(2, counter.get(Capability.VISION), "VISION was added twice");
        assertEquals(0, counter.get(Capability.CODING), "CODING was never added");
    }

    @Test
    void testMostCommonReturnsHighestCount() {
        counter.add(Capability.CODING);
        counter.add(Capability.AUDIO);
        counter.add(Capability.AUDIO);

        assertEquals(Capability.AUDIO, counter.mostCommon(), "AUDIO has the highest count");
    }

    @Test
    void testMostCommonBreaksTiesByDeclarationOrder() {
        counter.add(Capability.AUDIO);
        counter.add(Capability.VISION);

        assertEquals(Capability.VISION, counter.mostCommon(),
                "With equal counts VISION wins, because it is declared before AUDIO");
    }

    @Test
    void testMostCommonTieBreakDoesNotDependOnInsertionOrder() {
        counter.add(Capability.VISION);
        counter.add(Capability.AUDIO);

        assertEquals(Capability.VISION, counter.mostCommon(),
                "The result should be the same whichever capability was added first");
    }
}
