package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static bg.sofia.uni.fmi.mjt.vibe.BatchSupport.buildCapacityMap;
import static bg.sofia.uni.fmi.mjt.vibe.BatchSupport.buildResult;
import static bg.sofia.uni.fmi.mjt.vibe.BatchSupport.buildSortedCandidateList;

final class GreedyBatchAssigner {
    private final ModelRegistry registry;

    GreedyBatchAssigner(ModelRegistry registry) {
        this.registry = registry;
    }

    BatchAssignment routeBatch(List<Prompt> prompts, ScoringStrategy strategy) {
        double totalScore = 0;

        List<Candidate> candidates = buildSortedCandidateList(registry.all(), prompts, strategy);

        Map<String, Integer> capacityMap = buildCapacityMap(registry.all());

        Map<String, String> promptsToModel = new HashMap<>();

        for (Candidate candidate : candidates) {
            if (promptsToModel.containsKey(candidate.prompt().id())
                    || capacityMap.get(candidate.model().id()) <= 0) {
                continue;
            }

            promptsToModel.put(candidate.prompt().id(), candidate.model().id());
            int currentCapacity = capacityMap.get(candidate.model().id());
            capacityMap.put(candidate.model().id(), currentCapacity - 1);
            totalScore += candidate.score();
        }

        return buildResult(prompts, promptsToModel, totalScore);
    }
}
