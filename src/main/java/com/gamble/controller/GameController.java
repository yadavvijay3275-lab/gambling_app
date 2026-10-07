package com.gamble.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gamble.dto.GameRequest;
import com.gamble.service.GameService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @PostMapping("/slot")
    public ResponseEntity<Map<String, Object>> playSlot(
            @Valid @RequestBody GameRequest request,
            BindingResult bindingResult,
            HttpSession session) {

        if (bindingResult.hasErrors()) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return ResponseEntity.badRequest().body(error);
        }

        try {
            Map<String, Object> result = gameService.playSlot(session, request.getBetAmount());
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", ex.getMessage());
            if (ex.getMessage().contains("log in")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }
            return ResponseEntity.badRequest().body(error);
        }
    }

    @PostMapping("/guess-number")
    public ResponseEntity<Map<String, Object>> playGuessNumber(
            @Valid @RequestBody com.gamble.dto.GuessNumberRequest request,
            BindingResult bindingResult,
            HttpSession session) {

        if (bindingResult.hasErrors()) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return ResponseEntity.badRequest().body(error);
        }

        try {
            Map<String, Object> result = gameService.playGuessNumber(session, request.getBetAmount(), request.getGuess());
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", ex.getMessage());
            if (ex.getMessage().contains("log in")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }
            return ResponseEntity.badRequest().body(error);
        }
    }

    @PostMapping("/three-cups")
    public ResponseEntity<Map<String, Object>> playThreeCups(
            @Valid @RequestBody com.gamble.dto.ThreeCupsRequest request,
            BindingResult bindingResult,
            HttpSession session) {

        if (bindingResult.hasErrors()) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return ResponseEntity.badRequest().body(error);
        }

        try {
            Map<String, Object> result = gameService.playThreeCups(session, request.getBetAmount(), request.getSelectedCup());
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("error", ex.getMessage());
            if (ex.getMessage().contains("log in")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }
            return ResponseEntity.badRequest().body(error);
        }
    }
}

