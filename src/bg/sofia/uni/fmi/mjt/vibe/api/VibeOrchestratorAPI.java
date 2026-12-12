package bg.sofia.uni.fmi.mjt.vibe.api;

import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.CapabilityGap;
import bg.sofia.uni.fmi.mjt.vibe.entity.FleetStatistics;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.entity.RoutingResult;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelAlreadyExistsException;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.ModelNotFoundException;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.NoEligibleModelException;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.List;

public interface VibeOrchestratorAPI {

    /**
     * Registers a model.
     *
     * @param model the model to register
     * @return the registered model (the same instance passed in)
     * @throws IllegalArgumentException    if model is null
     * @throws ModelAlreadyExistsException if a model with the same id already exists
     */
    Model registerModel(Model model);

    /**
     * Removes a model.
     *
     * @param modelId the id of the model to remove
     * @return the removed model
     * @throws IllegalArgumentException if modelId is null or blank
     * @throws ModelNotFoundException   if no model with this id exists
     */
    Model deregisterModel(String modelId);

    /**
     * Routes a prompt to the single best eligible model, ranked by the given strategy.
     * The result also carries the remaining eligible models as ranked alternatives
     * (best first), excluding the chosen one.
     *
     * @throws IllegalArgumentException if prompt or strategy is null
     * @throws NoEligibleModelException if no model satisfies the prompt's hard constraints
     */
    RoutingResult route(Prompt prompt, ScoringStrategy strategy);

    /**
     * Returns every eligible model for the prompt, ranked by id in ascending
     * alphabetical order (case-sensitive). Eligibility does not depend on scoring.
     *
     * @return an unmodifiable list; empty if none
     * @throws IllegalArgumentException if prompt is null
     */
    List<Model> findEligibleModels(Prompt prompt);

    /**
     * Assigns a batch of prompts to models under per-model capacity limits, using the
     * GREEDY algorithm described in the "Batch assignment" section below. The result is
     * NOT guaranteed to have the maximum possible total score. Each prompt is assigned
     * to at most one model; each model serves at most its capacity() prompts across the
     * whole batch.
     * Prompts that cannot be placed are reported as unassigned (NOT an error).
     *
     * @param prompts  the batch to assign
     * @param strategy the scoring strategy used to rank (prompt, model) pairs
     * @return a BatchAssignment describing which prompt went to which model (and the
     *         unassigned prompts), computed with the greedy algorithm specified below
     * @throws IllegalArgumentException if prompts is null, contains null, or strategy is null
     */
    BatchAssignment routeBatch(List<Prompt> prompts, ScoringStrategy strategy);

    /**
     * Same contract as routeBatch, but returns an assignment whose total score is the
     * MAXIMUM achievable under the capacity constraints (ties broken deterministically
     * as specified in the "Bonus" section below).
     *
     * <p>This method is OPTIONAL (bonus). If you choose not to implement it, throw an
     * UnsupportedOperationException from its body so the project still compiles.
     *
     * @throws IllegalArgumentException if prompts is null, contains null, or strategy is null
     */
    BatchAssignment routeBatchOptimal(List<Prompt> prompts, ScoringStrategy strategy);

    /**
     * Analyzes which single capability, currently missing from the fleet, would
     * unlock the most otherwise-unroutable prompts. See the "Capability Gap
     * Analysis" section below for the exact definition of "unlock".
     *
     * @return an unmodifiable list of gaps, sorted by unlockedPromptCount desc, then
     *         by capability declaration order; at most 'limit' entries
     * @throws IllegalArgumentException if prompts is null, contains null, or limit is non-positive
     */
    List<CapabilityGap> analyzeCapabilityGaps(List<Prompt> prompts, int limit);

    /**
     * Computes aggregate statistics over the current fleet and the observed prompts.
     *
     * @throws IllegalArgumentException if observedPrompts is null or contains null
     */
    FleetStatistics getFleetStatistics(List<Prompt> observedPrompts);
}