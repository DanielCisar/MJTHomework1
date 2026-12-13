# LLM Prompt Router

A Java engine that routes incoming prompts across a fleet of AI models. It picks the best model for a single prompt, distributes whole batches under per-model capacity limits, and reports which missing capabilities would unlock the most unservable prompts.

## Features

- **Single-prompt routing.** Filters models by hard constraints (required capabilities, context window, cost, latency), then ranks the eligible ones with a pluggable scoring strategy. Returns the best model and the ranked alternatives.
- **Pluggable scoring (Strategy pattern).** Three strategies behind one `ScoringStrategy` interface:

  | Strategy | Score |
  |---|---|
  | Cheapest | `1 / (1 + costPerKToken)` |
  | Fastest | `1 / (1 + latencyMillis / 1000)` |
  | Balanced | weighted sum of cost, speed, quality and context headroom |

- **Batch assignment under capacity limits.** Each model can serve a limited number of prompts per batch. Two algorithms:
  - **Greedy:** fast and deterministic, but not always optimal.
  - **Optimal:** maximizes the total score by modelling the problem as **min-cost max-flow** on a bipartite graph (prompts → models), solved with a queue-based Bellman-Ford (SPFA), since edge costs are negative.
- **Deterministic tie-breaking for optimal solutions.** When several assignments reach the same maximum score, the engine returns the one the greedy order would build: pairs are fixed one by one in greedy order, and a pair is kept only if the rest of the batch can still reach the optimum.
- **Capability gap analysis.** Finds which single missing capability would make the most currently unroutable prompts routable.
- **Fleet statistics.** Most common and most demanded capability, cheapest model, average context window.

## Why greedy is not enough

With capacity 1 per model:

| | model A | model B |
|---|---|---|
| prompt p1 | **0.90** | 0.85 |
| prompt p2 | 0.80 | *not eligible* |

- **Greedy** takes the best pair `(p1, A) = 0.90`. Now `p2` has nowhere to go. Total: **0.90**.
- **Optimal** assigns `(p1, B) + (p2, A)`. Total: **1.65**.

## Design highlights

- **Thin facade.** `VibeOrchestrator` validates input and delegates to single-responsibility components (registry, router, batch assigners, gap analyzer, statistics calculator). Internal classes are package-private.
- **Immutable domain model.** Java records with validation in compact constructors and defensive copies of all collections.
- **Exact money arithmetic.** Prices are `BigDecimal` and are compared with `compareTo`, never `equals` or `double`.
- **Sorted registry.** Models are kept in a `TreeMap`, so results ordered by id come for free.
- **Course constraints.** Written without the Stream API, lambdas or `Optional`, as the assignment required.

## Usage

```java
VibeOrchestrator orchestrator = new VibeOrchestrator();

orchestrator.registerModel(new Model("atlas",
        Set.of(Capability.CODING, Capability.REASONING),
        new BigDecimal("1.50"), 1500, 200_000, 0.95, 1));

Prompt prompt = new Prompt("p1", Set.of(Capability.CODING),
        40_000, new BigDecimal("5.00"), 3000);

RoutingResult result = orchestrator.route(prompt, new BalancedScoringStrategy());
```

## Project structure

```
src/bg/sofia/uni/fmi/mjt/vibe/
├── VibeOrchestrator.java     facade implementing the API
├── api/                      public interface
├── entity/                   immutable records (Model, Prompt, results)
├── scoring/                  scoring strategies
├── exceptions/               domain exceptions
└── ...                       routing, batch assignment, min-cost flow graph, analysis
test/                         JUnit 5 + Mockito tests
```

## Testing

Unit tests with **JUnit 5** and **Mockito** cover every component, including boundary values and validation. Line coverage is **95%**.

The project is an IntelliJ IDEA project with no build tool. To run the tests, open it in IntelliJ, mark `src` as sources and `test` as test sources, add JUnit 5 and Mockito, and run all tests.

Requires **Java 21+**.

## Context

This was the first homework project for the *Modern Java Technologies* course at the Faculty of Mathematics and Informatics, Sofia University. The full assignment (in Bulgarian) is [here](https://github.com/fmi/java-course/tree/master/homeworks/01-vibemjting).
