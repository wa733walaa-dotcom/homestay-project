package com.homestay.service;

import com.homestay.entity.Listing;
import com.homestay.entity.ListingReview;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * JSON shape aligned with legacy Flask listings (cover, detail fields, etc.).
 */
public final class ListingMapper {

    private static final List<String> INTERIOR_COVER_POOL = List.of(
            "https://images.unsplash.com/photo-1560448204-e02f11c3d0e2?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1522708323599-d24dbb6b0267?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1616594039964-ae9021a400a0?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1615529328331-f8917597711f?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1631889993951-f2cb4b6eb9cc?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1586023492125-27b2c045efd7?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1554995207-c18c203602cb?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1600607687939-ce8a6c25118c?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1600566753190-17f0baa2a6c3?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=960&h=640&q=80",
            "https://images.unsplash.com/photo-1600047509807-ba8f99d2cdde?auto=format&fit=crop&w=960&h=640&q=80"
    );

    private static final Pattern SPLIT_LIST = Pattern.compile("[,\\[\\]\"']+");

    private ListingMapper() {
    }

    public static String coverImageUrl(long listingId) {
        int n = INTERIOR_COVER_POOL.size();
        return INTERIOR_COVER_POOL.get((int) (listingId % n + n) % n);
    }

    public static List<Map<String, String>> listingImages(long listingId) {
        int n = INTERIOR_COVER_POOL.size();
        int base = (int) listingId;
        String[] labels = {"Living area", "Bedroom", "Bath & kitchen"};
        List<Map<String, String>> out = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("url", INTERIOR_COVER_POOL.get((base + i) % n));
            m.put("label", labels[i]);
            out.add(m);
        }
        return out;
    }

    public static Boolean truthyFlag(String v) {
        if (v == null || v.isEmpty()) {
            return null;
        }
        String s = v.toLowerCase(Locale.ROOT);
        return s.equals("t") || s.equals("true") || s.equals("1") || s.equals("yes");
    }

    public static List<String> parseAmenities(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String s = raw.trim();
        if (s.startsWith("[") && s.endsWith("]")) {
            String inner = s.substring(1, s.length() - 1).trim();
            if (inner.isEmpty()) {
                return List.of();
            }
            List<String> parts = new ArrayList<>();
            for (String p : SPLIT_LIST.split(inner)) {
                String t = p.trim();
                if (!t.isEmpty()) {
                    parts.add(t);
                }
            }
            return parts;
        }
        return List.of(s);
    }

    /** Admin list: public fields plus shelf status */
    public static Map<String, Object> listingAdminSummary(Listing r) {
        Map<String, Object> m = listingBase(r);
        m.put("active", r.isActive());
        return m;
    }

    public static Map<String, Object> listingBase(Listing r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("name", r.getName());
        m.put("price", r.getPrice() != null ? r.getPrice().doubleValue() : 0.0);
        m.put("neighbourhood", r.getNeighbourhood());
        m.put("district", r.getDistrict());
        m.put("city", r.getCity());
        m.put("room_type", r.getRoomType());
        m.put("property_type", r.getPropertyType());
        m.put("cover_image_url", coverImageUrl(r.getId()));
        m.put("latitude", r.getLatitude());
        m.put("longitude", r.getLongitude());
        m.put("reviews_count", r.getReviewsCount() != null ? r.getReviewsCount() : 0);
        return m;
    }

    public static Map<String, Object> listingToDict(Listing r) {
        return listingBase(r);
    }

    public static Map<String, Object> reviewToDict(ListingReview x) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", x.getId());
        double rating = x.getRating() != null ? x.getRating() : 0.0;
        m.put("rating", Math.round(rating * 100.0) / 100.0);
        m.put("body", x.getBody());
        m.put("created_at", x.getCreatedAt() != null ? x.getCreatedAt().atOffset(ZoneOffset.UTC).toString() : null);
        String uid = String.valueOf(x.getUserId());
        String tail = uid.length() >= 4 ? uid.substring(uid.length() - 4) : String.format("%4s", uid).replace(' ', '0');
        m.put("guest_label", "Guest · ID ends " + tail);
        return m;
    }

    public static Map<String, Object> listingDetailPayload(Listing r, List<ListingReview> reviews) {
        Map<String, Object> d = listingBase(r);
        d.put("property_type", r.getPropertyType());
        d.put("accommodates", r.getAccommodates());
        d.put("bedrooms", r.getBedrooms());
        d.put("minimum_nights", r.getMinimumNights());
        d.put("maximum_nights", r.getMaximumNights());
        d.put("instant_bookable", truthyFlag(r.getInstantBookable()));
        d.put("host_is_superhost", truthyFlag(r.getHostIsSuperhost()));
        d.put("review_scores_rating", r.getReviewScoresRating());
        d.put("review_scores_accuracy", r.getReviewScoresAccuracy());
        d.put("review_scores_cleanliness", r.getReviewScoresCleanliness());
        d.put("review_scores_checkin", r.getReviewScoresCheckin());
        d.put("review_scores_communication", r.getReviewScoresCommunication());
        d.put("review_scores_location", r.getReviewScoresLocation());
        d.put("review_scores_value", r.getReviewScoresValue());
        d.put("amenities_list", parseAmenities(r.getAmenities()));
        d.put("images", listingImages(r.getId()));
        d.put("images_note", "Photos are stock interiors (Unsplash), rotated by listing id—not this record’s real photos; the dataset has no real image URLs.");
        List<Map<String, Object>> revMaps = new ArrayList<>();
        for (ListingReview x : reviews) {
            revMaps.add(reviewToDict(x));
        }
        d.put("reviews", revMaps);
        return d;
    }

    public static double priceDouble(Listing l) {
        BigDecimal p = l.getPrice();
        return p != null ? p.doubleValue() : 0.0;
    }
}
