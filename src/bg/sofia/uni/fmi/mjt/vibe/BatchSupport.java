package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class BatchSupport {
    private BatchSupport() {

    }

    static List<Candidate> buildSortedCandidateList(Collection<Model> models,
                                                    List<Prompt> prompts,
                                                    ScoringStrategy strategy) {
        List<Candidate> candidates = new ArrayList<>();

        for (Prompt prompt : prompts) {
            for (Model model : models) {
                if (!Eligibility.constraintsAreNotMet(prompt, model)) {
                    continue;
                }

                Candidate toAdd = new Candidate(prompt, model, strategy.score(model, prompt));
                candidates.add(toAdd);
            }
        }

        Collections.sort(candidates);

        return List.copyOf(candidates);
    }

    static Map<String, Integer> buildCapacityMap(Collection<Model> models) {
        Map<String, Integer> capacityMap = new HashMap<>();

        for (Model model : models) {
            capacityMap.put(model.id(), model.capacity());
        }

        return capacityMap;
    }

    static BatchAssignment buildResult(List<Prompt> prompts,
                                       Map<String, String> promptsToModel,
                                        double totalScore) {
        List<String> unassignedPromptIds = new ArrayList<>();

        for (Prompt prompt : prompts) {
            if (!promptsToModel.containsKey(prompt.id())) {
                unassignedPromptIds.add(prompt.id());
            }
        }

        return new BatchAssignment(promptsToModel, unassignedPromptIds, totalScore);
    }

}
