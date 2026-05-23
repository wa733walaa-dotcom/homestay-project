package com.homestay.web;

import com.homestay.entity.Listing;
import com.homestay.repo.ListingRepository;
import com.homestay.service.AuthService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AnalysisController {

    private final ListingRepository listingRepository;
    private final AuthService authService;

    public AnalysisController(ListingRepository listingRepository, AuthService authService) {
        this.listingRepository = listingRepository;
        this.authService = authService;
    }

    @GetMapping("/analysis/distribution")
    public Map<String, Object> distribution(@RequestHeader("Authorization") String auth) {
        authService.requireAdmin(auth);
        List<Object[]> byCity = listingRepository.distributionByCity(PageRequest.of(0, 40));
        List<Object[]> byRoom = listingRepository.distributionByRoomType();
        List<Object[]> byNbh = listingRepository.distributionByNeighbourhood(PageRequest.of(0, 30));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("by_city", toNameCount(byCity));
        data.put("by_room_type", toNameCount(byRoom));
        data.put("by_neighbourhood", toNameCount(byNbh));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", data);
        return res;
    }

    private static List<Map<String, Object>> toNameCount(List<Object[]> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            Object name = row[0];
            m.put("name", name != null ? String.valueOf(name) : "Unknown");
            m.put("count", ((Number) row[1]).intValue());
            out.add(m);
        }
        return out;
    }

    @GetMapping("/analysis/price")
    public Map<String, Object> price(@RequestHeader("Authorization") String auth) {
        authService.requireAdmin(auth);
        List<Object[]> rows = listingRepository.priceByCity(PageRequest.of(0, 30));
        List<Listing> all = listingRepository.findAll();

        Map<String, Integer> buckets = new LinkedHashMap<>();
        buckets.put("0-50", 0);
        buckets.put("50-100", 0);
        buckets.put("100-200", 0);
        buckets.put("200-500", 0);
        buckets.put("500+", 0);

        for (Listing l : all) {
            if (l.getPrice() == null) {
                continue;
            }
            double v = l.getPrice().doubleValue();
            String k;
            if (v < 50) {
                k = "0-50";
            } else if (v < 100) {
                k = "50-100";
            } else if (v < 200) {
                k = "100-200";
            } else if (v < 500) {
                k = "200-500";
            } else {
                k = "500+";
            }
            buckets.merge(k, 1, Integer::sum);
        }

        List<Map<String, Object>> byCity = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            Object c = row[0];
            m.put("city", c != null ? String.valueOf(c) : "Unknown");
            double avg = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
            m.put("avg_price", Math.round(avg * 100.0) / 100.0);
            m.put("min_price", row[2] != null ? ((Number) row[2]).doubleValue() : 0.0);
            m.put("max_price", row[3] != null ? ((Number) row[3]).doubleValue() : 0.0);
            byCity.add(m);
        }

        List<String> order = List.of("0-50", "50-100", "100-200", "200-500", "500+");
        List<Map<String, Object>> priceBuckets = new ArrayList<>();
        for (String k : order) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("range", k);
            m.put("count", buckets.getOrDefault(k, 0));
            priceBuckets.add(m);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("by_city", byCity);
        data.put("price_buckets", priceBuckets);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", data);
        return res;
    }

    @GetMapping("/analysis/review")
    public Map<String, Object> review(@RequestHeader("Authorization") String auth) {
        authService.requireAdmin(auth);
        List<Object[]> scatterRows = listingRepository.reviewScatter(PageRequest.of(0, 800));
        List<Object[]> citySum = listingRepository.reviewSumByCity(PageRequest.of(0, 20));

        List<Map<String, Object>> scatter = new ArrayList<>();
        for (Object[] row : scatterRows) {
            Map<String, Object> m = new LinkedHashMap<>();
            Number rc = (Number) row[0];
            Number pr = (Number) row[1];
            Number lid = (Number) row[2];
            Object ct = row[3];
            m.put("listing_id", lid.longValue());
            m.put("reviews_count", rc.intValue());
            m.put("price", pr.doubleValue());
            m.put("city", ct);
            scatter.add(m);
        }

        List<Map<String, Object>> cityReviewSum = new ArrayList<>();
        for (Object[] row : citySum) {
            Map<String, Object> m = new LinkedHashMap<>();
            Object c = row[0];
            Number s = (Number) row[1];
            m.put("city", c != null ? String.valueOf(c) : "Unknown");
            m.put("total_reviews", s.intValue());
            cityReviewSum.add(m);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("scatter", scatter);
        data.put("city_review_sum", cityReviewSum);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", data);
        return res;
    }
}
