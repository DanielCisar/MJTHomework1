package bg.sofia.uni.fmi.mjt.vibe.entity;

public record FleetStatistics(int totalModels,
                              Capability mostCommonCapability,
                              Capability mostDemandedCapability,
                              String cheapestModelId,
                              double averageContextWindow) {
    public FleetStatistics {
        if (totalModels < 0  || (cheapestModelId != null && cheapestModelId.isBlank())
                || averageContextWindow < 0) {
            throw new IllegalArgumentException("Constructor was given illegal parameters.");
        }
    }
}
