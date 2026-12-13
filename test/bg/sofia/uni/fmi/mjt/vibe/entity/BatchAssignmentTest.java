package bg.sofia.uni.fmi.mjt.vibe.entity;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BatchAssignmentTest {

    @Test
    void testConstructorAcceptsEmptyCollectionsAndZeroScore() {
        assertDoesNotThrow(() -> new BatchAssignment(Map.of(), List.of(), 0.0),
                "An empty assignment with total score 0 is valid");
    }

    @Test
    void testConstructorAcceptsTotalScoreAboveOne() {
        assertDoesNotThrow(() -> new BatchAssignment(Map.of("p1", "a", "p2", "b"), List.of(), 1.7),
                "The total score is a sum of scores and may be above 1");
    }

    @Test
    void testConstructorThrowsWhenPromptToModelIsNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new BatchAssignment(null, List.of(), 0.0),
                "Null promptToModel should be rejected");
    }

    @Test
    void testConstructorThrowsWhenUnassignedPromptIdsAreNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new BatchAssignment(Map.of(), null, 0.0),
                "Null unassignedPromptIds should be rejected");
    }

    @Test
    void testConstructorThrowsWhenTotalScoreIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new BatchAssignment(Map.of(), List.of(), -0.1),
                "Negative total score should be rejected");
    }

    @Test
    void testPromptToModelIsCopiedDefensively() {
        Map<String, String> promptToModel = new HashMap<>(Map.of("p1", "a"));
        BatchAssignment assignment = new BatchAssignment(promptToModel, List.of(), 0.5);

        promptToModel.put("p2", "b");

        assertEquals(Map.of("p1", "a"), assignment.promptToModel(),
                "Changing the original map should not change the assignment");
    }

    @Test
    void testUnassignedPromptIdsAreCopiedDefensively() {
        List<String> unassigned = new ArrayList<>(List.of("p1"));
        BatchAssignment assignment = new BatchAssignment(Map.of(), unassigned, 0.0);

        unassigned.add("p2");

        assertEquals(List.of("p1"), assignment.unassignedPromptIds(),
                "Changing the original list should not change the assignment");
    }

    @Test
    void testPromptToModelIsUnmodifiable() {
        BatchAssignment assignment = new BatchAssignment(Map.of("p1", "a"), List.of(), 0.5);

        assertThrows(UnsupportedOperationException.class,
                () -> assignment.promptToModel().put("p2", "b"),
                "The promptToModel map should be unmodifiable");
    }

    @Test
    void testUnassignedPromptIdsAreUnmodifiable() {
        BatchAssignment assignment = new BatchAssignment(Map.of(), List.of("p1"), 0.0);

        assertThrows(UnsupportedOperationException.class,
                () -> assignment.unassignedPromptIds().add("p2"),
                "The unassignedPromptIds list should be unmodifiable");
    }

    @Test
    void testUnassignedPromptIdsKeepTheirOrder() {
        BatchAssignment assignment = new BatchAssignment(Map.of(), List.of("a", "b", "c"), 0.0);

        assertEquals(List.of("a", "b", "c"), assignment.unassignedPromptIds(),
                "The copy should keep the input order, not sort it");
    }

    @Test
    void testConstructorThrowsWhenPromptToModelContainsNullValue() {
        Map<String, String> withNull = new HashMap<>();
        withNull.put("p1", null);

        assertThrows(IllegalArgumentException.class,
                () -> new BatchAssignment(withNull, List.of(), 0.0),
                "promptToModel with a null value should be rejected");
    }

    @Test
    void testConstructorThrowsWhenUnassignedPromptIdsContainNull() {
        List<String> withNull = new ArrayList<>();
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new BatchAssignment(Map.of(), withNull, 0.0),
                "unassignedPromptIds containing null should be rejected");
    }
}
