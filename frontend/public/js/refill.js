(() => {
    let timerId;
    let refreshId;

    function formatDuration(milliseconds) {
        const totalSeconds = Math.max(0, Math.ceil(milliseconds / 1000));
        const hours = Math.floor(totalSeconds / 3600);
        const minutes = Math.floor((totalSeconds % 3600) / 60);
        const seconds = totalSeconds % 60;
        return [hours, minutes, seconds].map(value => String(value).padStart(2, "0")).join(":");
    }

    async function refreshRefillStatus() {
        const display = document.getElementById("refillCountdown");
        try {
            const response = await apiFetch("/api/user/balance");
            if (!response.ok) return;
            const status = await response.json();
            const balanceDisplay = document.getElementById("userBalanceDisplay");
            if (balanceDisplay) balanceDisplay.textContent = Number(status.balance).toLocaleString();

            if (timerId) clearInterval(timerId);
            timerId = null;
            if (!display || !status.nextRefillAt) {
                if (display) display.hidden = true;
                if (refreshId) clearInterval(refreshId);
                refreshId = null;
                return;
            }

            display.hidden = false;
            const remainingAtSync = Date.parse(status.nextRefillAt) - Date.parse(status.serverTime);
            const monotonicStart = performance.now();
            const render = () => {
                const remaining = remainingAtSync - (performance.now() - monotonicStart);
                display.textContent = remaining > 0
                    ? `Free credits refill in ${formatDuration(remaining)}`
                    : "Free credits are being refilled...";
                if (remaining <= 0 && !refreshId) {
                    refreshId = setInterval(refreshRefillStatus, 5000);
                }
            };
            render();
            timerId = setInterval(render, 1000);
        } catch (error) {
            console.error("Could not refresh credit status:", error);
        }
    }

    window.refreshRefillStatus = refreshRefillStatus;
})();
