package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.api.VibeOrchestratorAPI;
import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.CapabilityGap;
import bg.sofia.uni.fmi.mjt.vibe.entity.FleetStatistics;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.entity.RoutingResult;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelAlreadyExistsException;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelNotFoundException;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.List;

public class VibeOrchestrator implements VibeOrchestratorAPI {
    private final ModelRegistry registry;
    private final OptimalBatchAssigner optimalBatchAssigner;
    private final GreedyBatchAssigner greedyBatchAssigner;
    private final FleetStatisticsCalculator fleetStatisticsCalculator;
    private final CapabilityGapAnalyzer capabilityGapAnalyzer;
    private final SinglePromptRouter singlePromptRouter;

    public VibeOrchestrator() {
        this.registry = new ModelRegistry();
        this.optimalBatchAssigner = new OptimalBatchAssigner(this.registry);
        this.greedyBatchAssigner = new GreedyBatchAssigner(this.registry);
        this.fleetStatisticsCalculator = new FleetStatisticsCalculator(this.registry);
        this.capabilityGapAnalyzer = new CapabilityGapAnalyzer(this.registry);
        this.singlePromptRouter = new SinglePromptRouter(this.registry);
    }

    private static boolean containsNull(List<?> list) {
        for (Object el : list) {
            if (el == null) {
                return true;
            }
        }

        return false;
    }

    private static void validatePromptsAndStrategy(List<Prompt> prompts,
                                                   ScoringStrategy strategy) {
        if (prompts == null || containsNull(prompts) || strategy == null) {
            throw new IllegalArgumentException("Prompts can't be or contain null; strategy can't be null.");
        }
    }

    @Override
    public Model registerModel(Model model) {
        if (model == null) {
            throw new IllegalArgumentException("Model can't be null. ");
        }

        if (registry.contains(model.id())) {
            throw new ModelAlreadyExistsException("Model already exist in the register.");
        }

        registry.add(model);
        return model;
    }

    @Override
    public Model deregisterModel(String modelId) {
        if (modelId == null || modelId.isBlank()) {
            throw new IllegalArgumentException("Model id can't be null or blank.");
        }

        Model removed = registry.remove(modelId);

        if (removed == null) {
            throw new ModelNotFoundException("Model is not found in the register.");
        }

        return removed;
    }

    @Override
    public RoutingResult route(Prompt prompt, ScoringStrategy strategy) {
        if (prompt == null || strategy == null) {
            throw new IllegalArgumentException("Prompt or strategy can't be null.");
        }

        return singlePromptRouter.route(prompt, strategy);
    }

    @Override
    public List<Model> findEligibleModels(Prompt prompt) {
        if (prompt == null) {
            throw new IllegalArgumentException("Prompt can't be null.");
        }

        List<Model> eligibleModels = registry.eligibleFor(prompt);

        return List.copyOf(eligibleModels);
    }

    @Override
    public BatchAssignment routeBatch(List<Prompt> prompts, ScoringStrategy strategy) {
        validatePromptsAndStrategy(prompts, strategy);

        return greedyBatchAssigner.routeBatch(prompts, strategy);
    }

    @Override
    public BatchAssignment routeBatchOptimal(List<Prompt> prompts, ScoringStrategy strategy) {
        validatePromptsAndStrategy(prompts, strategy);

        return optimalBatchAssigner.routeBatchOptimal(prompts, strategy);
    }

    @Override
    public List<CapabilityGap> analyzeCapabilityGaps(List<Prompt> prompts, int limit) {
        if (prompts == null || containsNull(prompts) || limit <= 0) {
            throw new IllegalArgumentException("Arguments are not legal.");
        }

        return capabilityGapAnalyzer.analyzeCapabilityGaps(prompts, limit);
    }

    @Override
    public FleetStatistics getFleetStatistics(List<Prompt> observedPrompts) {
        if (observedPrompts == null || containsNull(observedPrompts)) {
            throw new IllegalArgumentException("Prompts can't be or contain null.");
        }

        return fleetStatisticsCalculator.getFleetStatistics(observedPrompts);
    }
}
