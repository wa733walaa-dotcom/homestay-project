package com.homestay.recommend;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cosine similarity + mean-centered scores, aligned with Python {@code matrix_cf.py}.
 */
public final class MatrixCf {

    private MatrixCf() {
    }

    public static double cosineDict(Map<Integer, Double> rA, Map<Integer, Double> rB) {
        Set<Integer> common = new HashSet<>(rA.keySet());
        common.retainAll(rB.keySet());
        if (common.isEmpty()) {
            return 0.0;
        }
        if (common.size() == 1) {
            int i = common.iterator().next();
            return 1.0 / (1.0 + Math.abs(rA.get(i) - rB.get(i)));
        }
        double dot = 0.0;
        double na = 0.0;
        double nb = 0.0;
        for (int i : common) {
            double va = rA.get(i);
            double vb = rB.get(i);
            dot += va * vb;
            na += va * va;
            nb += vb * vb;
        }
        if (na < 1e-12 || nb < 1e-12) {
            return 0.0;
        }
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    public static double meanRating(Map<Integer, Double> r) {
        if (r.isEmpty()) {
            return 3.0;
        }
        double s = 0.0;
        for (double v : r.values()) {
            s += v;
        }
        return s / r.size();
    }

    public record Pred(int listingId, double score) {
    }

    public static List<Pred> predictUserBased(
            Map<Integer, Double> rU,
            Map<Integer, Map<Integer, Double>> neighborRatings,
            int kNeighbors,
            int topN
    ) {
        if (rU.size() < 1) {
            return List.of();
        }
        List<Map.Entry<Integer, Double>> sims = new ArrayList<>();
        for (Map.Entry<Integer, Map<Integer, Double>> e : neighborRatings.entrySet()) {
            double s = cosineDict(rU, e.getValue());
            if (s > 0) {
                sims.add(Map.entry(e.getKey(), s));
            }
        }
        sims.sort(Comparator.comparingDouble(Map.Entry<Integer, Double>::getValue).reversed());
        List<Map.Entry<Integer, Double>> topNeighbors = sims.subList(0, Math.min(kNeighbors, sims.size()));
        if (topNeighbors.isEmpty()) {
            return List.of();
        }

        double meanU = meanRating(rU);
        Map<Integer, Double> neighborMeans = new HashMap<>();
        for (Map.Entry<Integer, Map<Integer, Double>> e : neighborRatings.entrySet()) {
            neighborMeans.put(e.getKey(), meanRating(e.getValue()));
        }

        Set<Integer> candidateItems = new HashSet<>();
        for (Map.Entry<Integer, Double> ne : topNeighbors) {
            int vid = ne.getKey();
            for (int lid : neighborRatings.get(vid).keySet()) {
                if (!rU.containsKey(lid)) {
                    candidateItems.add(lid);
                }
            }
        }

        List<Pred> predictions = new ArrayList<>();
        for (int iid : candidateItems) {
            double num = 0.0;
            double den = 0.0;
            for (Map.Entry<Integer, Double> ne : topNeighbors) {
                int vid = ne.getKey();
                double sim = ne.getValue();
                Map<Integer, Double> rV = neighborRatings.get(vid);
                if (!rV.containsKey(iid)) {
                    continue;
                }
                double rvMean = neighborMeans.get(vid);
                num += sim * (rV.get(iid) - rvMean);
                den += Math.abs(sim);
            }
            if (den < 1e-12) {
                continue;
            }
            double pred = meanU + num / den;
            pred = Math.max(1.0, Math.min(5.0, pred));
            predictions.add(new Pred(iid, pred));
        }
        predictions.sort(Comparator.comparingDouble(Pred::score).reversed());
        return predictions.subList(0, Math.min(topN, predictions.size()));
    }
}
