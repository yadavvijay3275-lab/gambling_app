/**
 * games.js
 * Front-end controller for The Felt Table gaming lounge.
 * Connects Slot Machine, Guess the Number, and Three Cups to backend REST APIs.
 *
 * Rules strictly enforced:
 * - Frontend NEVER determines results or computes rewards.
 * - Frontend only submits user inputs.
 * - Server determines random result, outcome, reward, and balance.
 * - Buttons disabled while requests are pending.
 * - Error messages displayed cleanly.
 */

// Symbol to emoji mapping for Slot Machine
const SYMBOL_EMOJIS = {
    "Cherry": "🍒",
    "Lemon": "🍋",
    "Bell": "🔔",
    "Star": "⭐",
    "Diamond": "💎",
    "Seven": "7️⃣"
};

document.addEventListener("DOMContentLoaded", async () => {
    const userNameDisplay = document.getElementById("userNameDisplay");
    const userBalanceDisplay = document.getElementById("userBalanceDisplay");
    const btnLogout = document.getElementById("btnLogout");

    // 1. Session verification & load current player info
    try {
        const response = await apiFetch("/api/auth/me");
        if (!response.ok) {
            window.location.href = "login.html";
            return;
        }
        const data = await response.json();
        const user = data.user;
        if (user) {
            if (userNameDisplay) userNameDisplay.textContent = user.fullName || user.username;
            if (userBalanceDisplay) userBalanceDisplay.textContent = Number(user.balance).toLocaleString();
        }
        if (window.refreshRefillStatus) await window.refreshRefillStatus();
    } catch (err) {
        console.error("Auth check failed:", err);
        window.location.href = "login.html";
        return;
    }

    // Helper to update the balance across all displays
    function updateBalance(newBalance) {
        if (userBalanceDisplay && newBalance !== undefined) {
            userBalanceDisplay.textContent = Number(newBalance).toLocaleString();
        }
        if (window.refreshRefillStatus) window.refreshRefillStatus();
    }

    // Helper to render outcome messages
    function renderStatus(element, result, reward, extraText = "") {
        if (!element) return;
        if (result === "WIN") {
            element.innerHTML = `<span style="color: var(--success); font-weight: 700;">🎉 WIN! +${Number(reward).toLocaleString()} Credits.</span> ${extraText}`;
        } else if (result === "LOSS") {
            element.innerHTML = `<span style="color: var(--danger); font-weight: 700;">Better luck next time! (Loss)</span> ${extraText}`;
        } else {
            element.innerHTML = `<span style="color: var(--danger); font-weight: 600;">⚠️ ${extraText}</span>`;
        }
    }

    // =========================================================================
    // 🎰 1. SLOT MACHINE
    // =========================================================================
    const btnSpinSlot = document.getElementById("btnSpinSlot");
    const slotBetInput = document.getElementById("slotBet");
    const slot1 = document.getElementById("slot1");
    const slot2 = document.getElementById("slot2");
    const slot3 = document.getElementById("slot3");
    const slotStatus = document.getElementById("slotStatus");

    if (btnSpinSlot) {
        btnSpinSlot.addEventListener("click", async () => {
            const betAmount = parseInt(slotBetInput.value, 10);
            if (isNaN(betAmount) || betAmount <= 0) {
                renderStatus(slotStatus, null, 0, "Please enter a valid bet amount greater than 0.");
                return;
            }

            // Disable button during spin
            btnSpinSlot.disabled = true;
            btnSpinSlot.textContent = "Spinning...";
            slotStatus.innerHTML = `<span style="color: var(--gold-light);">Reels spinning...</span>`;

            try {
                const response = await apiFetch("/api/games/slot", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ betAmount })
                });

                const data = await response.json();

                if (response.ok) {
                    // Update symbols received from backend
                    const symbols = data.symbols || [];
                    if (symbols.length === 3) {
                        slot1.textContent = SYMBOL_EMOJIS[symbols[0]] || symbols[0];
                        slot2.textContent = SYMBOL_EMOJIS[symbols[1]] || symbols[1];
                        slot3.textContent = SYMBOL_EMOJIS[symbols[2]] || symbols[2];
                    }

                    renderStatus(slotStatus, data.result, data.reward, `Symbols: ${symbols.join(" - ")}`);
                    updateBalance(data.balance);
                } else {
                    const err = data.error || data.message || "Failed to spin slots.";
                    renderStatus(slotStatus, null, 0, err);
                }
            } catch (err) {
                console.error("Slot spin error:", err);
                renderStatus(slotStatus, null, 0, "Network error contacting server.");
            } finally {
                btnSpinSlot.disabled = false;
                btnSpinSlot.textContent = "Spin Reels";
            }
        });
    }

    // =========================================================================
    // 🔢 2. GUESS THE NUMBER
    // =========================================================================
    const btnPlayGuess = document.getElementById("btnPlayGuess");
    const guessInput = document.getElementById("guessInput");
    const guessBetInput = document.getElementById("guessBet");
    const guessDisplay = document.getElementById("guessDisplay");
    const guessStatus = document.getElementById("guessStatus");

    if (btnPlayGuess) {
        btnPlayGuess.addEventListener("click", async () => {
            const guess = parseInt(guessInput.value, 10);
            const betAmount = parseInt(guessBetInput.value, 10);

            if (isNaN(guess) || guess < 1 || guess > 10) {
                renderStatus(guessStatus, null, 0, "Please choose a number between 1 and 10.");
                return;
            }
            if (isNaN(betAmount) || betAmount <= 0) {
                renderStatus(guessStatus, null, 0, "Please enter a valid bet amount greater than 0.");
                return;
            }

            btnPlayGuess.disabled = true;
            btnPlayGuess.textContent = "Checking...";
            guessStatus.innerHTML = `<span style="color: var(--gold-light);">Checking your number...</span>`;

            try {
                const response = await apiFetch("/api/games/guess-number", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ betAmount, guess })
                });

                const data = await response.json();

                if (response.ok) {
                    if (guessDisplay) {
                        guessDisplay.textContent = data.winningNumber;
                    }
                    renderStatus(guessStatus, data.result, data.reward, `Winning number was ${data.winningNumber} (Your guess: ${data.guess}).`);
                    updateBalance(data.balance);
                } else {
                    const err = data.error || data.message || "Failed to submit guess.";
                    renderStatus(guessStatus, null, 0, err);
                }
            } catch (err) {
                console.error("Guess game error:", err);
                renderStatus(guessStatus, null, 0, "Network error contacting server.");
            } finally {
                btnPlayGuess.disabled = false;
                btnPlayGuess.textContent = "Place Guess";
            }
        });
    }

    // =========================================================================
    // 🥤 3. THREE CUPS
    // =========================================================================
    const btnPlayCups = document.getElementById("btnPlayCups");
    const cupsBetInput = document.getElementById("cupsBet");
    const cupsStatus = document.getElementById("cupsStatus");
    const cupButtons = document.querySelectorAll(".cup-btn");
    let currentSelectedCup = 1;

    // Cup selection click handling
    cupButtons.forEach(btn => {
        btn.addEventListener("click", () => {
            const cupNum = parseInt(btn.getAttribute("data-cup"), 10);
            currentSelectedCup = cupNum;

            cupButtons.forEach(b => {
                b.style.borderColor = "var(--border-subtle)";
                b.style.transform = "scale(1)";
            });
            btn.style.borderColor = "var(--gold)";
            btn.style.transform = "scale(1.08)";
            if (cupsStatus) {
                cupsStatus.innerHTML = `Selected <strong style="color: var(--gold);">Cup ${currentSelectedCup}</strong>. Click "Pick Cup" below to reveal!`;
            }
        });
    });

    if (btnPlayCups) {
        btnPlayCups.addEventListener("click", async () => {
            const betAmount = parseInt(cupsBetInput.value, 10);

            if (isNaN(currentSelectedCup) || currentSelectedCup < 1 || currentSelectedCup > 3) {
                renderStatus(cupsStatus, null, 0, "Please click on Cup 1, 2, or 3 above.");
                return;
            }
            if (isNaN(betAmount) || betAmount <= 0) {
                renderStatus(cupsStatus, null, 0, "Please enter a valid bet amount greater than 0.");
                return;
            }

            btnPlayCups.disabled = true;
            btnPlayCups.textContent = "Shuffling & Revealing...";
            cupsStatus.innerHTML = `<span style="color: var(--gold-light);">Lifting the cups...</span>`;

            try {
                const response = await apiFetch("/api/games/three-cups", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({
                        betAmount,
                        selectedCup: currentSelectedCup
                    })
                });

                const data = await response.json();

                if (response.ok) {
                    // Visually highlight winning cup
                    cupButtons.forEach(b => {
                        const num = parseInt(b.getAttribute("data-cup"), 10);
                        if (num === data.winningCup) {
                            b.innerHTML = `🏆<div style="font-size: 0.9rem; color: var(--gold); font-weight: bold;">Cup ${num} (Winner!)</div>`;
                            b.style.borderColor = "var(--gold)";
                        } else {
                            b.innerHTML = `🥤<div style="font-size: 0.9rem; color: var(--text-muted);">Cup ${num}</div>`;
                            b.style.borderColor = "var(--border-subtle)";
                        }
                    });

                    renderStatus(cupsStatus, data.result, data.reward, `Winning cup was Cup ${data.winningCup}.`);
                    updateBalance(data.balance);
                } else {
                    const err = data.error || data.message || "Failed to play Three Cups.";
                    renderStatus(cupsStatus, null, 0, err);
                }
            } catch (err) {
                console.error("Three cups error:", err);
                renderStatus(cupsStatus, null, 0, "Network error contacting server.");
            } finally {
                btnPlayCups.disabled = false;
                btnPlayCups.textContent = "Pick Cup";
            }
        });
    }

    // =========================================================================
    // Logout Action
    // =========================================================================
    if (btnLogout) {
        btnLogout.addEventListener("click", async () => {
            try {
                await apiFetch("/api/auth/logout", { method: "POST" });
            } catch (err) {
                console.error("Logout error:", err);
            } finally {
                window.location.href = "login.html";
            }
        });
    }
});
