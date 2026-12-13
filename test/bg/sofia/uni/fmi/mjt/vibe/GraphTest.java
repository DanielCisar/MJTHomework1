package bg.sofia.uni.fmi.mjt.vibe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GraphTest {

    private static final double DELTA = 1e-9;

    private static final int SOURCE = 0;
    private static final int P1 = 1;
    private static final int P2 = 2;
    private static final int A = 3;
    private static final int B = 4;
    private static final int SINK = 5;
    private static final int NODES = 6;

    @Test
    void testGraphWithoutEdgesHasZeroScore() {
        Graph graph = new Graph(NODES);

        assertEquals(0.0, graph.maxScore(SOURCE, SINK), DELTA, "Without a path to the sink nothing can be assigned");
    }

    @Test
    void testSinglePathGivesItsScore() {
        Graph graph = new Graph(NODES);
        graph.addEdge(SOURCE, P1, 1, 0.0);
        graph.addEdge(P1, A, 1, -0.7);
        graph.addEdge(A, SINK, 1, 0.0);

        assertEquals(0.7, graph.maxScore(SOURCE, SINK), DELTA, "The only path carries a score of 0.7");
    }

    @Test
    void testReroutesThroughReverseEdge() {
        Graph graph = assignmentGraph(0.90, 0.85, 0.80, 1);

        assertEquals(1.65, graph.maxScore(SOURCE, SINK), DELTA,
                "The second path should move p1 from A to B through the reverse edge (0.85 + 0.80)");
    }

    @Test
    void testStopsWhenNextPathIsNotProfitable() {
        Graph graph = assignmentGraph(1.00, 0.10, 0.10, 1);

        assertEquals(1.0, graph.maxScore(SOURCE, SINK), DELTA,
                "Moving p1 to B to make room for p2 would lower the total, so the flow should stop at 1.0");
    }

    @Test
    void testSinkCapacityAllowsSeveralAssignments() {
        Graph graph = new Graph(NODES);
        graph.addEdge(SOURCE, P1, 1, 0.0);
        graph.addEdge(SOURCE, P2, 1, 0.0);
        graph.addEdge(P1, A, 1, -0.5);
        graph.addEdge(P2, A, 1, -0.4);
        graph.addEdge(A, SINK, 2, 0.0);

        assertEquals(0.9, graph.maxScore(SOURCE, SINK), DELTA, "A has capacity 2, so both prompts fit");
    }

    @Test
    void testSinkCapacityLimitsAssignments() {
        Graph graph = new Graph(NODES);
        graph.addEdge(SOURCE, P1, 1, 0.0);
        graph.addEdge(SOURCE, P2, 1, 0.0);
        graph.addEdge(P1, A, 1, -0.5);
        graph.addEdge(P2, A, 1, -0.4);
        graph.addEdge(A, SINK, 1, 0.0);

        assertEquals(0.5, graph.maxScore(SOURCE, SINK), DELTA, "A has capacity 1, so only the better prompt fits");
    }

    @Test
    void testZeroScoreEdgeIsNotUsed() {
        Graph graph = new Graph(NODES);
        graph.addEdge(SOURCE, P1, 1, 0.0);
        graph.addEdge(P1, A, 1, 0.0);
        graph.addEdge(A, SINK, 1, 0.0);

        assertEquals(0.0, graph.maxScore(SOURCE, SINK), DELTA, "A path with cost 0 does not improve the total");
    }

    private static Graph assignmentGraph(double p1a, double p1b, double p2a, int capacity) {
        Graph graph = new Graph(NODES);
        graph.addEdge(SOURCE, P1, 1, 0.0);
        graph.addEdge(SOURCE, P2, 1, 0.0);
        graph.addEdge(A, SINK, capacity, 0.0);
        graph.addEdge(B, SINK, capacity, 0.0);
        graph.addEdge(P1, A, 1, -p1a);
        graph.addEdge(P1, B, 1, -p1b);
        graph.addEdge(P2, A, 1, -p2a);
        return graph;
    }
}
