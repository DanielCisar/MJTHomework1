package bg.sofia.uni.fmi.mjt.vibe.entity;

import java.util.List;
import java.util.Map;

public record BatchAssignment(Map<String, String> promptToModel,
                              List<String> unassignedPromptIds,
                              double totalScore) {
    public BatchAssignment {
        if (promptToModel == null || unassignedPromptIds == null || totalScore < 0) {
            throw new IllegalArgumentException("Constructor was given illegal parameters.");
        }

        CollectionValidator.requireNoNulls(promptToModel.keySet());
        CollectionValidator.requireNoNulls(promptToModel.values());
        CollectionValidator.requireNoNulls(unassignedPromptIds);

        promptToModel = Map.copyOf(promptToModel);
        unassignedPromptIds = List.copyOf(unassignedPromptIds);
    }
}
