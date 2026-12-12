package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.Comparator;

final class ModelScoreComparator implements Comparator<Model> {

    private final ScoringStrategy strategy;
    private final Prompt prompt;

    public ModelScoreComparator(ScoringStrategy strategy, Prompt prompt) {
        this.strategy = strategy;
        this.prompt = prompt;
    }

    @Override
    public int compare(Model first, Model second) {
        int byScore = Double.compare(strategy.score(second, prompt),
                strategy.score(first, prompt));
        if (byScore != 0) {
            return byScore;
        }

        return first.id().compareTo(second.id());
    }
}