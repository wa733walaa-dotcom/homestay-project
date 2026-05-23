package com.homestay.web;

import com.homestay.entity.Listing;
import com.homestay.repo.ListingRepository;
import com.homestay.repo.ListingReviewRepository;
import com.homestay.service.AuthService;
import com.homestay.service.ListingMapper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin: listing maintenance and publish/unpublish.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminListingsController {

    private final ListingRepository listingRepository;
    private final ListingReviewRepository listingReviewRepository;
    private final AuthService authService;

    public AdminListingsController(
            ListingRepository listingRepository,
            ListingReviewRepository listingReviewRepository,
            AuthService authService
    ) {
        this.listingRepository = listingRepository;
        this.listingReviewRepository = listingReviewRepository;
        this.authService = authService;
    }

    private static Specification<Listing> adminFilter(String city, String q, Boolean active) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (city != null && !city.isBlank()) {
                ps.add(cb.equal(root.get("city"), city));
            }
            if (q != null && !q.isBlank()) {
                ps.add(cb.like(root.get("name"), "%" + q + "%"));
            }
            if (active != null) {
                ps.add(active ? cb.isTrue(root.get("active")) : cb.isFalse(root.get("active")));
            }
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(Predicate[]::new));
        };
    }

    @GetMapping("/listings")
    public Map<String, Object> list(
            @RequestHeader("Authorization") String auth,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean active
    ) {
        authService.requireAdmin(auth);
        int p = Math.max(1, page);
        int ps = Math.min(100, Math.max(1, pageSize));
        Specification<Listing> spec = adminFilter(city, q, active);
        long total = listingRepository.count(spec);
        Sort sort = Sort.by(Sort.Order.desc("reviewsCount"), Sort.Order.asc("id"));
        List<Listing> rows = listingRepository.findAll(spec, PageRequest.of(p - 1, ps, sort)).getContent();
        List<Map<String, Object>> items = rows.stream().map(ListingMapper::listingAdminSummary).toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("items", items);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", data);
        return res;
    }

    @GetMapping("/listings/{id}")
    public Map<String, Object> detail(
            @RequestHeader("Authorization") String auth,
            @PathVariable long id
    ) {
        authService.requireAdmin(auth);
        Listing r = listingRepository.findById(id).orElse(null);
        if (r == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        var reviews = listingReviewRepository.findForListingDetail(id, PageRequest.of(0, 50));
        Map<String, Object> d = ListingMapper.listingDetailPayload(r, reviews);
        d.put("active", r.isActive());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", d);
        return res;
    }

    @PutMapping("/listings/{id}")
    @Transactional
    public Map<String, Object> update(
            @RequestHeader("Authorization") String auth,
            @PathVariable long id,
            @RequestBody Map<String, Object> body
    ) {
        authService.requireAdmin(auth);
        Listing r = listingRepository.findById(id).orElse(null);
        if (r == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        applyPatch(r, body);
        listingRepository.save(r);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", ListingMapper.listingAdminSummary(r));
        return res;
    }

    private static void applyPatch(Listing r, Map<String, Object> body) {
        if (body == null) {
            return;
        }
        if (body.containsKey("name")) {
            String v = String.valueOf(body.get("name")).trim();
            if (!v.isEmpty()) {
                r.setName(v);
            }
        }
        if (body.containsKey("price")) {
            BigDecimal p = parseDecimal(body.get("price"));
            if (p != null && p.compareTo(BigDecimal.ZERO) >= 0) {
                r.setPrice(p.setScale(2, RoundingMode.HALF_UP));
            }
        }
        if (body.containsKey("city")) {
            r.setCity(nullIfBlank(String.valueOf(body.get("city"))));
        }
        if (body.containsKey("neighbourhood")) {
            r.setNeighbourhood(nullIfBlank(String.valueOf(body.get("neighbourhood"))));
        }
        if (body.containsKey("district")) {
            r.setDistrict(nullIfBlank(String.valueOf(body.get("district"))));
        }
        if (body.containsKey("room_type")) {
            r.setRoomType(nullIfBlank(String.valueOf(body.get("room_type"))));
        }
        if (body.containsKey("property_type")) {
            r.setPropertyType(nullIfBlank(String.valueOf(body.get("property_type"))));
        }
        if (body.containsKey("accommodates")) {
            Integer n = parseIntObj(body.get("accommodates"));
            if (n != null && n > 0) {
                r.setAccommodates(n);
            }
        }
        if (body.containsKey("bedrooms")) {
            Double x = parseDoubleObj(body.get("bedrooms"));
            if (x != null && x >= 0) {
                r.setBedrooms(x);
            }
        }
        if (body.containsKey("minimum_nights")) {
            Integer n = parseIntObj(body.get("minimum_nights"));
            if (n != null && n >= 1) {
                r.setMinimumNights(n);
            }
        }
        if (body.containsKey("maximum_nights")) {
            Integer n = parseIntObj(body.get("maximum_nights"));
            if (n != null && n >= 1) {
                r.setMaximumNights(n);
            }
        }
        if (body.containsKey("active")) {
            Object v = body.get("active");
            if (v instanceof Boolean b) {
                r.setActive(b);
            } else if ("true".equalsIgnoreCase(String.valueOf(v)) || "1".equals(String.valueOf(v).trim())) {
                r.setActive(true);
            } else if ("false".equalsIgnoreCase(String.valueOf(v)) || "0".equals(String.valueOf(v).trim())) {
                r.setActive(false);
            }
        }
    }

    private static String nullIfBlank(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static BigDecimal parseDecimal(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        try {
            return new BigDecimal(String.valueOf(v).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer parseIntObj(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static Double parseDoubleObj(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(v).trim());
        } catch (Exception e) {
            return null;
        }
    }

    @PostMapping("/listings/{id}/offline")
    @Transactional
    public Map<String, Object> offline(
            @RequestHeader("Authorization") String auth,
            @PathVariable long id
    ) {
        authService.requireAdmin(auth);
        Listing r = listingRepository.findById(id).orElse(null);
        if (r == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        r.setActive(false);
        listingRepository.save(r);
        return okSummary(r, "Unpublished: hidden from guests and not bookable");
    }

    @PostMapping("/listings/{id}/online")
    @Transactional
    public Map<String, Object> online(
            @RequestHeader("Authorization") String auth,
            @PathVariable long id
    ) {
        authService.requireAdmin(auth);
        Listing r = listingRepository.findById(id).orElse(null);
        if (r == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        r.setActive(true);
        listingRepository.save(r);
        return okSummary(r, "Published");
    }

    private static Map<String, Object> okSummary(Listing r, String message) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", message);
        res.put("data", ListingMapper.listingAdminSummary(r));
        return res;
    }
}
