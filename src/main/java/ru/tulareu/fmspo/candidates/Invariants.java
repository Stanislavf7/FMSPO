package ru.tulareu.fmspo.candidates;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Runtime checks for properties I1-I4, S1-S2. */
public final class Invariants {

    private Invariants() {
    }

    public static void check(List<Item> result, Index index, ColdStartQuery query) {
        Set<Integer> ids = new HashSet<>();
        int[] perRegion = new int[index.getRegions().size() + 1];

        for (Item item : result) {
            if (!ids.add(item.getId())) {
                throw new IllegalStateException("I2: duplicate item i" + item.getId());
            }
            if (index.getItem(item.getId()) == null) {
                throw new IllegalStateException("I3: item i" + item.getId() + " is not in catalog");
            }
            if (!query.isAllowed(item.getId())) {
                throw new IllegalStateException("S1: blocked item i" + item.getId());
            }
            perRegion[index.getRegionOf(item.getId())]++;
        }

        if (result.size() > query.getBudget()) {
            throw new IllegalStateException("I4: result size " + result.size()
                    + " exceeds budget " + query.getBudget());
        }
        for (int region = 1; region < perRegion.length; region++) {
            if (perRegion[region] > query.getQuotaPerRegion()) {
                throw new IllegalStateException("S2: region r" + region + " has "
                        + perRegion[region] + " items, quota " + query.getQuotaPerRegion());
            }
        }
        if (!index.partitionHolds()) {
            throw new IllegalStateException("I1: catalog partition is broken");
        }
    }
}
