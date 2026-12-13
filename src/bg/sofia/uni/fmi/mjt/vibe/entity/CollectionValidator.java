package bg.sofia.uni.fmi.mjt.vibe.entity;

import java.util.Collection;

final class CollectionValidator {
    private CollectionValidator() {

    }

    static void requireNoNulls(Collection<?> collection) {
        for (Object el : collection) {
            if (el == null) {
                throw new IllegalArgumentException("Collection must not contain null elements.");
            }
        }
    }
}
