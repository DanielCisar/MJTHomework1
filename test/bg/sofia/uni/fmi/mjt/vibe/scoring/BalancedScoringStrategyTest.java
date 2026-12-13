package bg.sofia.uni.fmi.mjt.vibe.scoring;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.BalancedScoringStrategy;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BalancedScoringStrategyTest {
    private static final double DELTA = 1e-4;

    private final ScoringStrategy strategy = new BalancedScoringStrategy();
    private final Prompt prompt = new Prompt("p1", Set.of(Capability.CODING), 40_000,
            new BigDecimal("5.00"), 3000);

    private static Model model(String cost, int latencyMillis, int contextWindowTokens, double qualityScore) {
        return new Model("m", Set.of(Capability.CODING), new BigDecimal(cost),
                latencyMillis, contextWindowTokens, qualityScore, 1);
    }

    @Test
    void testScoreMatchesSpecExampleForAtlas() {
        Model atlas = model("1.50", 1500, 200000, 0.95);

        assertEquals(0.6850, strategy.score(atlas, prompt), DELTA,
                "atlas should score 0.6850");
    }

    @Test
    void testScoreMatchesSpecExampleForBolt() {
        Model bolt = model("4.00", 200, 100000, 0.70);

        assertEquals(0.6367, strategy.score(bolt, prompt), DELTA,
                "bolt should score 0.6367");
    }

    @Test
    void testScoreMatchesSpecExampleForPebble() {
        Model pebble = model("0.50", 2500, 60000, 0.55);

        assertEquals(0.5721, strategy.score(pebble, prompt), DELTA,
                "pebble should score 0.5721");
    }

    @Test
    void testPerfectModelGetsScoreOne() {
        Model perfect = model("0.00", 0, 80000, 1.0);

        assertEquals(1.0, strategy.score(perfect, prompt), DELTA,
                "A free, instant, perfect-quality model with full headroom should score 1.0");
    }

    @Test
    void testHeadroomIsCappedAtOne() {
        double exactlyDouble = strategy.score(model("1.00", 500, 80000, 0.5), prompt);
        double farBigger = strategy.score(model("1.00", 500, 1000000, 0.5), prompt);

        assertEquals(exactlyDouble, farBigger, DELTA,
                "A context window above 2 times the prompt size should not increase the score");
    }

    @Test
    void testSmallerHeadroomLowersScore() {
        double fullHeadroom = strategy.score(model("1.00", 500, 80000, 0.5), prompt);
        double halfHeadroom = strategy.score(model("1.00", 500, 40000, 0.5), prompt);

        assertEquals(0.1, fullHeadroom - halfHeadroom, DELTA,
                "Half the headroom should cost 0.1 of the score");
    }

    @Test
    void testHigherQualityGivesHigherScore() {
        double lowQuality = strategy.score(model("1.00", 500, 80000, 0.2), prompt);
        double highQuality = strategy.score(model("1.00", 500, 80000, 0.9), prompt);

        assertTrue(highQuality > lowQuality, "Higher quality should give a higher score");
    }

    @Test
    void testScoreStaysInRangeForWorstModel() {
        double score = strategy.score(model("1000000.00", 1000000, 1, 0.0), prompt);

        assertTrue(score >= 0 && score <= 1, "Score should stay in the interval even for a very poor model");
    }

    @Test
    void testScoreThrowsWhenModelIsNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.score(null, prompt),
                "Null model should be rejected");
    }

    @Test
    void testScoreThrowsWhenPromptIsNull() {
        Model model = model("1.00", 500, 80000, 0.5);

        assertThrows(IllegalArgumentException.class, () -> strategy.score(model, null),
                "Null prompt should be rejected");
    }
}
