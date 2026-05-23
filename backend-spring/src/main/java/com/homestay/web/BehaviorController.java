package com.homestay.web;

import com.homestay.entity.Listing;
import com.homestay.entity.User;
import com.homestay.entity.UserListingBehavior;
import com.homestay.repo.ListingRepository;
import com.homestay.repo.UserListingBehaviorRepository;
import com.homestay.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BehaviorController {

    private final UserListingBehaviorRepository behaviorRepository;
    private final ListingRepository listingRepository;
    private final AuthService authService;

    public BehaviorController(
            UserListingBehaviorRepository behaviorRepository,
            ListingRepository listingRepository,
            AuthService authService
    ) {
        this.behaviorRepository = behaviorRepository;
        this.listingRepository = listingRepository;
        this.authService = authService;
    }

    @PostMapping("/behavior")
    @Transactional
    public Map<String, Object> track(
            @RequestHeader("Authorization") String auth,
            @RequestBody Map<String, Object> body
    ) {
        User user = authService.requireUser(auth);
        String action = String.valueOf(body.getOrDefault("action", "")).trim().toLowerCase();
        if (!action.equals("view") && !action.equals("click")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "action must be view or click");
        }
        long lid;
        try {
            lid = Long.parseLong(String.valueOf(body.get("listing_id")));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid listing_id");
        }
        Listing listing = listingRepository.findById(lid).orElse(null);
        if (listing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        if (!listing.isActive()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        UserListingBehavior row = new UserListingBehavior();
        row.setAppUserId(user.getId());
        row.setListingId(lid);
        row.setAction(action);
        row.setCreatedAt(Instant.now());
        behaviorRepository.save(row);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", null);
        return res;
    }
}
