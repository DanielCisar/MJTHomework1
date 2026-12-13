package bg.sofia.uni.fmi.mjt.vibe.entity;

import java.math.BigDecimal;
import java.util.Set;

public record Prompt(String id,
                     Set<Capability> requiredCapabilities,
                     int estimatedTokens,
                     BigDecimal maxCostPerKToken,
                     int maxLatencyMillis) {
    public Prompt {
        if (id == null || id.isBlank() || requiredCapabilities == null
                || requiredCapabilities.isEmpty() || estimatedTokens <= 0
                || maxCostPerKToken == null || maxCostPerKToken.signum() < 0
                || maxLatencyMillis < 0) {
            throw new IllegalArgumentException("Constructor was given illegal parameters.");
        }

        CollectionValidator.requireNoNulls(requiredCapabilities);
        requiredCapabilities = Set.copyOf(requiredCapabilities);
    }
}
