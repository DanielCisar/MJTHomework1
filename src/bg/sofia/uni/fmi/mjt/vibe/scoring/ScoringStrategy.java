package bg.sofia.uni.fmi.mjt.vibe.scoring;

import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

public interface ScoringStrategy {
    /**
     * Scores an already-eligible model against a prompt.
     *
     * @return a score in the range [0, 1], where 1 is the best possible fit
     * @throws IllegalArgumentException if either argument is null
     */
    double score(Model model, Prompt prompt);

}
