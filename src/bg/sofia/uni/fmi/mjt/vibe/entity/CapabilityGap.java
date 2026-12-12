package bg.sofia.uni.fmi.mjt.vibe.entity;

public record CapabilityGap(Capability capability, int unlockedPromptCount)  implements Comparable<CapabilityGap> {
    public CapabilityGap {
        if (capability == null || unlockedPromptCount < 0) {
            throw new IllegalArgumentException("Constructor was given illegal parameters.");
        }
    }

    @Override
    public int compareTo(CapabilityGap o) {
        int byUnlockedPromptCount = Integer.compare(o.unlockedPromptCount(), this.unlockedPromptCount());
        if (byUnlockedPromptCount != 0) {
            return byUnlockedPromptCount;
        }

        return this.capability().compareTo(o.capability());
    }
}
