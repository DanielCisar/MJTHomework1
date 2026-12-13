package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import bg.sofia.uni.fmi.mjt.vibe.entity.RoutingResult;
import bg.sofia.uni.fmi.mjt.vibe.exceptions.NoEligibleModelException;
import bg.sofia.uni.fmi.mjt.vibe.scoring.ScoringStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SinglePromptRouterTest {

    private static final double DELTA = 1e-9;

    @Mock
    private ScoringStrategy strategy;

    private final ModelRegistry registry = new ModelRegistry();
    private final SinglePromptRouter router = new SinglePromptRouter(registry);
    private final Prompt prompt = new Prompt("p", Set.of(Capability.CODING), 100, new BigDecimal("10.00"), 1000);

    @Test
    void testChoosesHighestScoreAndRanksAlternatives() {
        Model low = register(model("a", Capability.CODING));
        Model best = register(model("b", Capability.CODING));
        Model middle = register(model("c", Capability.CODING));
        when(strategy.score(low, prompt)).thenReturn(0.2);
        when(strategy.score(best, prompt)).thenReturn(0.9);
        when(strategy.score(middle, prompt)).thenReturn(0.5);

        RoutingResult result = router.route(prompt, strategy);

        assertEquals(best, result.chosenModel(), "b has the highest score");
        assertEquals(0.9, result.score(), DELTA, "The result should carry the chosen model's score");
        assertEquals(List.of(middle, low), result.alternatives(), "Alternatives should be ranked best first");
    }

    @Test
    void testBreaksScoreTiesById() {
        Model b = register(model("b", Capability.CODING));
        Model a = register(model("a", Capability.CODING));

        RoutingResult result = router.route(prompt, strategy);

        assertEquals(a, result.chosenModel(), "With equal scores the smaller id should be chosen");
        assertEquals(List.of(b), result.alternatives(), "The other model is the only alternative");
    }

    @Test
    void testIgnoresIneligibleModels() {
        Model vision = register(model("a-vision", Capability.VISION));
        Model coding = register(model("z-coding", Capability.CODING));

        RoutingResult result = router.route(prompt, strategy);

        assertEquals(coding, result.chosenModel(), "The VISION model cannot serve a CODING prompt");
        assertTrue(result.alternatives().isEmpty(), "An ineligible model should not appear as an alternative");
        verify(strategy, never()).score(vision, prompt);
    }

    @Test
    void testThrowsWhenNoModelIsEligible() {
        register(model("vision", Capability.VISION));

        assertThrows(NoEligibleModelException.class, () -> router.route(prompt, strategy),
                "Without an eligible model routing should fail");
    }

    private Model register(Model model) {
        registry.add(model);
        return model;
    }

    private static Model model(String id, Capability capability) {
        return new Model(id, Set.of(capability), new BigDecimal("1.00"), 100, 10_000, 0.5, 1);
    }
}
