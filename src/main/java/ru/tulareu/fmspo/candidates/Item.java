package ru.tulareu.fmspo.candidates;

public class Item {

    private final int id;
    private final int[] features;

    public Item(int id, int[] features) {
        this.id = id;
        this.features = features.clone();
    }

    public int getId() {
        return id;
    }

    public int[] getFeatures() {
        return features.clone();
    }

    /** Squared Euclidean distance (integer, deterministic). */
    public int distanceTo(int[] query) {
        int sum = 0;
        for (int i = 0; i < features.length; i++) {
            int d = features[i] - query[i];
            sum += d * d;
        }
        return sum;
    }
}
