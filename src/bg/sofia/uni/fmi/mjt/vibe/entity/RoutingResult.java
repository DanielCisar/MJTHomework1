package bg.sofia.uni.fmi.mjt.vibe.entity;

import java.util.List;

public record RoutingResult(Prompt prompt,
                            Model chosenModel,
                            double score,
                            List<Model> alternatives) {
    public RoutingResult {
        if (prompt == null || chosenModel == null || score < 0 ||
                score > 1 || alternatives == null) {
            throw new IllegalArgumentException("Constructor was given illegal parameters.");
        }

        CollectionValidator.requireNoNulls(alternatives);
        alternatives = List.copyOf(alternatives);
    }
}
