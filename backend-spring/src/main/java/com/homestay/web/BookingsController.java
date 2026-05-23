package com.homestay.web;

import com.homestay.entity.Booking;
import com.homestay.entity.Listing;
import com.homestay.entity.User;
import com.homestay.repo.BookingRepository;
import com.homestay.repo.ListingRepository;
import com.homestay.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class BookingsController {

    private static final String STATUS_PENDING = "pending_payment";
    private static final String STATUS_PAID = "paid";
    private static final String STATUS_CANCELLED = "cancelled";

    private final BookingRepository bookingRepository;
    private final ListingRepository listingRepository;
    private final AuthService authService;

    public BookingsController(
            BookingRepository bookingRepository,
            ListingRepository listingRepository,
            AuthService authService
    ) {
        this.bookingRepository = bookingRepository;
        this.listingRepository = listingRepository;
        this.authService = authService;
    }

    private static LocalDate parseDate(Object v) {
        if (v == null) {
            return null;
        }
        String s = String.valueOf(v).trim();
        if (s.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(s.substring(0, 10));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private Booking createValidatedBooking(User user, long lid, LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide check_in and check_out (YYYY-MM-DD)");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "check_out must be after check_in");
        }
        Listing listing = listingRepository.findById(lid).orElse(null);
        if (listing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        if (!listing.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This listing is unpublished and cannot be booked");
        }
        int nights = (int) java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
        int mn = listing.getMinimumNights() != null ? listing.getMinimumNights() : 1;
        if (nights < mn) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum stay is " + mn + " night(s)");
        }
        if (listing.getMaximumNights() != null && nights > listing.getMaximumNights()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum stay is " + listing.getMaximumNights() + " night(s)");
        }
        LocalDate today = LocalDate.now();
        if (checkIn.isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "check_in cannot be before today");
        }
        if (bookingRepository
                .findFirstByListingIdAndStatusNotAndCheckInBeforeAndCheckOutAfter(
                        lid,
                        STATUS_CANCELLED,
                        checkOut,
                        checkIn
                )
                .isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Those dates are already booked");
        }
        BigDecimal unit = listing.getPrice() != null ? listing.getPrice() : BigDecimal.ZERO;
        BigDecimal total = unit.multiply(BigDecimal.valueOf(nights)).setScale(2, RoundingMode.HALF_UP);

        Booking b = new Booking();
        b.setUserId(user.getId());
        b.setListingId(lid);
        b.setCheckIn(checkIn);
        b.setCheckOut(checkOut);
        b.setNights(nights);
        b.setTotalPrice(total);
        b.setStatus(STATUS_PENDING);
        b.setCreatedAt(Instant.now());
        return b;
    }

    private static Map<String, Object> bookingToMap(Booking b, Map<Long, String> names) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("listing_id", b.getListingId());
        m.put("listing_name", names.get(b.getListingId()));
        m.put("check_in", b.getCheckIn().toString());
        m.put("check_out", b.getCheckOut().toString());
        m.put("nights", b.getNights());
        m.put("total_price", b.getTotalPrice().doubleValue());
        m.put("status", b.getStatus());
        m.put("created_at", b.getCreatedAt() != null ? b.getCreatedAt().toString() : null);
        return m;
    }

    @PostMapping("/bookings")
    @Transactional
    public Map<String, Object> create(
            @RequestHeader("Authorization") String auth,
            @RequestBody Map<String, Object> body
    ) {
        User user = authService.requireUser(auth);
        long lid;
        try {
            lid = Long.parseLong(String.valueOf(body.get("listing_id")));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid listing_id");
        }
        LocalDate checkIn = parseDate(body.get("check_in"));
        LocalDate checkOut = parseDate(body.get("check_out"));
        Booking b = createValidatedBooking(user, lid, checkIn, checkOut);
        bookingRepository.save(b);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", b.getId());
        data.put("listing_id", b.getListingId());
        data.put("check_in", b.getCheckIn().toString());
        data.put("check_out", b.getCheckOut().toString());
        data.put("nights", b.getNights());
        data.put("total_price", b.getTotalPrice().doubleValue());
        data.put("status", b.getStatus());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", data);
        return res;
    }

    @PostMapping("/bookings/batch")
    @Transactional
    public Map<String, Object> createBatch(
            @RequestHeader("Authorization") String auth,
            @RequestBody Map<String, Object> body
    ) {
        User user = authService.requireUser(auth);
        Object raw = body.get("items");
        if (!(raw instanceof List<?> items) || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a non-empty items array");
        }
        List<Booking> saved = new ArrayList<>();
        for (Object row : items) {
            if (!(row instanceof Map<?, ?> map)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "each items entry must be an object");
            }
            long lid;
            try {
                lid = Long.parseLong(String.valueOf(map.get("listing_id")));
            } catch (Exception e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid listing_id");
            }
            LocalDate checkIn = parseDate(map.get("check_in"));
            LocalDate checkOut = parseDate(map.get("check_out"));
            Booking b = createValidatedBooking(user, lid, checkIn, checkOut);
            bookingRepository.save(b);
            saved.add(b);
        }

        var lids = saved.stream().map(Booking::getListingId).collect(Collectors.toSet());
        Map<Long, String> names = new LinkedHashMap<>();
        if (!lids.isEmpty()) {
            listingRepository.findAllById(lids).forEach(l -> names.put(l.getId(), l.getName()));
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Booking b : saved) {
            out.add(bookingToMap(b, names));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", out);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", data);
        return res;
    }

    @PostMapping("/bookings/pay")
    @Transactional
    public Map<String, Object> pay(
            @RequestHeader("Authorization") String auth,
            @RequestBody Map<String, Object> body
    ) {
        User user = authService.requireUser(auth);
        Object raw = body.get("ids");
        if (!(raw instanceof List<?> ids) || ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide an ids array");
        }
        List<Integer> idInts = new ArrayList<>();
        for (Object x : ids) {
            try {
                idInts.add(Integer.parseInt(String.valueOf(x)));
            } catch (Exception e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid id");
            }
        }
        List<Booking> rows = bookingRepository.findAllById(idInts);
        if (rows.size() != idInts.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Some bookings were not found");
        }
        for (Booking b : rows) {
            if (!b.getUserId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to pay this booking");
            }
            if (!STATUS_PENDING.equals(b.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking cannot be paid in status: " + b.getStatus());
            }
            b.setStatus(STATUS_PAID);
        }
        bookingRepository.saveAll(rows);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("paid_count", rows.size());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", data);
        return res;
    }

    @PostMapping("/bookings/{id}/cancel")
    @Transactional
    public Map<String, Object> cancel(
            @RequestHeader("Authorization") String auth,
            @PathVariable("id") int id
    ) {
        User user = authService.requireUser(auth);
        Booking b = bookingRepository
                .findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (!STATUS_PENDING.equals(b.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only pending_payment bookings can be cancelled");
        }
        b.setStatus(STATUS_CANCELLED);
        bookingRepository.save(b);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", Map.of("id", b.getId(), "status", b.getStatus()));
        return res;
    }

    @GetMapping("/bookings/me")
    public Map<String, Object> my(@RequestHeader("Authorization") String auth) {
        User user = authService.requireUser(auth);
        List<Booking> rows = bookingRepository.findByUserIdOrderByCheckInDescIdDesc(user.getId());
        var lids = rows.stream().map(Booking::getListingId).collect(Collectors.toSet());
        Map<Long, String> names = new LinkedHashMap<>();
        if (!lids.isEmpty()) {
            listingRepository.findAllById(lids).forEach(l -> names.put(l.getId(), l.getName()));
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (Booking b : rows) {
            items.add(bookingToMap(b, names));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", data);
        return res;
    }
}
