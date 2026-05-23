package com.homestay.web;

import com.homestay.entity.User;
import com.homestay.repo.InteractionRepository;
import com.homestay.repo.UserRepository;
import com.homestay.security.JwtService;
import com.homestay.security.WerkzeugPasswordVerifier;
import com.homestay.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
public class AuthController {

    private final UserRepository userRepository;
    private final InteractionRepository interactionRepository;
    private final JwtService jwtService;
    private final AuthService authService;

    public AuthController(
            UserRepository userRepository,
            InteractionRepository interactionRepository,
            JwtService jwtService,
            AuthService authService
    ) {
        this.userRepository = userRepository;
        this.interactionRepository = interactionRepository;
        this.jwtService = jwtService;
        this.authService = authService;
    }

    @PostMapping("/register")
    @Transactional
    public Map<String, Object> register(@RequestBody Map<String, Object> body) {
        String username = String.valueOf(body.getOrDefault("username", "")).trim();
        String password = String.valueOf(body.getOrDefault("password", ""));
        if (username.length() < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must be at least 2 characters");
        }
        if (password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
        }
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(WerkzeugPasswordVerifier.hashPasswordScryptDefault(password));
        u.setAdmin(false);
        u.setCreatedAt(Instant.now());
        userRepository.save(u);
        String token = jwtService.createToken(u.getId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user_id", u.getId());
        data.put("username", u.getUsername());
        data.put("is_admin", u.isAdmin());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", data);
        return res;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> body) {
        String username = String.valueOf(body.getOrDefault("username", "")).trim();
        String password = String.valueOf(body.getOrDefault("password", ""));
        User u = userRepository.findByUsername(username).orElse(null);
        if (u == null || !WerkzeugPasswordVerifier.matches(password, u.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        String token = jwtService.createToken(u.getId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user_id", u.getId());
        data.put("username", u.getUsername());
        data.put("kaggle_reviewer_id", u.getKaggleReviewerId());
        data.put("is_admin", u.isAdmin());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", data);
        return res;
    }

    @PostMapping("/logout")
    public Map<String, Object> logout() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "ok");
        res.put("data", null);
        return res;
    }

    @GetMapping("/user/me")
    public Map<String, Object> me(@RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authService.requireUser(auth);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("user_id", u.getId());
        data.put("username", u.getUsername());
        data.put("kaggle_reviewer_id", u.getKaggleReviewerId());
        data.put("is_admin", u.isAdmin());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("data", data);
        return res;
    }

    @PutMapping("/user/cf-bind")
    @Transactional
    public Map<String, Object> cfBind(
            @RequestHeader("Authorization") String auth,
            @RequestBody Map<String, Object> body
    ) {
        User u = authService.requireUser(auth);
        Object rid = body.get("kaggle_reviewer_id");
        if (rid == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing kaggle_reviewer_id");
        }
        long ridInt;
        try {
            ridInt = Long.parseLong(String.valueOf(rid));
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "kaggle_reviewer_id must be an integer");
        }
        long nInter = interactionRepository.countByUserId(ridInt);
        if (nInter == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reviewer_id not found in interaction data");
        }
        u.setKaggleReviewerId(ridInt);
        userRepository.save(u);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("kaggle_reviewer_id", ridInt);
        data.put("interaction_count", nInter);
        data.put("hint", "Binding saved.");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", 0);
        res.put("message", "Binding saved");
        res.put("data", data);
        return res;
    }
}
