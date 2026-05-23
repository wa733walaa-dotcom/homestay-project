package com.homestay.service;

import com.homestay.entity.Listing;
import com.homestay.repo.ListingRepository;
import com.homestay.repo.UserListingBehaviorRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ranking / backfill logic aligned with Python {@code room_type_boost.py}.
 */
@Service
public class RoomTypeBoostService {

    private static final double CLICK = 3.0;
    private static final double VIEW = 1.0;
    private static final double DECAY_HALF_LIFE_DAYS = 7.0;
    private static final double W_LISTING = 5.0;
    private static final double W_ROOM_TYPE = 2.2;
    private static final double W_PROPERTY_TYPE = 1.4;
    private static final double W_CITY = 1.6;
    private static final double W_NEIGHBOURHOOD = 1.0;
    private static final double W_PRICE_MATCH = 0.45;
    private static final double W_POPULARITY = 0.38;
    private static final double W_CF_PRED = 1.85;
    private static final String UNK = "__unknown__";

    private final UserListingBehaviorRepository behaviorRepository;
    private final ListingRepository listingRepository;

    public RoomTypeBoostService(
            UserListingBehaviorRepository behaviorRepository,
            ListingRepository listingRepository
    ) {
        this.behaviorRepository = behaviorRepository;
        this.listingRepository = listingRepository;
    }

    private static Sort hotSort() {
        return Sort.by(Sort.Order.desc("reviewsCount"), Sort.Order.asc("id"));
    }

    public static final class UserPreferenceSignals {
        public final Map<Integer, Double> listing = new HashMap<>();
        public final Map<String, Double> roomType = new HashMap<>();
        public final Map<String, Double> propertyType = new HashMap<>();
        public final Map<String, Double> city = new HashMap<>();
        public final Map<String, Double> neighbourhood = new HashMap<>();
        public double priceWeightedSum = 0.0;
        public double priceWeightSum = 0.0;

        public Double preferredPrice() {
            if (priceWeightSum < 1e-9) {
                return null;
            }
            return priceWeightedSum / priceWeightSum;
        }

        public boolean isEmpty() {
            return listing.isEmpty()
                    && roomType.isEmpty()
                    && propertyType.isEmpty()
                    && city.isEmpty()
                    && neighbourhood.isEmpty()
                    && priceWeightSum <= 0;
        }
    }

    private static String keyStr(String v) {
        String t = v == null ? "" : v.trim();
        return t.isEmpty() ? UNK : t;
    }

    private static double timeDecay(Instant createdAt) {
        if (createdAt == null) {
            return 1.0;
        }
        long delta = ChronoUnit.SECONDS.between(createdAt, Instant.now());
        if (delta < 0) {
            delta = 0;
        }
        double days = delta / 86400.0;
        return Math.pow(0.5, days / DECAY_HALF_LIFE_DAYS);
    }

    private static double s(String action, Instant createdAt) {
        double base = "click".equalsIgnoreCase(action) ? CLICK : VIEW;
        return base * timeDecay(createdAt);
    }

    public UserPreferenceSignals loadUserPreferenceSignals(int appUserId, int eventLimit) {
        UserPreferenceSignals sig = new UserPreferenceSignals();
        List<Object[]> rows = behaviorRepository.findRecentWithListing(
                appUserId,
                PageRequest.of(0, eventLimit)
        );
        for (Object[] row : rows) {
            Long lid = ((Number) row[0]).longValue();
            String action = row[1] != null ? String.valueOf(row[1]) : "";
            Instant ca = null;
            if (row[2] instanceof Instant i) {
                ca = i;
            }
            String rt = row[3] != null ? String.valueOf(row[3]) : null;
            String pt = row[4] != null ? String.valueOf(row[4]) : null;
            String city = row[5] != null ? String.valueOf(row[5]) : null;
            String nbh = row[6] != null ? String.valueOf(row[6]) : null;
            double pv = 0.0;
            if (row[7] != null) {
                try {
                    pv = ((Number) row[7]).doubleValue();
                } catch (Exception ignored) {
                }
            }
            double w = s(action, ca);
            int ik = lid.intValue();
            sig.listing.merge(ik, w, Double::sum);
            sig.roomType.merge(keyStr(rt), w, Double::sum);
            sig.propertyType.merge(keyStr(pt), w, Double::sum);
            sig.city.merge(keyStr(city), w, Double::sum);
            sig.neighbourhood.merge(keyStr(nbh), w, Double::sum);
            if (pv > 0) {
                sig.priceWeightedSum += pv * w;
                sig.priceWeightSum += w;
            }
        }
        return sig;
    }

