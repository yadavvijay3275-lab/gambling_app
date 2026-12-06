/**
 * history.js
 * Game history page controller.
 * Fetches all past games via GET /api/history.
 * Renders table with WIN/LOSS states, dates, bets, rewards.
 * Provides clean loading, error, and empty states.
 */
document.addEventListener("DOMContentLoaded", async () => {
    const userNameDisplay = document.getElementById("userNameDisplay");
    const userBalanceDisplay = document.getElementById("userBalanceDisplay");
    const btnLogout = document.getElementById("btnLogout");
    const historyTableBody = document.getElementById("historyTableBody");

    // 1. Session verification & load current player info
    try {
        const authRes = await apiFetch("/api/auth/me");
        if (!authRes.ok) {
            window.location.href = "login.html";
            return;
        }
        const authData = await authRes.json();
        const user = authData.user;
        if (user) {
            if (userNameDisplay) userNameDisplay.textContent = user.fullName || user.username;
            if (userBalanceDisplay) userBalanceDisplay.textContent = Number(user.balance).toLocaleString();
        }
    } catch (err) {
        console.error("Auth check failed:", err);
        window.location.href = "login.html";
        return;
    }

    // 2. Fetch full game history
    if (historyTableBody) {
        try {
            historyTableBody.innerHTML = `
                <tr>
                    <td colspan="5" style="text-align: center; color: var(--text-muted); padding: 2.5rem;">
                        <div style="font-size: 1.5rem; margin-bottom: 0.5rem;">⏳</div>
                        Loading your game history...
                    </td>
                </tr>
            `;

            const res = await apiFetch("/api/history");

            if (!res.ok) {
                historyTableBody.innerHTML = `
                    <tr>
                        <td colspan="5" style="text-align: center; color: var(--danger); padding: 2rem;">
                            ⚠️ Failed to retrieve game history. Please try again.
                        </td>
                    </tr>
                `;
                return;
            }

            const historyList = await res.json();

            if (!historyList || historyList.length === 0) {
                historyTableBody.innerHTML = `
                    <tr>
                        <td colspan="5" class="empty-state">
                            <div style="font-size: 2.5rem; margin-bottom: 0.75rem;">📜</div>
                            <div style="font-size: 1.15rem; font-weight: 700; color: var(--text-primary); margin-bottom: 0.35rem;">
                                No games played yet.
                            </div>
                            <p style="color: var(--text-muted); font-size: 0.9rem; margin-bottom: 1.25rem;">
                                Start a round on the tables to build your record.
                            </p>
                            <a href="games.html" class="btn btn-primary" style="font-size: 0.85rem; padding: 0.5rem 1rem;">Go to Games Lounge</a>
                        </td>
                    </tr>
                `;
                return;
            }

            historyTableBody.innerHTML = "";
            historyList.forEach(item => {
                const tr = document.createElement("tr");

                const dateStr = item.createdAt 
                    ? new Date(item.createdAt).toLocaleString(undefined, {
                        year: 'numeric',
                        month: 'short',
                        day: 'numeric',
                        hour: '2-digit',
                        minute: '2-digit'
                      })
                    : "-";

                const isWin = item.result === "WIN";
                const badge = isWin 
                    ? `<span class="badge-win">WIN</span>` 
                    : `<span class="badge-loss">LOSS</span>`;

                const rewardDisplay = isWin 
                    ? `<strong style="color: var(--success);">+${Number(item.reward).toLocaleString()}</strong>` 
                    : `<span style="color: var(--text-muted);">0</span>`;

                tr.innerHTML = `
                    <td>${dateStr}</td>
                    <td><strong>${item.gameName}</strong></td>
                    <td>${Number(item.betAmount).toLocaleString()}</td>
                    <td>${badge}</td>
                    <td>${rewardDisplay}</td>
                `;
                historyTableBody.appendChild(tr);
            });

        } catch (err) {
            console.error("Error fetching history:", err);
            historyTableBody.innerHTML = `
                <tr>
                    <td colspan="5" style="text-align: center; color: var(--danger); padding: 2rem;">
                        ⚠️ Network error connecting to history server.
                    </td>
                </tr>
            `;
        }
    }

    // 3. Handle Logout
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
