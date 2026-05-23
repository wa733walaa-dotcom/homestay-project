package com.homestay.service;

import com.homestay.entity.Interaction;
import com.homestay.entity.Listing;
import com.homestay.recommend.MatrixCf;
import com.homestay.repo.InteractionRepository;
import com.homestay.repo.ListingRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CfService {

    private static final int MAX_NEIGHBORS = 5000;
    private static final int MAX_NEIGHBOR_CANDIDATES = 2500;

    private final InteractionRepository interactionRepository;
    private final ListingRepository listingRepository;

    public CfService(InteractionRepository interactionRepository, ListingRepository listingRepository) {
        this.interactionRepository = interactionRepository;
        this.listingRepository = listingRepository;
    }

    private static Sort hotSort() {
        return Sort.by(Sort.Order.desc("reviewsCount"), Sort.Order.asc("id"));
    }

    public Map<Integer, Double> ratingsForUser(long userId) {
        List<Interaction> rows = interactionRepository.findByUserId(userId);
        Map<Integer, Double> m = new LinkedHashMap<>();
        for (Interaction r : rows) {
            m.put(r.getListingId().intValue(), r.getRating());
        }
        return m;
    }

    public List<MatrixCf.Pred> cooccurrenceFallbackCf(long cfUserId, List<Integer> itemsU, int topN) {
        if (itemsU.isEmpty()) {
            return List.of();
        }
        List<Long> lids = itemsU.stream().map(Integer::longValue).toList();
        List<Long> nuIds = interactionRepository.findNeighborUserIds(lids, cfUserId, MAX_NEIGHBORS);
        if (nuIds.isEmpty()) {
            return List.of();
        }
        List<Long> exclude = new ArrayList<>(new HashSet<>(lids));
        List<Object[]> agg = interactionRepository.cooccurAggregate(nuIds, exclude, topN);
        List<MatrixCf.Pred> out = new ArrayList<>();
        for (Object[] row : agg) {
            long lid = ((Number) row[0]).longValue();
            Double avgR = row[1] != null ? ((Number) row[1]).doubleValue() : null;
            double sc = avgR != null ? avgR : 3.0;
            sc = Math.max(1.0, Math.min(5.0, sc));
            out.add(new MatrixCf.Pred((int) lid, Math.round(sc * 10000.0) / 10000.0));
        }
        if (!out.isEmpty()) {
            return out;
        }
        Specification<Listing> hotSpec = (root, q, cb) -> cb.and(
                cb.not(root.get("id").in(lids)),
                cb.isTrue(root.get("active"))
        );
        List<Listing> hot = listingRepository.findAll(hotSpec, PageRequest.of(0, topN, hotSort())).getContent();
        List<MatrixCf.Pred> hotPreds = new ArrayList<>();
        for (Listing r : hot) {
            hotPreds.add(new MatrixCf.Pred(r.getId().intValue(), 4.0));
        }
        return hotPreds;
    }

    public List<Listing> popularListingsEntities(int topN) {
        Specification<Listing> spec = (root, q, cb) -> cb.isTrue(root.get("active"));
        return listingRepository.findAll(spec, PageRequest.of(0, topN, hotSort())).getContent();
    }

    private static List<Long> listingIdsActiveLimited(List<Listing> rows, int topN) {
        return rows.stream().filter(Listing::isActive).map(Listing::getId).limit(topN).toList();
    }

    public record CfResult(List<MatrixCf.Pred> preds, String submode) {
    }

    public CfResult userBasedRecommend(long cfUserId, int topN, int kNeighbors) {
        Map<Integer, Double> rU = ratingsForUser(cfUserId);
        if (rU.size() < 1) {
            return new CfResult(List.of(), "no_interaction");
        }
        List<Integer> itemsU = new ArrayList<>(rU.keySet());
        List<Long> lidLongs = itemsU.stream().map(Integer::longValue).toList();
        List<Long> candidateIds = interactionRepository.findNeighborUserIds(lidLongs, cfUserId, MAX_NEIGHBOR_CANDIDATES);
        if (candidateIds.isEmpty()) {
            List<MatrixCf.Pred> fb = cooccurrenceFallbackCf(cfUserId, itemsU, topN);
            return new CfResult(fb, "cooccur_fallback");
        }
        List<Interaction> allRows = interactionRepository.findByUserIdIn(candidateIds);
        Map<Integer, Map<Integer, Double>> neighborRatings = new HashMap<>();
        for (Interaction row : allRows) {
            neighborRatings
                    .computeIfAbsent(row.getUserId().intValue(), k -> new HashMap<>())
                    .put(row.getListingId().intValue(), row.getRating());
        }
        List<MatrixCf.Pred> preds = MatrixCf.predictUserBased(rU, neighborRatings, kNeighbors, topN);
        if (!preds.isEmpty()) {
            return new CfResult(preds, "cosine");
        }
        List<MatrixCf.Pred> fb = cooccurrenceFallbackCf(cfUserId, itemsU, topN);
        return new CfResult(fb, "cooccur_fallback");
    }

    public List<Long> similarListingsCooccur(long listingId, int topN, int maxUsers) {
        List<Long> uids = interactionRepository.findDistinctUserIdsByListingIdLimited(listingId, maxUsers);
        if (uids.size() < 3) {
            Listing row = listingRepository.findById(listingId).orElse(null);
            if (row != null && row.getCity() != null && !row.getCity().isBlank()) {
                List<Listing> raw = listingRepository.findByCityAndIdNotOrderByReviewsCountDescIdAsc(
                        row.getCity(),
                        listingId,
                        PageRequest.of(0, Math.max(topN * 8, 16), hotSort())
                );
                return listingIdsActiveLimited(raw, topN);
            }
            List<Listing> raw = listingRepository.findByIdNotOrderByReviewsCountDescIdAsc(
                    listingId,
                    PageRequest.of(0, Math.max(topN * 8, 16), hotSort())
            );
            return listingIdsActiveLimited(raw, topN);
        }
        List<Long> pairs = interactionRepository.findListingIdsForCooccurCounter(uids, listingId);
        Map<Long, Long> cnt = pairs.stream().collect(Collectors.groupingBy(x -> x, Collectors.counting()));
        List<Long> sortedIds = cnt.entrySet().stream()
                .filter(e -> !e.getKey().equals(listingId))
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(Map.Entry::getKey)
                .toList();
        if (sortedIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Listing> byId = listingRepository.findAllById(sortedIds).stream()
                .collect(Collectors.toMap(Listing::getId, l -> l));
        List<Long> out = new ArrayList<>();
        for (Long lid : sortedIds) {
            Listing L = byId.get(lid);
            if (L != null && L.isActive()) {
                out.add(lid);
                if (out.size() >= topN) {
                    break;
                }
            }
        }
        return out;
    }
}
