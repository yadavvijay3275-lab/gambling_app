package com.gamble.controller;

import com.gamble.service.AuthService;
import com.gamble.service.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GameService gameService;

    @Test
    void testGetBalance_Authenticated() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);

        when(gameService.getBalance(any())).thenReturn(50000L);
        lenient().when(gameService.getNextRefillAt(any())).thenReturn(null);

        mockMvc.perform(get("/api/user/balance").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(50000));
    }

    @Test
    void testGetBalance_Unauthenticated() throws Exception {
        when(gameService.getBalance(any())).thenThrow(new IllegalArgumentException("User is not authenticated. Please log in first."));

        mockMvc.perform(get("/api/user/balance"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("User is not authenticated. Please log in first."));
    }
}

