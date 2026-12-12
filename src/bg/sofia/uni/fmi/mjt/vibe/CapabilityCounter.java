package bg.sofia.uni.fmi.mjt.vibe;

import bg.sofia.uni.fmi.mjt.vibe.entity.Capability;

import java.util.HashMap;
import java.util.Map;

final class CapabilityCounter {
    private final Map<Capability, Integer> capabilityAndCount;

    CapabilityCounter() {
        this.capabilityAndCount = new HashMap<>();

        for (Capability capability : Capability.values()) {
            this.capabilityAndCount.put(capability, 0);
        }
    }

    void add(Capability capability) {
        capabilityAndCount.put(capability, capabilityAndCount.get(capability) + 1);
    }

    int get(Capability capability) {
        return capabilityAndCount.get(capability);
    }

    Capability mostCommon() {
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
}
