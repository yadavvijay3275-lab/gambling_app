package com.gamble.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class GuessNumberRequest {

    @NotNull(message = "Bet amount is required")
    @Min(value = 1, message = "Bet amount must be greater than zero")
    private Long betAmount;

    @NotNull(message = "Guess is required")
    @Min(value = 1, message = "Guess must be between 1 and 10")
    @Max(value = 10, message = "Guess must be between 1 and 10")
    private Integer guess;

    public GuessNumberRequest() {
    }

    public GuessNumberRequest(Long betAmount, Integer guess) {
        this.betAmount = betAmount;
        this.guess = guess;
    }

    public Long getBetAmount() {
        return betAmount;
    }

    public void setBetAmount(Long betAmount) {
        this.betAmount = betAmount;
    }

    public Integer getGuess() {
        return guess;
    }

    public void setGuess(Integer guess) {
        this.guess = guess;
    }
}

