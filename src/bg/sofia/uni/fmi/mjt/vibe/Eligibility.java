package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

import java.util.Set;

final class Eligibility {
    private Eligibility() {

    }

    static boolean requirementsAreMet(Set<Capability> requirements, Set<Capability> capabilities) {
        for (Capability requirement : requirements) {
            if (!capabilities.contains(requirement)) {
                return false;
            }
        }

        return true;
    }

    static boolean constraintsAreNotMet(Prompt prompt, Model model) {
        return prompt.estimatedTokens() > model.contextWindowTokens()
                || !requirementsAreMet(prompt.requiredCapabilities(), model.capabilities())
                || model.costPerKToken().compareTo(prompt.maxCostPerKToken()) > 0
                || model.latencyMillis() > prompt.maxLatencyMillis();
    }

    static Capability returnSingleMissingCapability(Prompt prompt, Model model) {
        Capability toAdd = null;

        for (Capability capability : prompt.requiredCapabilities()) {
            if (!model.capabilities().contains(capability)) {
                if (toAdd != null) {
                    return null;
                }
                toAdd = capability;
            }
        }

        return toAdd;
    }

    static boolean latencyCostTokensAreNotMet(Prompt prompt, Model model) {
        return prompt.estimatedTokens() > model.contextWindowTokens()
                || model.costPerKToken().compareTo(prompt.maxCostPerKToken()) > 0
                || model.latencyMillis() > prompt.maxLatencyMillis();
    }

}
