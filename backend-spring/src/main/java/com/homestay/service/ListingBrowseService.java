package com.homestay.service;

import com.homestay.entity.Listing;
import com.homestay.entity.User;
import com.homestay.repo.ListingRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ListingBrowseService {

    private final ListingRepository listingRepository;
    private final RoomTypeBoostService roomTypeBoostService;

    public ListingBrowseService(ListingRepository listingRepository, RoomTypeBoostService roomTypeBoostService) {
        this.listingRepository = listingRepository;
        this.roomTypeBoostService = roomTypeBoostService;
    }

    private static Specification<Listing> buildSpec(
            String city,
            String neighbourhood,
            String roomType,
            Double priceMin,
            Double priceMax,
            String q
    ) {
        return (root, query, cb) -> {
            List<Predicate> parts = new ArrayList<>();
            if (city != null && !city.isBlank()) {
                parts.add(cb.equal(root.get("city"), city));
            }
            if (neighbourhood != null && !neighbourhood.isBlank()) {
                parts.add(cb.equal(root.get("neighbourhood"), neighbourhood));
            }
            if (roomType != null && !roomType.isBlank()) {
                parts.add(cb.equal(root.get("roomType"), roomType));
            }
            if (priceMin != null) {
                parts.add(cb.ge(root.get("price"), priceMin));
            }
            if (priceMax != null) {
                parts.add(cb.le(root.get("price"), priceMax));
            }
            if (q != null && !q.isBlank()) {
                parts.add(cb.like(root.get("name"), "%" + q + "%"));
            }
            parts.add(cb.isTrue(root.get("active")));
            return parts.isEmpty() ? cb.conjunction() : cb.and(parts.toArray(Predicate[]::new));
        };
    }

    public Map<String, Object> list(
            int page,
            int pageSize,
            String city,
            String neighbourhood,
            String roomType,
            Double priceMin,
            Double priceMax,
            String q,
            Optional<User> currentUser
    ) {
        int p = Math.max(1, page);
        int ps = Math.min(50, Math.max(1, pageSize));
        Specification<Listing> spec = buildSpec(city, neighbourhood, roomType, priceMin, priceMax, q);
        long total = listingRepository.count(spec);
        Sort sort = Sort.by(Sort.Order.desc("reviewsCount"), Sort.Order.asc("id"));

        RoomTypeBoostService.UserPreferenceSignals sig = null;
        if (currentUser.isPresent()) {
            sig = roomTypeBoostService.loadUserPreferenceSignals(currentUser.get().getId(), 300);
        }

        List<Map<String, Object>> items;
        if (sig != null && !sig.isEmpty()) {
            int poolLimit = Math.min(Math.max(ps * 12, ps), 400);
            int start = (p - 1) * ps;
            int fetch = start + poolLimit;
            List<Listing> head = listingRepository.findAll(spec, PageRequest.of(0, fetch, sort)).getContent();
            List<Listing> poolRows;
            if (start >= head.size()) {
                poolRows = List.of();
            } else {
                int end = Math.min(head.size(), start + poolLimit);
                poolRows = head.subList(start, end);
            }
            List<Map<String, Object>> wrapped = new ArrayList<>();
            for (Listing r : poolRows) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("listing", ListingMapper.listingToDict(r));
                m.put("predicted_rating", null);
                wrapped.add(m);
            }
            List<Map<String, Object>> blended = roomTypeBoostService.blendBehaviorPriority(wrapped, sig, ps);
            items = blended.stream().map(x -> (Map<String, Object>) x.get("listing")).toList();
        } else {
            List<Listing> rows = listingRepository.findAll(
                    spec,
                    PageRequest.of(p - 1, ps, sort)
            ).getContent();
            items = rows.stream().map(ListingMapper::listingToDict).toList();
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("items", items);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", data);
        return res;
    }
}
