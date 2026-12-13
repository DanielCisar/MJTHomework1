package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ModelScoreComparatorTest {
    @Mock
    private ScoringStrategy strategy;
    private final Prompt prompt = new Prompt("p", Set.of(Capability.CODING), 100, new BigDecimal("10.00"), 1000);
    private final Model a = model("a");
    private final Model b = model("b");
    private final Model c = model("c");

    @Test
    void testHigherScoreComesFirst() {
        when(strategy.score(a, prompt)).thenReturn(0.2);
        when(strategy.score(b, prompt)).thenReturn(0.8);
        ModelScoreComparator comparator = new ModelScoreComparator(strategy, prompt);

        assertTrue(comparator.compare(b, a) < 0, "b has the higher score and should come first");
    }

    @Test
    void testEqualScoresAreOrderedById() {
        when(strategy.score(a, prompt)).thenReturn(0.5);
        when(strategy.score(b, prompt)).thenReturn(0.5);
        ModelScoreComparator comparator = new ModelScoreComparator(strategy, prompt);

        assertTrue(comparator.compare(a, b) < 0, "With equal scores the smaller id should come first");
    }

    @Test
    void testSortingRanksByScoreThenId() {
        when(strategy.score(a, prompt)).thenReturn(0.3);
        when(strategy.score(b, prompt)).thenReturn(0.9);
        when(strategy.score(c, prompt)).thenReturn(0.3);
        List<Model> models = new ArrayList<>(List.of(c, a, b));

        models.sort(new ModelScoreComparator(strategy, prompt));

        assertEquals(List.of(b, a, c), models, "b has the best score; a and c tie and are ordered by id");
    }

    private static Model model(String id) {
        return new Model(id, Set.of(Capability.CODING), new BigDecimal("1.00"), 100, 10_000, 0.5, 1);
    }
}
