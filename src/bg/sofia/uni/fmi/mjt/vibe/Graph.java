package bg.sofia.uni.fmi.mjt.vibe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

final class Graph {
    static final double EPSILON = 1e-9;

    private static final class Edge {
        private final int to;
        private int capacity;
        private final double cost;

        Edge(int to, int capacity, double cost) {
            this.to = to;
            this.capacity = capacity;
            this.cost = cost;
        }
    }

    private final List<Edge> edges;
    private final List<List<Integer>> adjacency;

    Graph(int nodeCount) {
        this.edges = new ArrayList<>();
        this.adjacency = new ArrayList<>();

        for (int i = 0; i < nodeCount; i++) {
            adjacency.add(new ArrayList<>());
        }
    }

    void addEdge(int from, int to, int capacity, double cost) {
        adjacency.get(from).add(edges.size());
        edges.add(new Edge(to, capacity, cost));
        adjacency.get(to).add(edges.size());
        edges.add(new Edge(from, 0, -cost));
    }

    private void shortestPath(int source, double[] dist, int[] parentEdge) {
        int n = adjacency.size();
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(parentEdge, -1);

        dist[source] = 0.0;
        boolean[] inq = new boolean[n];
        Arrays.fill(inq, false);
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(source);
        inq[source] = true;

        while (!queue.isEmpty()) {
            int u = queue.poll();
            inq[u] = false;

            for (int edgePtr : adjacency.get(u)) {
                Edge edge = edges.get(edgePtr);
                int v = edge.to;
                if (edge.capacity > 0 && dist[v] - EPSILON > dist[u] + edge.cost) {
                    dist[v] = dist[u] + edge.cost;
                    parentEdge[v] = edgePtr;
                    if (!inq[v]) {
                        inq[v] = true;
                        queue.add(v);
                    }
                }
            }
        }
    }

    double maxScore(int source, int sink) {
        int n = adjacency.size();
        double[] dist = new double[n];
        int[] parentEdge = new int[n];
        double total = 0.0;

        while (true) {
            shortestPath(source, dist, parentEdge);

            if (dist[sink] == Double.POSITIVE_INFINITY || dist[sink] > -EPSILON) {
                break;
            }

            // променя графа на следващо търсене
            int node = sink;
            while (node != source) {
                int edgePtr = parentEdge[node];
                edges.get(edgePtr).capacity -= 1;
                edges.get(edgePtr ^ 1).capacity += 1;
                node = edges.get(edgePtr ^ 1).to;
            }

            total += dist[sink];
        }

        return -total;
    }

}
