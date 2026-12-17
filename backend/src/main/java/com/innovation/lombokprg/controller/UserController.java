package com.innovation.lombokprg.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.innovation.lombokprg.config.JwtUtil;
import com.innovation.lombokprg.dto.LoginDto;
import com.innovation.lombokprg.dto.UserDto;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.service.UserService;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api")
public class UserController {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserService userService;

    @Autowired
    private AuthenticationManager authenticationManager;

    // ================= REGISTER =================

    @PostMapping("/users")
    public User insert(@RequestBody UserDto dto) {
        return userService.insert(dto);
    }

    // ================= GET ALL USERS =================

    @GetMapping("/users")
    public List<User> getAll() {
        return userService.getAll();
    }

    // ================= GET USER BY ID =================

    @GetMapping("/users/{uid}")
    public User search(@PathVariable("uid") Long uid) {
        return userService.search(uid);
    }

    // ================= DELETE USER =================

    @DeleteMapping("/users/{uid}")
    public ResponseEntity<Void> delete(@PathVariable("uid") Long uid) {
        userService.delete(uid);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    // ================= UPDATE PASSWORD =================

    @PutMapping("/users/{uid}")
    public User update(@PathVariable("uid") Long uid, @RequestBody User u) {
        u.setId(uid);
        return userService.update(u);
    }

    // ================= PROFILE =================

    @GetMapping("/profile/{id}")
    public ResponseEntity<User> getProfile(@PathVariable Long id) {
        User actor = userService.searchByUsername(
                org.springframework.security.core.context.SecurityContextHolder.getContext()
                        .getAuthentication().getName());
        if (actor == null || (!id.equals(actor.getId()) && !"ADMIN".equalsIgnoreCase(actor.getRole()))) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        User user = userService.search(id);
        if (user == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(user, HttpStatus.OK);
    }

    @PutMapping("/profile/{id}")
    public ResponseEntity<User> updateProfile(
            @PathVariable Long id,
            @RequestBody User user) {
        User actor = userService.searchByUsername(
                org.springframework.security.core.context.SecurityContextHolder.getContext()
                        .getAuthentication().getName());
        if (actor == null || (!id.equals(actor.getId()) && !"ADMIN".equalsIgnoreCase(actor.getRole()))) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        User updatedUser = userService.updateProfile(id, user);
        if (updatedUser == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(updatedUser, HttpStatus.OK);
    }

    // ================= LOGIN =================

    @PostMapping("/login")
    public ResponseEntity<?> login(@Validated @RequestBody LoginDto u) {

        try {
            Authentication au = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            u.getUsername(),
                            u.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(au);

            User user = userService.searchByUsername(au.getName());

            if (user == null) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("message", "User details not found post-authentication.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
            }

            String token = jwtUtil.generateToken(
                    user.getUsername(),
                    user.getRole());

            Map<String, Object> response = new HashMap<>();

            response.put("id", user.getId());
            response.put("token", token);
            response.put("username", user.getUsername());
            response.put("role", user.getRole());

            // Profile Details
            response.put("fullName", user.getFullName());
            response.put("email", user.getEmail());
            response.put("phone", user.getPhone());
            response.put("gender", user.getGender());
            response.put("bloodGroup", user.getBloodGroup());
            response.put("age", user.getAge());
            response.put("address", user.getAddress());

            return ResponseEntity.ok(response);

        } catch (BadCredentialsException ex) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", "Invalid Username or Password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        } catch (Exception ex) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", "Authentication error: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        }
    }

    // ================= LOGOUT =================

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            HttpServletRequest request,
            HttpServletResponse response) {

        request.getSession().invalidate();

        Cookie cookie = new Cookie("JSESSIONID", null);
        cookie.setMaxAge(0);
        cookie.setPath("/");
        response.addCookie(cookie);

        Map<String, String> map = new HashMap<>();
        map.put("message", "Logged Out");

        return new ResponseEntity<>(map, HttpStatus.OK);
    }

}