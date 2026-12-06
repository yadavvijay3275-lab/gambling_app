/**
 * app.js
 * Dashboard session controller.
 * Checks authentication status via GET /api/auth/me.
 * If not authenticated, redirects directly to login.html.
 * Handles logout via POST /api/auth/logout.
 * Fetches and displays recent games via GET /api/history.
 */
document.addEventListener("DOMContentLoaded", async () => {
    const userNameDisplay = document.getElementById("userNameDisplay");
    const userBalanceDisplay = document.getElementById("userBalanceDisplay");
    const btnLogout = document.getElementById("btnLogout");
    const recentHistoryBody = document.getElementById("recentHistoryBody");

    // 1. Verify session on load
    try {
        const response = await apiFetch("/api/auth/me");

        if (!response.ok) {
            window.location.href = "login.html";
            return;
        }

        const data = await response.json();
        const user = data.user;

        if (user) {
            if (userNameDisplay) {
                userNameDisplay.textContent = user.fullName || user.username;
            }
            if (userBalanceDisplay) {
                userBalanceDisplay.textContent = Number(user.balance).toLocaleString();
            }
        }
        if (window.refreshRefillStatus) await window.refreshRefillStatus();
    } catch (err) {
        console.error("Auth check failed:", err);
        window.location.href = "login.html";
        return;
    }

    // 2. Load recent history (top 5 games)
    if (recentHistoryBody) {
        try {
            const histRes = await apiFetch("/api/history");
            if (histRes.ok) {
                const list = await histRes.json();
                if (list && list.length > 0) {
                    recentHistoryBody.innerHTML = "";
                    // Take top 5
                    const top5 = list.slice(0, 5);
                    top5.forEach(item => {
                        const tr = document.createElement("tr");

                        const dateStr = item.createdAt 
                            ? new Date(item.createdAt).toLocaleString(undefined, {
                                month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit'
                              })
                            : "-";

                        const isWin = item.result === "WIN";
                        const outcomeBadge = isWin 
                            ? `<span class="badge-win">WIN</span>` 
                            : `<span class="badge-loss">LOSS</span>`;

                        const rewardStr = isWin 
                            ? `+${Number(item.reward).toLocaleString()}` 
                            : `0`;

                        tr.innerHTML = `
                            <td>${dateStr}</td>
                            <td><strong>${item.gameName}</strong></td>
                            <td>${Number(item.betAmount).toLocaleString()}</td>
                            <td>${outcomeBadge}</td>
                            <td style="${isWin ? 'color: var(--success); font-weight: 600;' : 'color: var(--text-muted);'}">${rewardStr}</td>
                        `;
                        recentHistoryBody.appendChild(tr);
                    });
                } else {
                    recentHistoryBody.innerHTML = `
                        <tr>
                            <td colspan="5" class="empty-state">
                                <div style="font-size: 2rem; margin-bottom: 0.5rem;">🎲</div>
                                <div style="font-weight: 600; color: var(--text-primary); margin-bottom: 0.25rem;">No games played yet.</div>
                                <div style="font-size: 0.85rem; color: var(--text-muted);">Head to the games lounge and test your luck!</div>
                            </td>
                        </tr>
                    `;
                }
            } else {
                recentHistoryBody.innerHTML = `
                    <tr>
                        <td colspan="5" style="text-align: center; color: var(--danger); padding: 1.5rem;">Unable to load recent history.</td>
                    </tr>
                `;
            }
        } catch (err) {
            console.error("Failed to load history:", err);
            recentHistoryBody.innerHTML = `
                <tr>
                    <td colspan="5" style="text-align: center; color: var(--danger); padding: 1.5rem;">Unable to load recent history.</td>
                </tr>
            `;
        }
    }

    // 3. Handle Logout
    if (btnLogout) {
        btnLogout.addEventListener("click", async () => {
            try {
                await apiFetch("/api/auth/logout", {
                    method: "POST"
                });
            } catch (err) {
                console.error("Logout request error:", err);
            } finally {
                window.location.href = "login.html";
            }
        });
    }
});
