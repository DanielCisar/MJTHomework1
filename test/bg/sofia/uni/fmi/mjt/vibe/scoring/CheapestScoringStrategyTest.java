package bg.sofia.uni.fmi.mjt.vibe.scoring;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.CheapestScoringStrategy;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CheapestScoringStrategyTest {
    private static final double DELTA = 1e-4;

    private final ScoringStrategy strategy = new CheapestScoringStrategy();
    private final Prompt prompt = new Prompt("p", Set.of(Capability.CODING), 1000,
            new BigDecimal("10.00"), 5000);

    private static Model modelWithGivenCost(String cost) {
        return new Model("m", Set.of(Capability.CODING), new BigDecimal(cost), 100, 10000, 0.5, 1);
    }

    @Test
    void testScoreIsOneForFreeModels() {
        Model freeModel = modelWithGivenCost("0.0");

        assertEquals(1.0, strategy.score(freeModel, prompt), DELTA,
                "A model with zero cost should get the maximum score");
    }

    @Test
    void testScoreMatchesFormulaResult() {
        Model model = modelWithGivenCost("0.5");

        assertEquals(0.6667, strategy.score(model, prompt), DELTA,
                "Value should be the result of the formula");
    }

    @Test
    void testCheaperModelGetsBetterScore() {
        Model cheaperModel = modelWithGivenCost("0.2");
        Model expensiveModel = modelWithGivenCost("0.5");

        double resCheap = strategy.score(cheaperModel, prompt);
        double resExpensive = strategy.score(expensiveModel, prompt);

        assertTrue(resCheap > resExpensive,
                "A cheaper model should get a higher score");
    }

    void testScoreStaysInIntervalDespiteOfHighCost() {
        Model model = modelWithGivenCost("1000000.00");

        double res = strategy.score(model, prompt);

        assertTrue(res > 0 && res <= 1, "Score stays in interval");
    }

    @Test
    void testScoreThrowsWhenModelIsNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.score(null, prompt),
                "Null model should be rejected");
    }

    @Test
    void testScoreThrowsWhenPromptIsNull() {
        Model model = modelWithGivenCost("1.00");

        assertThrows(IllegalArgumentException.class, () -> strategy.score(model, null),
                "Null prompt should be rejected");
    }

}
