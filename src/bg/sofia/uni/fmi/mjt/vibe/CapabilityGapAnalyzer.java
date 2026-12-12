package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;
import bg.sofia.uni.fmi.mjt.vibe.entity.CapabilityGap;
import bg.sofia.uni.fmi.mjt.vibe.entity.Model;
import bg.sofia.uni.fmi.mjt.vibe.entity.Prompt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static bg.sofia.uni.fmi.mjt.vibe.Eligibility.latencyCostTokensAreNotMet;

final class CapabilityGapAnalyzer {
    private final ModelRegistry registry;

    CapabilityGapAnalyzer(ModelRegistry registry) {
        this.registry = registry;
    }

    private Set<Capability> buildFleetCapabilitiesSet() {
        Set<Capability> fleetCapabilities = new HashSet<>();
        for (Model model : registry.all()) {
            fleetCapabilities.addAll(model.capabilities());
        }

        return Collections.unmodifiableSet(fleetCapabilities);
    }

    private List<CapabilityGap> buildSortedCapabilityGapList(CapabilityCounter capabilityCounter) {
        List<CapabilityGap> capabilityGapList = new ArrayList<>();
        for (Capability capability : Capability.values()) {
            int count = capabilityCounter.get(capability);

            if (count > 0) {
                CapabilityGap gap = new CapabilityGap(capability, count);
                capabilityGapList.add(gap);
            }
        }

        Collections.sort(capabilityGapList);

        return capabilityGapList;
    }

    private Capability returnSingleMissingCapability(Prompt prompt, Model model) {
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

    List<CapabilityGap> analyzeCapabilityGaps(List<Prompt> prompts, int limit) {
        CapabilityCounter capabilityCounter = new CapabilityCounter();
        Set<Capability> fleetCapabilities = buildFleetCapabilitiesSet();

        for (Prompt prompt : prompts) {
            if (!registry.eligibleFor(prompt).isEmpty()) {
                continue;
            }

            for (Model model : registry.all()) {
                if (latencyCostTokensAreNotMet(prompt, model)) {
                    continue;
                }

                Capability toAdd = returnSingleMissingCapability(prompt, model);
                if (toAdd == null || fleetCapabilities.contains(toAdd)) {
                    continue;
                }
                capabilityCounter.add(toAdd);
                break;
            }
        }

        List<CapabilityGap> capabilityGapList = buildSortedCapabilityGapList(capabilityCounter);
        return List.copyOf(capabilityGapList.subList(0, Math.min(limit, capabilityGapList.size())));
    }

}
