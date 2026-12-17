package ru.tulareu.fmspo.candidates;

import java.util.HashSet;
import java.util.Set;

public class ColdStartQuery {

    private final int[] features;
    private final int nprobe;
    private final int budget;
    private final int quotaPerRegion;
    private final Set<Integer> blocked;

    public ColdStartQuery(int[] features, int nprobe, int budget, int quotaPerRegion, Set<Integer> blocked) {
        this.features = features;
        this.nprobe = nprobe;
        this.budget = budget;
        this.quotaPerRegion = quotaPerRegion;
        this.blocked = blocked == null ? Set.of() : new HashSet<>(blocked);
    }

    public int[] getFeatures() {
        return features.clone();
    }

    public int getNprobe() {
        return nprobe;
    }

    public int getBudget() {
        return budget;
    }

    public int getQuotaPerRegion() {
        return quotaPerRegion;
    }

    public Set<Integer> getBlocked() {
        return Set.copyOf(blocked);
    }

    public boolean isAllowed(int itemId) {
        return !blocked.contains(itemId);
    }

    public boolean hasBlocked() {
        return !blocked.isEmpty();
    }
}
