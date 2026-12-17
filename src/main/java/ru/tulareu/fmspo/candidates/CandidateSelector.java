package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CandidateSelector {

    private final Index index;

    public CandidateSelector(Index index) {
        this.index = index;
    }

    public List<Item> select(ColdStartQuery query) {
        List<Index.Region> probed = index.probe(query.getFeatures(), query.getNprobe());

        List<Item> pool = new ArrayList<>();
        for (Index.Region region : probed) {
            for (Integer itemId : region.getItemIds()) {
                pool.add(index.getItem(itemId));
            }
        }

        List<Item> allowed = new ArrayList<>();
        for (Item item : pool) {
            if (query.isAllowed(item.getId())) {
                allowed.add(item);
            }
        }

        List<Item> unique = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (Item item : allowed) {
            if (seen.add(item.getId())) {
                unique.add(item);
            }
        }

        final int[] queryFeatures = query.getFeatures();
        unique.sort(Comparator.comparingInt(i -> i.distanceTo(queryFeatures)));

        List<Item> result = new ArrayList<>();
        Map<Integer, Integer> quotaUsage = new LinkedHashMap<>();
        for (Item item : unique) {
            if (result.size() >= query.getBudget()) {
                break;
            }
            int regionId = index.regionOf(item.getId());
            int used = quotaUsage.getOrDefault(regionId, 0);
            if (used < query.getQuotaPerRegion()) {
                result.add(item);
                quotaUsage.put(regionId, used + 1);
            }
        }
        return result;
    }
}
