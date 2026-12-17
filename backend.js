function readCookie(name) {
    const match = document.cookie.split("; ").find(part => part.startsWith(name + "="));
    return match ? decodeURIComponent(match.substring(name.length + 1)) : "";
}

async function prepareCsrf() {
    if (window.location.protocol === "file:") {
        throw new Error("Open WildScape in Chrome at http://127.0.0.1:8080/ after starting the server (Open-WildScape-Chrome.bat or run-wildscape.ps1).");
    }
    let response;
    try {
        response = await fetch("/api/auth/csrf", { credentials: "same-origin" });
    } catch (e) {
        throw new Error("WildScape backend server is not running. Start it with Open-WildScape-Chrome.bat or run-wildscape.ps1 and open http://127.0.0.1:8080/");
    }
    if (!response.ok) throw new Error("WildScape backend API is not responding. Open http://127.0.0.1:8080/ after starting run-wildscape.ps1.");
    const payload = await response.json();
    return readCookie("XSRF-TOKEN") || payload.token;
}

async function wildScapeRequest(url, options = {}) {
    const method = (options.method || "GET").toUpperCase();
    const headers = new Headers(options.headers || {});
    const request = { ...options, method, credentials: "same-origin", headers };

    if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
        headers.set("X-XSRF-TOKEN", await prepareCsrf());
        if (options.body !== undefined && !(options.body instanceof URLSearchParams)) {
            headers.set("Content-Type", "application/json");
            request.body = JSON.stringify(options.body);
        }
    }

    const response = await fetch(url, request);
    const payload = response.status === 204 ? null : await response.json().catch(() => ({}));
    if (!response.ok) {
        const error = new Error(payload.message || "The request could not be completed.");
        error.status = response.status;
        throw error;
    }
    return payload;
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);
}
