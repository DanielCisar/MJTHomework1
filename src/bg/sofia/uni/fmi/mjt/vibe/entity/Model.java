package bg.sofia.uni.fmi.mjt.vibe.entity;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

public record Model(String id,
                    Set<Capability> capabilities,
                    BigDecimal costPerKToken,
                    int latencyMillis,
                    int contextWindowTokens,
                    double qualityScore,
                    int capacity) {
    public Model {
        if (id == null || id.isBlank() || capabilities == null || capabilities.isEmpty()
                || costPerKToken == null || costPerKToken.signum() < 0 || latencyMillis < 0
                || contextWindowTokens <= 0 || qualityScore < 0 || qualityScore > 1
                || capacity < 1) {
            throw new IllegalArgumentException("Constructor was given illegal parameters.");
        }

        CollectionValidator.requireNoNulls(capabilities);
        capabilities = Set.copyOf(capabilities);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        Model model = (Model) o;
        return Objects.equals(id, model.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
