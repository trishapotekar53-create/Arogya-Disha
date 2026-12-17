
package com.innovation.lombokprg.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.UserRepository;

@RestController
@RequestMapping("/api/admin/asha-workers")
@PreAuthorize("hasRole('ADMIN')")
public class AshaAdminController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AshaAdminController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAshaWorkers() {
        return userRepository.findByRole("ASHA")
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Map<String, Object>> createAshaWorker(
            @RequestBody Map<String, Object> body) {

        String fullName = text(body, "fullName");
        String username = text(body, "username");
        String password = text(body, "password");

        if (fullName == null || username == null || password == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name, username and password are required.");
        }

        if (username.length() < 3 || username.length() > 60) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Username must contain 3 to 60 characters.");
        }

        if (password.length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters.");
        }

        if (userRepository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "That username already exists.");
        }

        User worker = new User();
        worker.setFullName(fullName);
        worker.setUsername(username);
        worker.setPassword(passwordEncoder.encode(password));

        // Never accept role from the request body.
        worker.setRole("ASHA");

        worker.setEmail(text(body, "email"));
        worker.setPhone(text(body, "phone"));
        worker.setVillage(text(body, "village"));
        worker.setTaluka(text(body, "taluka"));
        worker.setDistrict(text(body, "district"));

        User saved = userRepository.save(worker);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(toResponse(saved));
    }

    private String text(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);

        if (value == null) {
            return null;
        }

        String result = value.toString().trim();
        return result.isEmpty() ? null : result;
    }

    private Map<String, Object> toResponse(User user) {
        Map<String, Object> result = new LinkedHashMap<>();

        result.put("id", user.getId());
        result.put("fullName", user.getFullName());
        result.put("username", user.getUsername());
        result.put("role", user.getRole());
        result.put("email", user.getEmail());
        result.put("phone", user.getPhone());
        result.put("village", user.getVillage());
        result.put("taluka", user.getTaluka());
        result.put("district", user.getDistrict());

        // Never include the password in a response.
        return result;
    }
}
