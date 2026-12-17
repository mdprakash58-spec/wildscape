function wsGoBack(fallbackUrl) {
    const fallback = fallbackUrl || "index.html";
    try {
        if (window.history.length > 1 && document.referrer) {
            const ref = new URL(document.referrer);
            if (ref.origin === window.location.origin && ref.href !== window.location.href) {
                window.history.back();
                return;
            }
        }
    } catch (e) {
        // Ignore referrer parsing errors and use fallback
    }
    window.location.href = fallback;
}

function wsInitNavigation() {
    document.querySelectorAll("[data-ws-back]").forEach(btn => {
        if (btn.dataset.wsBackInit) return;
        btn.dataset.wsBackInit = "1";
        btn.addEventListener("click", event => {
            event.preventDefault();
            wsGoBack(btn.getAttribute("data-fallback") || "index.html");
        });
    });
}

function wsInitPasswordToggles(root) {
    const scope = root || document;
    scope.querySelectorAll('input[type="password"]').forEach(input => {
        if (input.dataset.wsPwInit === "1") return;
        input.dataset.wsPwInit = "1";

        const wrap = document.createElement("div");
        wrap.className = "ws-password-wrap";
        input.parentNode.insertBefore(wrap, input);
        wrap.appendChild(input);

        const toggle = document.createElement("button");
        toggle.type = "button";
        toggle.className = "ws-password-toggle";
        toggle.setAttribute("aria-label", "Show password");
        toggle.setAttribute("aria-pressed", "false");
        toggle.textContent = "👁 Show";

        toggle.addEventListener("click", () => {
            const showing = input.type === "text";
            input.type = showing ? "password" : "text";
            toggle.setAttribute("aria-pressed", String(!showing));
            toggle.setAttribute("aria-label", showing ? "Show password" : "Hide password");
            toggle.textContent = showing ? "👁 Show" : "🙈 Hide";
        });

        wrap.appendChild(toggle);
    });
}

function wsSavePendingTrip(plan) {
    if (!plan) return;
    localStorage.setItem("pendingTripPlan", JSON.stringify(plan));
}

function wsLoadPendingTrip() {
    try {
        const raw = localStorage.getItem("pendingTripPlan");
        return raw ? JSON.parse(raw) : null;
    } catch (e) {
        return null;
    }
}

function wsClearPendingTrip() {
    localStorage.removeItem("pendingTripPlan");
}

function wsSaveActiveTrip(plan) {
    if (!plan) return;
    localStorage.setItem("activeTripPlan", JSON.stringify(plan));
}

function wsLoadActiveTrip() {
    try {
        const raw = localStorage.getItem("activeTripPlan");
        return raw ? JSON.parse(raw) : null;
    } catch (e) {
        return null;
    }
}

function wsShowMapsReturnNotice(containerEl) {
    if (!containerEl) return;
    let notice = containerEl.querySelector(".ws-maps-notice");
    if (!notice) {
        notice = document.createElement("div");
        notice.className = "ws-maps-notice";
        containerEl.appendChild(notice);
    }
    notice.innerHTML = 'Google Maps opened in a new tab. <strong>WildScape stays open here</strong> — switch back to this tab anytime to continue.';
}

window.addEventListener("DOMContentLoaded", () => {
    wsInitNavigation();
    wsInitPasswordToggles();
});
