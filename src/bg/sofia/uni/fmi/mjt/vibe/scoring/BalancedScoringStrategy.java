package bg.sofia.uni.fmi.mjt.vibe.scoring;

import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

public class BalancedScoringStrategy implements ScoringStrategy {
    private static final double DIVISOR = 1000.0;
    private static final double K_1 = 0.3;
    private static final double K_2 = 0.2;
    private static final double K_3 = 0.3;
    private static final double K_4 = 0.2;

    public BalancedScoringStrategy() {

    }

    @Override
    public double score(Model model, Prompt prompt) {
        if (model == null || prompt == null) {
            throw new IllegalArgumentException("Model and prompt must not be null");
        }

        double costScore = 1.0 / (1.0 + model.costPerKToken().doubleValue());
        double speedScore = 1.0 / (1.0 + model.latencyMillis() / DIVISOR);
        double qualityScore = model.qualityScore();
        double headRoomScore = Math.min(1.0,
                model.contextWindowTokens() / (2.0 * prompt.estimatedTokens()));

        return K_1 * costScore + K_2 * speedScore + K_3 * qualityScore + K_4 * headRoomScore;
    }
}
