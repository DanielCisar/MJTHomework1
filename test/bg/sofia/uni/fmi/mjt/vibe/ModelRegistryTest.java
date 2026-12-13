package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ModelRegistryTest {
    private final ModelRegistry registry = new ModelRegistry();

    @Test
    void testAddReturnsTrueForNewModel() {
        assertTrue(registry.add(model("a", Capability.CODING)), "A new id should be added");
    }

    @Test
    void testContainsIsTrueAfterAdd() {
        registry.add(model("a", Capability.CODING));

        assertTrue(registry.contains("a"), "An added id should be found");
    }

    @Test
    void testContainsIsFalseForUnknownId() {
        assertFalse(registry.contains("missing"), "An empty registry contains nothing");
    }

    @Test
    void testAddReturnsFalseForDuplicateId() {
        registry.add(model("a", Capability.CODING));

        assertFalse(registry.add(model("a", Capability.VISION)), "A duplicate id should not be added");
    }

    @Test
    void testAddDoesNotOverwriteExistingModel() {
        Model original = model("a", Capability.CODING);
        registry.add(original);
        registry.add(model("a", Capability.VISION));

        assertSame(original, registry.remove("a"), "The first model with this id should be kept");
    }

    @Test
    void testRemoveReturnsRemovedModel() {
        Model model = model("a", Capability.CODING);
        registry.add(model);

        assertSame(model, registry.remove("a"), "remove should return the removed model");
    }

    @Test
    void testRemoveReturnsNullForUnknownId() {
        assertNull(registry.remove("missing"), "Removing an unknown id should return null");
    }

    @Test
    void testContainsIsFalseAfterRemove() {
        registry.add(model("a", Capability.CODING));
        registry.remove("a");

        assertFalse(registry.contains("a"), "A removed id should not be found");
    }

    @Test
    void testSizeReflectsAddsAndRemoves() {
        registry.add(model("a", Capability.CODING));
        registry.add(model("b", Capability.CODING));
        registry.remove("a");

        assertEquals(1, registry.size(), "Two added and one removed leaves one model");
    }

    @Test
    void testAllIsSortedById() {
        registry.add(model("zeta", Capability.CODING));
        registry.add(model("Beta", Capability.CODING));
        registry.add(model("alpha", Capability.CODING));

        assertEquals(List.of("Beta", "alpha", "zeta"), ids(registry.all()),
                "Models should come in case-sensitive id order");
    }

    @Test
    void testAllIsUnmodifiable() {
        registry.add(model("a", Capability.CODING));
        Collection<Model> all = registry.all();

        assertThrows(UnsupportedOperationException.class, all::clear,
                "Nobody outside the registry should be able to change it through all()");
    }

    @Test
    void testAllIsLiveView() {
        Collection<Model> all = registry.all();

        registry.add(model("late", Capability.CODING));

        assertEquals(List.of("late"), ids(all),
                "A collection obtained earlier should see models added later");
    }

    @Test
    void testEligibleForReturnsOnlyEligibleModelsSortedById() {
        registry.add(model("vision-b", Capability.VISION));
        registry.add(model("coding", Capability.CODING));
        registry.add(model("vision-a", Capability.VISION));
        Prompt needsVision = new Prompt("p", Set.of(Capability.VISION), 100, new BigDecimal("10"), 1000);

        assertEquals(List.of("vision-a", "vision-b"), ids(registry.eligibleFor(needsVision)),
                "Only models with VISION should be returned, sorted by id");
    }

    @Test
    void testEligibleForReturnsEmptyListWhenNoneIsEligible() {
        registry.add(model("coding", Capability.CODING));
        Prompt needsVision = new Prompt("p", Set.of(Capability.VISION), 100, new BigDecimal("10"), 1000);

        assertTrue(registry.eligibleFor(needsVision).isEmpty(), "No model has VISION");
    }

    private static Model model(String id, Capability capability) {
        return new Model(id, Set.of(capability), new BigDecimal("1.00"), 100, 10_000, 0.5, 1);
    }

    private static List<String> ids(Collection<Model> models) {
        List<String> ids = new ArrayList<>();
        for (Model model : models) {
            ids.add(model.id());
        }
        return ids;
    }

    @Test
    void testHasEligibleModelIsTrueWhenSomeModelIsEligible() {
        registry.add(model("coding", Capability.CODING));
        registry.add(model("vision", Capability.VISION));
        Prompt needsVision = new Prompt("p", Set.of(Capability.VISION), 100, new BigDecimal("10"), 1000);

        assertTrue(registry.hasEligibleModel(needsVision), "The VISION model is eligible");
    }

    @Test
    void testHasEligibleModelIsFalseWhenNoneIsEligible() {
        registry.add(model("coding", Capability.CODING));
        Prompt needsVision = new Prompt("p", Set.of(Capability.VISION), 100, new BigDecimal("10"), 1000);

        assertFalse(registry.hasEligibleModel(needsVision), "No model has VISION");
    }
}
