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
        return select(query, new PipelineTrace(null));
    }

    public List<Item> select(ColdStartQuery query, PipelineTrace trace) {
        List<Index.Region> probed = index.probe(query.getFeatures(), query.getNprobe());
        for (Index.Region region : probed) {
            trace.probed(region.getRegionId(), region.distanceTo(query.getFeatures()));
        }

        List<Item> pool = new ArrayList<>();
        for (Index.Region region : probed) {
            for (Integer itemId : region.getItemIds()) {
                pool.add(index.getItem(itemId));
                trace.collected(itemId);
            }
        }

        List<Item> allowed = new ArrayList<>();
        for (Item item : pool) {
            if (query.isAllowed(item.getId())) {
                allowed.add(item);
            } else {
                trace.blockedDropped(item.getId());
            }
        }

        List<Item> unique = new ArrayList<>();
        Map<Integer, Integer> regionOfKept = new LinkedHashMap<>();
        Set<Integer> seen = new HashSet<>();
        for (Item item : allowed) {
            if (seen.add(item.getId())) {
                unique.add(item);
                regionOfKept.put(item.getId(), index.getRegionOf(item.getId()));
            } else {
                trace.duplicatesDropped(item.getId());
            }
        }

        final int[] queryFeatures = query.getFeatures();
        unique.sort(Comparator.comparingInt(i -> i.distanceTo(queryFeatures)));

        List<Item> result = new ArrayList<>();
        Map<Integer, Integer> quotaUsage = new LinkedHashMap<>();
        for (Item item : unique) {
            if (result.size() >= query.getBudget()) {
                trace.budgetCut(item.getId());
                continue;
            }
            int regionId = regionOfKept.get(item.getId());
            int used = quotaUsage.containsKey(regionId) ? quotaUsage.get(regionId) : 0;
            if (used >= query.getQuotaPerRegion()) {
                trace.quotaRejected(item.getId(), regionId);
                continue;
            }
            quotaUsage.put(regionId, used + 1);
            result.add(item);
            trace.selected(item.getId());
        }

        Invariants.check(result, index, query);
        return result;
    }
}
