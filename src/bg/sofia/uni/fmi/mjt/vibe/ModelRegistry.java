package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static bg.sofia.uni.fmi.mjt.vibe.Eligibility.constraintsAreNotMet;

final class ModelRegistry {
    private final Map<String, Model> models;

    ModelRegistry() {
        this.models = new TreeMap<>();
    }

    boolean contains(String modelId) {
        return models.containsKey(modelId);
    }

    boolean add(Model model) {
        Model modelAdded = models.putIfAbsent(model.id(), model);

        return modelAdded == null;
    }

    Model remove(String modelId) {
        return models.remove(modelId);
    }

    int size() {
        return models.size();
    }

    Collection<Model> all() {
        return Collections.unmodifiableCollection(models.values());
    }

    boolean hasEligibleModel(Prompt prompt) {
        for (Model model : models.values()) {
            if (!constraintsAreNotMet(prompt, model)) {
                return true;
            }
        }

        return false;
    }

    List<Model> eligibleFor(Prompt prompt) {
        List<Model> eligibleModels = new ArrayList<>();

        for (Model model : models.values()) {
            if (constraintsAreNotMet(prompt, model)) {
                continue;
            }

            eligibleModels.add(model);
        }

        return eligibleModels;
    }
}
