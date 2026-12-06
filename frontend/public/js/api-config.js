(() => {
    const configuredUrl = document.querySelector('meta[name="api-base-url"]')?.content?.trim();
    const fallbackUrl = window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1'
        ? `http://${window.location.hostname}:8080`
        : window.location.origin;
    const apiBaseUrl = configuredUrl && !configuredUrl.startsWith('%')
        ? configuredUrl.replace(/\/$/, '')
        : fallbackUrl;

    window.apiFetch = (path, options = {}) => fetch(`${apiBaseUrl}${path}`, {
        ...options,
        credentials: 'include'
    });
})();
