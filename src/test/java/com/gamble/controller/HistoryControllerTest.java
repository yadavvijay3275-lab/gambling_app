package com.gamble.controller;

import com.gamble.service.AuthService;
import com.gamble.service.HistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HistoryController.class)
class HistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HistoryService historyService;

    @Test
    void testGetHistory_Success() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);

        Map<String, Object> h1 = new LinkedHashMap<>();
        h1.put("id", 1L);
        h1.put("gameName", "Slot Machine");
        h1.put("betAmount", 1000L);
        h1.put("result", "WIN");
        h1.put("reward", 2000L);
        h1.put("createdAt", LocalDateTime.now().toString());

        when(historyService.getUserHistory(any())).thenReturn(List.of(h1));

        mockMvc.perform(get("/api/history").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gameName").value("Slot Machine"))
                .andExpect(jsonPath("$[0].reward").value(2000));
    }

    @Test
    void testGetHistory_Unauthenticated() throws Exception {
        when(historyService.getUserHistory(any()))
                .thenThrow(new SecurityException("User is not authenticated. Please log in first."));

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("User is not authenticated. Please log in first."));
    }

    @Test
    void testGetHistoryById_Success() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);

        Map<String, Object> h = new LinkedHashMap<>();
        h.put("id", 5L);
        h.put("gameName", "Three Cups");
        h.put("betAmount", 500L);
        h.put("result", "LOSS");
        h.put("reward", 0L);

        when(historyService.getHistoryById(any(), eq(5L))).thenReturn(h);

        mockMvc.perform(get("/api/history/5").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameName").value("Three Cups"))
                .andExpect(jsonPath("$.reward").value(0));
    }

    @Test
    void testGetHistoryById_NotFound() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);

        when(historyService.getHistoryById(any(), eq(999L)))
                .thenThrow(new IllegalArgumentException("History record not found."));

        mockMvc.perform(get("/api/history/999").session(session))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("History record not found."));
    }

    @Test
    void testGetHistoryById_UnauthorizedCrossUser() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 2L);

        when(historyService.getHistoryById(any(), eq(5L)))
                .thenThrow(new SecurityException("Access denied: You are not authorized to view this record."));

        mockMvc.perform(get("/api/history/5").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Access denied: You are not authorized to view this record."));
    }
}

