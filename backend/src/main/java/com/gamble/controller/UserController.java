package com.gamble.controller;

import com.gamble.service.GameService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final GameService gameService;

    public UserController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/balance")
    public ResponseEntity<Map<String, Object>> getBalance(HttpSession session) {
        try {
            Long balance = gameService.getBalance(session);
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("balance", balance);
            response.put("nextRefillAt", gameService.getNextRefillAt(session));
            response.put("serverTime", gameService.serverTime());
            return ResponseEntity.ok()
                    .header("Cache-Control", "no-store, no-cache, must-revalidate")
                    .body(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new LinkedHashMap<>();
            errorResponse.put("error", ex.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        }
    }
}