    private static double normInMap(Map<?, Double> d, Object key) {
        if (d == null || d.isEmpty()) {
            return 0.0;
        }
        double mx = d.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        if (mx <= 0) {
            return 0.0;
        }
        return d.getOrDefault(key, 0.0) / mx;
    }

    private static double priceMatchScore(double listingPrice, Double pref) {
        if (pref == null || pref <= 0 || listingPrice <= 0) {
            return 0.0;
        }
        double rel = Math.abs(listingPrice - pref) / pref;
        return 1.0 / (1.0 + rel);
    }

    private static double popularityScore(int reviewsCount) {
        return Math.log1p(Math.max(0, reviewsCount)) / Math.log1p(8000.0);
    }

    private static double cfScore(Double predicted) {
        if (predicted == null) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (predicted - 1.0) / 4.0));
    }

    public double compositePersonalScore(Map<String, Object> item, UserPreferenceSignals signals) {
        @SuppressWarnings("unchecked")
        Map<String, Object> L = (Map<String, Object>) item.get("listing");
        int lid = ((Number) L.get("id")).intValue();
        double sc = 0.0;
        sc += W_LISTING * normInMap(signals.listing, lid);
        sc += W_ROOM_TYPE * normInMap(signals.roomType, keyStr((String) L.get("room_type")));
        sc += W_PROPERTY_TYPE * normInMap(signals.propertyType, keyStr((String) L.get("property_type")));
        sc += W_CITY * normInMap(signals.city, keyStr((String) L.get("city")));
        sc += W_NEIGHBOURHOOD * normInMap(signals.neighbourhood, keyStr((String) L.get("neighbourhood")));
        Double prefP = signals.preferredPrice();
        double lp = 0.0;
        if (L.get("price") instanceof Number n) {
            lp = n.doubleValue();
        }
        sc += W_PRICE_MATCH * priceMatchScore(lp, prefP);
        int rc = 0;
        if (L.get("reviews_count") instanceof Number n) {
            rc = n.intValue();
        }
        sc += W_POPULARITY * popularityScore(rc);
        sc += W_CF_PRED * cfScore((Double) item.get("predicted_rating"));
        return sc;
    }

    public List<Map<String, Object>> rerankRecommendItems(List<Map<String, Object>> items, UserPreferenceSignals signals) {
        if (items == null || items.isEmpty() || signals == null || signals.isEmpty()) {
            return items;
        }
        List<Map<String, Object>> copy = new ArrayList<>(items);
        copy.sort(Comparator.comparingDouble((Map<String, Object> it) -> -compositePersonalScore(it, signals)));
        return copy;
    }

    private static List<String> topNKeys(Map<String, Double> d, int n, Set<String> skip) {
        return d.entrySet().stream()
                .filter(e -> !skip.contains(e.getKey()) && e.getValue() > 0)
                .sorted(Comparator.comparingDouble(Map.Entry<String, Double>::getValue).reversed())
                .limit(n)
                .map(Map.Entry::getKey)
                .toList();
    }

    public List<Map<String, Object>> blendBehaviorPriority(
            List<Map<String, Object>> items,
            UserPreferenceSignals signals,
            int topN
    ) {
        if (topN < 1) {
            return List.of();
        }
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        if (signals == null || signals.isEmpty()) {
            return new ArrayList<>(items.subList(0, Math.min(topN, items.size())));
        }

        List<Map<String, Object>> ranked = rerankRecommendItems(items, signals);
        ranked = new ArrayList<>(ranked.subList(0, Math.min(topN, ranked.size())));

        Set<Integer> seedIds = items.stream()
                .map(it -> ((Number) ((Map<?, ?>) it.get("listing")).get("id")).intValue())
                .collect(Collectors.toSet());
        Set<Long> used = seedIds.stream().map(Integer::longValue).collect(Collectors.toCollection(HashSet::new));
        List<Map<String, Object>> head = new ArrayList<>();

        if (!signals.listing.isEmpty()) {
            List<Integer> lids = signals.listing.entrySet().stream()
                    .sorted(Comparator.comparingDouble(Map.Entry<Integer, Double>::getValue).reversed())
                    .map(Map.Entry::getKey)
                    .toList();
            for (int lid : lids) {
                if (head.size() >= Math.min(8, topN)) {
                    break;
                }
                if (used.contains((long) lid)) {
                    continue;
                }
                Listing row = listingRepository.findById((long) lid).orElse(null);
                if (row != null && row.isActive()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("listing", ListingMapper.listingToDict(row));
                    m.put("predicted_rating", null);
                    head.add(m);
                    used.add(row.getId());
                }
            }
        }

        List<String> prefTypes = topNKeys(signals.roomType, 4, Set.of(UNK));
        List<String> prefCities = topNKeys(signals.city, 2, Set.of(UNK));

        List<Map<String, Object>> injected = new ArrayList<>();
        for (String rt : prefTypes) {
            int need = topN - head.size() - injected.size();
            if (need <= 0) {
                break;
            }
            List<Listing> got = new ArrayList<>();
            if (!prefCities.isEmpty()) {
                for (String cy : prefCities) {
                    if (got.size() >= need) {
                        break;
                    }
                    List<Listing> batch;
                    if (used.isEmpty()) {
                        batch = listingRepository.findByRoomTypeAndCityOrderByReviewsCountDescIdAsc(
                                rt,
                                cy,
                                PageRequest.of(0, need - got.size(), hotSort())
                        );
                    } else {
                        batch = listingRepository.findByRoomTypeAndCityAndIdNotInOrderByReviewsCountDescIdAsc(
                                rt,
                                cy,
                                used,
                                PageRequest.of(0, need - got.size(), hotSort())
                        );
                    }
                    for (Listing r : batch) {
                        if (r.isActive() && !used.contains(r.getId())) {
                            got.add(r);
                            used.add(r.getId());
                        }
                    }
                }
            }
            if (got.size() < need) {
                int moreNeed = need - got.size();
                List<Listing> more;
                if (used.isEmpty()) {
                    more = listingRepository.findByRoomTypeOrderByReviewsCountDescIdAsc(
                            rt,
                            PageRequest.of(0, moreNeed, hotSort())
                    );
                } else {
                    more = listingRepository.findByRoomTypeAndIdNotInOrderByReviewsCountDescIdAsc(
                            rt,
                            used,
                            PageRequest.of(0, moreNeed, hotSort())
                    );
                }
                for (Listing r : more) {
                    if (r.isActive() && !used.contains(r.getId())) {
                        got.add(r);
                        used.add(r.getId());
                    }
                }
            }
            for (Listing r : got) {
                if (head.size() + injected.size() >= topN) {
                    break;
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("listing", ListingMapper.listingToDict(r));
                m.put("predicted_rating", null);
                injected.add(m);
            }
        }

        if (head.isEmpty() && injected.isEmpty()) {
            return new ArrayList<>(ranked.subList(0, Math.min(topN, ranked.size())));
        }

        Set<Integer> frontIds = new HashSet<>();
        for (Map<String, Object> x : head) {
            frontIds.add(((Number) ((Map<?, ?>) x.get("listing")).get("id")).intValue());
        }
        for (Map<String, Object> x : injected) {
            frontIds.add(((Number) ((Map<?, ?>) x.get("listing")).get("id")).intValue());
        }

        List<Map<String, Object>> tail = new ArrayList<>();
        for (Map<String, Object> it : ranked) {
            int lid = ((Number) ((Map<?, ?>) it.get("listing")).get("id")).intValue();
            if (frontIds.contains(lid)) {
                continue;
            }
            tail.add(it);
            if (head.size() + injected.size() + tail.size() >= topN) {
                break;
            }
        }

        List<Map<String, Object>> out = new ArrayList<>();
        out.addAll(head);
        out.addAll(injected);
        out.addAll(tail);
        return out.subList(0, Math.min(topN, out.size()));
    }
}
