package bg.sofia.uni.fmi.mjt.vibe.entity;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.entity.RoutingResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class RoutingResultTest {
    private final Prompt prompt = new Prompt("p", Set.of(Capability.CODING), 1000, new BigDecimal("5.00"), 1000);
    private final Model chosen = model("chosen");
    private final Model alternative = model("alternative");

    private static Model model(String id) {
        return new Model(id, Set.of(Capability.CODING), new BigDecimal("1.00"), 100, 10_000, 0.5, 1);
    }

    @Test
    void testConstructorAcceptsEmptyAlternatives() {
        assertDoesNotThrow(() -> new RoutingResult(prompt, chosen, 0.5, List.of()),
                "Empty alternatives are valid: the chosen model may be the only eligible one");
    }

    @Test
    void testConstructorAcceptsScoreZero() {
        assertDoesNotThrow(() -> new RoutingResult(prompt, chosen, 0.0, List.of(alternative)),
                "Score 0 is the lower bound and should be valid");
    }

    @Test
    void testConstructorAcceptsScoreOne() {
        assertDoesNotThrow(() -> new RoutingResult(prompt, chosen, 1.0, List.of(alternative)),
                "Score 1 is the upper bound and should be valid");
    }

    @Test
    void testConstructorThrowsWhenPromptIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingResult(null, chosen, 0.5, List.of()),
                "Null prompt should be rejected");
    }

    @Test
    void testConstructorThrowsWhenChosenModelIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingResult(prompt, null, 0.5, List.of()),
                "Null chosen model should be rejected");
    }

    @Test
    void testConstructorThrowsWhenScoreIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingResult(prompt, chosen, -0.1, List.of()),
                "Negative score should be rejected");
    }

    @Test
    void testConstructorThrowsWhenScoreIsAboveOne() {
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingResult(prompt, chosen, 1.1, List.of()),
                "A single score above 1 should be rejected");
    }

    @Test
    void testConstructorThrowsWhenAlternativesAreNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingResult(prompt, chosen, 0.5, null),
                "Null alternatives should be rejected");
    }

    @Test
    void testAlternativesAreCopiedDefensively() {
        List<Model> alternatives = new ArrayList<>(List.of(alternative));
        RoutingResult result = new RoutingResult(prompt, chosen, 0.5, alternatives);

        alternatives.add(model("late"));

        assertEquals(List.of(alternative), result.alternatives(),
                "Changing the original list should not change the result");
    }

    @Test
    void testAlternativesAreUnmodifiable() {
        RoutingResult result = new RoutingResult(prompt, chosen, 0.5, List.of(alternative));

        assertThrows(UnsupportedOperationException.class,
                () -> result.alternatives().add(model("late")),
                "The alternatives returned by the result should be unmodifiable");
    }

    @Test
    void testConstructorThrowsWhenAlternativesContainNull() {
        List<Model> withNull = new ArrayList<>();
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new RoutingResult(prompt, chosen, 0.5, withNull),
                "Alternatives containing null should be rejected");
    }
}
