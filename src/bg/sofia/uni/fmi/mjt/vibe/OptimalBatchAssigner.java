package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.BatchAssignment;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static bg.sofia.uni.fmi.mjt.vibe.BatchSupport.buildCapacityMap;
import static bg.sofia.uni.fmi.mjt.vibe.BatchSupport.buildResult;
import static bg.sofia.uni.fmi.mjt.vibe.BatchSupport.buildSortedCandidateList;
import static bg.sofia.uni.fmi.mjt.vibe.Graph.EPSILON;

final class OptimalBatchAssigner {
    private static final int SOURCE = 0;

    private final ModelRegistry registry;

    OptimalBatchAssigner(ModelRegistry registry) {
        this.registry = registry;
    }

    private Graph createGraph(List<Candidate> usable,
                              Map<String, Integer> capacityLeft,
                              Map<String, Integer> promptNode,
                              Map<String, Integer> modelNode, int sink) {
        Graph graph = new Graph(sink + 1);

        for (int node : promptNode.values()) {
            graph.addEdge(SOURCE, node, 1, 0.0);
        }

        for (Map.Entry<String, Integer> entry : modelNode.entrySet()) {
            graph.addEdge(entry.getValue(), sink, capacityLeft.get(entry.getKey()), 0.0);
        }

        for (Candidate candidate : usable) {
            graph.addEdge(promptNode.get(candidate.prompt().id()),
                    modelNode.get(candidate.model().id()), 1, -candidate.score());
        }

        return graph;
    }

    private double maxScore(List<Candidate> candidates, Set<String> assignedPrompts,
                            Map<String, Integer> capacityLeft) {
        Map<String, Integer> promptNode = new HashMap<>();
        Map<String, Integer> modelNode = new HashMap<>();
        List<Candidate> usable = new ArrayList<>();
        int nextNode = 1;

        for (Candidate candidate : candidates) {
            String promptId = candidate.prompt().id();
            String modelId = candidate.model().id();
            if (assignedPrompts.contains(promptId) || capacityLeft.get(modelId) == 0) {
                continue;
            }

            usable.add(candidate);
            if (!promptNode.containsKey(promptId)) {
                promptNode.put(promptId, nextNode++);
            }
            if (!modelNode.containsKey(modelId)) {
                modelNode.put(modelId, nextNode++);
            }
        }

        int sink = nextNode;
        Graph graph = createGraph(usable, capacityLeft, promptNode, modelNode, sink);

        return graph.maxScore(SOURCE, sink);
    }

    private double findDesiredSolution(Map<String, String> promptToModel,
                                       List<Candidate> candidates,
                                       Set<String> assigned,
                                       Map<String, Integer> capacityLeft,
                                       double optimal) {
        double fixedScore = 0.0;
        for (Candidate candidate : candidates) {
            String promptId = candidate.prompt().id();
            String modelId = candidate.model().id();
            int capacity = capacityLeft.get(modelId);
            if (assigned.contains(promptId) || capacity == 0) {
                continue;
            }

            assigned.add(promptId);
            capacityLeft.put(modelId, capacity - 1);

            double rest = maxScore(candidates, assigned, capacityLeft);

            if (fixedScore + candidate.score() + rest >= optimal - EPSILON) {
                promptToModel.put(promptId, modelId);
                fixedScore += candidate.score();
            } else {
                assigned.remove(promptId);
                capacityLeft.put(modelId, capacity);
            }
        }
        return fixedScore;
    }

    BatchAssignment routeBatchOptimal(List<Prompt> prompts, ScoringStrategy strategy) {
        List<Candidate> candidates = buildSortedCandidateList(registry.all(), prompts, strategy);
        Map<String, Integer> capacityLeft = buildCapacityMap(registry.all());
        Set<String> assigned = new HashSet<>();

        double optimal = maxScore(candidates, assigned, capacityLeft);

        Map<String, String> promptToModel = new HashMap<>();
        double totalScore = findDesiredSolution(promptToModel, candidates, assigned, capacityLeft, optimal);

        return buildResult(prompts, promptToModel, totalScore);
    }
}
