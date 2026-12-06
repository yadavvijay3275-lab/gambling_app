package com.gamble.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ThreeCupsRequest {

    @NotNull(message = "Bet amount is required")
    @Min(value = 1, message = "Bet amount must be greater than zero")
    private Long betAmount;

    @NotNull(message = "Selected cup is required")
    @Min(value = 1, message = "selectedCup must be 1, 2, or 3")
    @Max(value = 3, message = "selectedCup must be 1, 2, or 3")
    private Integer selectedCup;

    public ThreeCupsRequest() {
    }

    public ThreeCupsRequest(Long betAmount, Integer selectedCup) {
        this.betAmount = betAmount;
        this.selectedCup = selectedCup;
    }

    public Long getBetAmount() {
        return betAmount;
    }

    public void setBetAmount(Long betAmount) {
        this.betAmount = betAmount;
    }

    public Integer getSelectedCup() {
        return selectedCup;
    }

    public void setSelectedCup(Integer selectedCup) {
        this.selectedCup = selectedCup;
    }
}

