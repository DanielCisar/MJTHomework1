package bg.sofia.uni.fmi.mjt.vibe.scoring;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.FastestScoringStrategy;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FastestScoringStrategyTest {
    private static final double DELTA = 1e-4;

    private final ScoringStrategy strategy = new FastestScoringStrategy();
    private final Prompt prompt = new Prompt("p", Set.of(Capability.CODING), 1000,
            new BigDecimal("10.00"), 5000);

    private static Model modelWithGivenSpeed(int latencyMillis) {
        return new Model("m", Set.of(Capability.CODING), new BigDecimal("100.00"),
                latencyMillis, 10000,
                0.5,
                1);
    }

    @Test
    void testScoreIsOneWithInstantModel() {
        Model model = modelWithGivenSpeed(0);

        assertEquals(1.0, strategy.score(model, prompt),
                "A model with zero latency should get the maximum score");
    }

    @Test
    void testScoreMatchesFormulaResult() {
        Model model = modelWithGivenSpeed(200);

        assertEquals(0.8333, strategy.score(model, prompt), DELTA,
                "Score should be 1 / (1 + latencyMillis / 1000.0); 1.0 here means integer division");
    }

    @Test
    void testScoreIsHalfForOneSecondLatency() {
        Model oneSecond = modelWithGivenSpeed(1000);

        assertEquals(0.5, strategy.score(oneSecond, prompt), DELTA,
                "A latency of exactly one second should give a score of 0.5");
    }

    @Test
    void testFasterModelGetsHigherScore() {
        double fastScore = strategy.score(modelWithGivenSpeed(100), prompt);
        double slowScore = strategy.score(modelWithGivenSpeed(2500), prompt);

        assertTrue(fastScore > slowScore, "A faster model should get a higher score");
    }

    @Test
    void testScoreStaysAboveZeroForVerySlowModel() {
        double score = strategy.score(modelWithGivenSpeed(1000000), prompt);

        assertTrue(score > 0 && score <= 1,
                "Score should stay in the interval for any latency");
    }

    @Test
    void testScoreThrowsWhenModelIsNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.score(null, prompt),
                "Null model should be rejected");
    }

    @Test
    void testScoreThrowsWhenPromptIsNull() {
        Model model = modelWithGivenSpeed(100);

        assertThrows(IllegalArgumentException.class, () -> strategy.score(model, null),
                "Null prompt should be rejected");
    }
}
