package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.FleetStatistics;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

import java.util.List;
import java.util.Map;

final class FleetStatisticsCalculator {
    private final ModelRegistry registry;

    FleetStatisticsCalculator(ModelRegistry registry) {
        this.registry = registry;
    }

    private int getTotalModels() {
        return registry.size();
    }

    private Capability returnMostCommonOccurrence(Map<Capability, Integer> capabilityAndCount) {
        int max = 0;
        Capability capability = null;

        for (Map.Entry<Capability, Integer> entry : capabilityAndCount.entrySet()) {
            if (entry.getValue() > max) {
                max = entry.getValue();
                capability = entry.getKey();
            } else if (entry.getValue() == max && capability != null) {
                if (entry.getKey().compareTo(capability) < 0) {
                    capability = entry.getKey();
                }
            }
        }

        return capability;
    }

    private Capability getMostCommonCapability() {
        CapabilityCounter capabilityCounter = new CapabilityCounter();

        for (Model model : registry.all()) {
            for (Capability capability : model.capabilities()) {
                capabilityCounter.add(capability);
            }
        }

        return capabilityCounter.mostCommon();
    }

    private Capability getMostDemandedCapability(List<Prompt> observedPrompts) {
        CapabilityCounter capabilityCounter = new CapabilityCounter();

        for (Prompt prompt : observedPrompts) {
            for (Capability capability : prompt.requiredCapabilities()) {
                capabilityCounter.add(capability);
            }
        }

        return capabilityCounter.mostCommon();
    }

    private String getCheapestModelId() {
        Model cheapest = null;

        for (Model model : registry.all()) {
            if (cheapest == null || model.costPerKToken().compareTo(cheapest.costPerKToken()) < 0) {
                cheapest = model;
            } else if (model.costPerKToken().compareTo(cheapest.costPerKToken()) == 0) {
                if (model.id().compareTo(cheapest.id()) < 0) {
                    cheapest = model;
                }
            }
        }

        if (cheapest == null) {
            return null;
        }

        return cheapest.id();
    }

    private double getAverageContextWindow() {
        int size = registry.size();

        if (size == 0) {
            return 0.0;
        }

        double sum = 0.0;

        for (Model model : registry.all()) {
            sum += model.contextWindowTokens();
        }

        return sum / size;
    }

    FleetStatistics getFleetStatistics(List<Prompt> observedPrompts) {
        int totalModels = getTotalModels();
        Capability mostCommon = getMostCommonCapability();
        Capability mostDemanded = getMostDemandedCapability(observedPrompts);
        String cheapest = getCheapestModelId();
        double average = getAverageContextWindow();

        return new FleetStatistics(totalModels, mostCommon, mostDemanded, cheapest, average);
    }

}
