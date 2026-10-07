package com.gamble.controller;

import com.gamble.dto.LoginRequest;
import com.gamble.dto.RegisterRequest;
import com.gamble.model.User;
import com.gamble.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request,
            BindingResult bindingResult,
            HttpSession session) {

        if (bindingResult.hasErrors()) {
            return badRequest(firstValidationError(bindingResult));
        }

        try {
            User user = authService.register(request);
            session.setAttribute(AuthService.SESSION_USER_ID, user.getId());
            return ResponseEntity.status(HttpStatus.CREATED).body(success("Registration successful", user));
        } catch (IllegalArgumentException exception) {
            return badRequest(exception.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @Valid @RequestBody LoginRequest request,
            BindingResult bindingResult,
            HttpSession session) {

        if (bindingResult.hasErrors()) {
            return badRequest(firstValidationError(bindingResult));
        }

        try {
            User user = authService.login(request);
            session.setAttribute(AuthService.SESSION_USER_ID, user.getId());
            return ResponseEntity.ok(success("Login successful", user));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error(exception.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Logout successful");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error("Please login first"));
        }

        Long userId = (Long) session.getAttribute(AuthService.SESSION_USER_ID);

        return authService.findLoggedInUser(userId)
                .map(user -> ResponseEntity.ok(success("Logged-in user found", user)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error("Please login first")));
    }

    private ResponseEntity<Map<String, Object>> badRequest(String message) {
        return ResponseEntity.badRequest().body(error(message));
    }

    private Map<String, Object> success(String message, User user) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", message);
        response.put("user", userInfo(user));
        return response;
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", message);
        return response;
    }

    private Map<String, Object> userInfo(User user) {
        Map<String, Object> userInfo = new LinkedHashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("fullName", user.getFullName());
        userInfo.put("email", user.getEmail());
        userInfo.put("username", user.getUsername());
        userInfo.put("balance", user.getBalance());
        userInfo.put("createdAt", user.getCreatedAt());
        return userInfo;
    }

    private String firstValidationError(BindingResult bindingResult) {
        return bindingResult.getFieldErrors().get(0).getDefaultMessage();
    }
}
