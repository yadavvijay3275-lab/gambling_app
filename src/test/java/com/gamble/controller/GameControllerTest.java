package com.gamble.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gamble.dto.GameRequest;
import com.gamble.service.AuthService;
import com.gamble.service.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
class GameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GameService gameService;

    @Test
    void testPlaySlot_Success() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("game", "Slot Machine");
        result.put("symbols", List.of("Cherry", "Star", "Cherry"));
        result.put("result", "WIN");
        result.put("reward", 2000L);
        result.put("balance", 51000L);

        when(gameService.playSlot(any(), eq(1000L))).thenReturn(result);

        GameRequest request = new GameRequest(1000L);

        mockMvc.perform(post("/api/games/slot")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.game").value("Slot Machine"))
                .andExpect(jsonPath("$.symbols[0]").value("Cherry"))
                .andExpect(jsonPath("$.result").value("WIN"))
                .andExpect(jsonPath("$.reward").value(2000))
                .andExpect(jsonPath("$.balance").value(51000));
    }

    @Test
    void testPlaySlot_Unauthenticated() throws Exception {
        when(gameService.playSlot(any(), any()))
                .thenThrow(new IllegalArgumentException("User is not authenticated. Please log in first."));

        GameRequest request = new GameRequest(1000L);

        mockMvc.perform(post("/api/games/slot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("User is not authenticated. Please log in first."));
    }

    @Test
    void testPlaySlot_InvalidBetZero() throws Exception {
        GameRequest request = new GameRequest(0L);

        mockMvc.perform(post("/api/games/slot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bet amount must be greater than zero"));
    }

    @Test
    void testPlayGuessNumber_Success() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("game", "Guess the Number");
        result.put("guess", 7);
        result.put("winningNumber", 7);
        result.put("result", "WIN");
        result.put("reward", 5000L);
        result.put("balance", 54000L);

        when(gameService.playGuessNumber(any(), eq(1000L), eq(7))).thenReturn(result);

        com.gamble.dto.GuessNumberRequest request = new com.gamble.dto.GuessNumberRequest(1000L, 7);

        mockMvc.perform(post("/api/games/guess-number")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.game").value("Guess the Number"))
                .andExpect(jsonPath("$.guess").value(7))
                .andExpect(jsonPath("$.winningNumber").value(7))
                .andExpect(jsonPath("$.result").value("WIN"))
                .andExpect(jsonPath("$.reward").value(5000))
                .andExpect(jsonPath("$.balance").value(54000));
    }

    @Test
    void testPlayGuessNumber_InvalidGuessOutOfRange() throws Exception {
        com.gamble.dto.GuessNumberRequest request = new com.gamble.dto.GuessNumberRequest(1000L, 15);

        mockMvc.perform(post("/api/games/guess-number")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Guess must be between 1 and 10"));
    }

    @Test
    void testPlayGuessNumber_Unauthenticated() throws Exception {
        when(gameService.playGuessNumber(any(), any(), any()))
                .thenThrow(new IllegalArgumentException("User is not authenticated. Please log in first."));

        com.gamble.dto.GuessNumberRequest request = new com.gamble.dto.GuessNumberRequest(1000L, 5);

        mockMvc.perform(post("/api/games/guess-number")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("User is not authenticated. Please log in first."));
    }

    @Test
    void testPlayThreeCups_Success() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("game", "Three Cups");
        result.put("selectedCup", 2);
        result.put("winningCup", 2);
        result.put("result", "WIN");
        result.put("reward", 3000L);
        result.put("balance", 52000L);

        when(gameService.playThreeCups(any(), eq(1000L), eq(2))).thenReturn(result);

        com.gamble.dto.ThreeCupsRequest request = new com.gamble.dto.ThreeCupsRequest(1000L, 2);

        mockMvc.perform(post("/api/games/three-cups")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.game").value("Three Cups"))
                .andExpect(jsonPath("$.selectedCup").value(2))
                .andExpect(jsonPath("$.winningCup").value(2))
                .andExpect(jsonPath("$.result").value("WIN"))
                .andExpect(jsonPath("$.reward").value(3000))
                .andExpect(jsonPath("$.balance").value(52000));
    }

    @Test
    void testPlayThreeCups_InvalidCupZeroOrFour() throws Exception {
        com.gamble.dto.ThreeCupsRequest request = new com.gamble.dto.ThreeCupsRequest(1000L, 4);

        mockMvc.perform(post("/api/games/three-cups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("selectedCup must be 1, 2, or 3"));
    }

    @Test
    void testPlayThreeCups_Unauthenticated() throws Exception {
        when(gameService.playThreeCups(any(), any(), any()))
                .thenThrow(new IllegalArgumentException("User is not authenticated. Please log in first."));

        com.gamble.dto.ThreeCupsRequest request = new com.gamble.dto.ThreeCupsRequest(1000L, 1);

        mockMvc.perform(post("/api/games/three-cups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("User is not authenticated. Please log in first."));
    }
}

