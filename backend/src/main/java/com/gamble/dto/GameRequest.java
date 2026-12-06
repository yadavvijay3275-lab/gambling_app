package com.gamble.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class GameRequest {

    @NotNull(message = "Bet amount is required")
    @Min(value = 1, message = "Bet amount must be greater than zero")
    private Long betAmount;

    public GameRequest() {
    }

    public GameRequest(Long betAmount) {
        this.betAmount = betAmount;
    }

    public Long getBetAmount() {
        return betAmount;
    }

    public void setBetAmount(Long betAmount) {
        this.betAmount = betAmount;
    }
}

