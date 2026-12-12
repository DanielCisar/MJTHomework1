package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.entity.RoutingResult;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.NoEligibleModelException;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.ArrayList;
import java.util.List;

final class SinglePromptRouter {
    private final ModelRegistry registry;

    SinglePromptRouter(ModelRegistry registry) {
        this.registry = registry;
    }

    RoutingResult route(Prompt prompt, ScoringStrategy strategy) {
        List<Model> eligibleModels = new ArrayList<>(registry.eligibleFor(prompt));

        if (eligibleModels.isEmpty()) {
            throw new NoEligibleModelException("There are no eligible models.");
        }

        eligibleModels.sort(new ModelScoreComparator(strategy, prompt));
        Model firstChoice = eligibleModels.removeFirst();
        double score = strategy.score(firstChoice, prompt);

        return new RoutingResult(prompt, firstChoice, score, eligibleModels);
    }
}
