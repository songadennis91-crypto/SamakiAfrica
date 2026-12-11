/**
 * SamakiLink Africa - Core Front-End Controller
 */

// Global Application State
const state = {
    currentUser: null,
    networkOnline: true,
    listings: [],
    auctions: {},
    pools: [],
    bookings: [],
    escrowTxs: [],
    deliveries: [],
    selectedTripId: null,
    feeStats: null,
    allUsers: [],
    lastAlertedDueUser: null,
    sfpi: {},
    tradeProfiles: {},
    marketStats: {},
    offlineCache: JSON.parse(localStorage.getItem('samakilink_offline_cache') || '[]'),
    activeView: 'view-login',
    activeTab: '',
    wizardStep: 1,
    wizardData: {
        species: 'Tilapia',
        weight: 0,
        condition: 'Fresh',
        landingLocation: 'Dunga Beach',
        urgency: 'High',
        priceExpectation: 0,
        isPrelanding: true
    },
    mapInstance: null,
    mapTileLayer: null,
    mapMarkers: {},
    mapRouteLine: null,
    mapCoveredLine: null,
    currentMapLayerKey: 'google_streets',
    gpsWatchId: null
};

// Available View Options per Role Category
const roleViews = {
    "Fisher": [
        { id: "dashboard", label: "My Dashboard", icon: "fa-chart-pie", viewId: "view-fisher-dashboard" },
        { id: "tracking", label: "Live GPS Tracking", icon: "fa-route", viewId: "view-live-tracking" },
        { id: "decision-helper", label: "Decision Helper", icon: "fa-calculator", viewId: "view-fisher-helper" },
        { id: "price-index", label: "Fair Price Index (SFPI)", icon: "fa-money-check-dollar", viewId: "view-fisher-helper" }
    ],
    "BMU": [
        { id: "bmu", label: "Inspect Catches", icon: "fa-scale-balanced", viewId: "view-bmu-panel" }
    ],
    "Cooperative": [
        { id: "coop", label: "Cooperative Pools", icon: "fa-object-group", viewId: "view-coop-panel" },
        { id: "tracking", label: "Live GPS Tracking", icon: "fa-route", viewId: "view-live-tracking" }
    ],
    "Fish Buyer / Local Trader": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "tracking", label: "Live GPS Tracking", icon: "fa-route", viewId: "view-live-tracking" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Restaurant / Hotel": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "tracking", label: "Live GPS Tracking", icon: "fa-route", viewId: "view-live-tracking" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Fish Processor": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "tracking", label: "Live GPS Tracking", icon: "fa-route", viewId: "view-live-tracking" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Supermarket / Wholesale Buyer": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "tracking", label: "Live GPS Tracking", icon: "fa-route", viewId: "view-live-tracking" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Transporter": [
        { id: "tracking", label: "Live Rider GPS Rides", icon: "fa-motorcycle", viewId: "view-live-tracking" },
        { id: "logistics", label: "My Bookings", icon: "fa-calendar-check", viewId: "view-logistics" }
    ],
    "Cold Storage Operator": [
        { id: "logistics", label: "My Storage Bookings", icon: "fa-warehouse", viewId: "view-logistics" }
    ],
    "Foundation Administrator": [
        { id: "admin", label: "Owner & Admin Panel", icon: "fa-user-lock", viewId: "view-admin-panel" },
        { id: "tracking", label: "All Live GPS Trips", icon: "fa-route", viewId: "view-live-tracking" }
    ],
    "Government / Fisheries Observer": [
        { id: "gov", label: "Impact & Fairness Index", icon: "fa-globe", viewId: "view-analytics" }
    ],
    "Development Partner / Data Viewer": [
        { id: "donor", label: "Donor Dashboards", icon: "fa-chart-line", viewId: "view-analytics" }
    ]
};

// Base URL for api calls
const API_URL = '/api';

// Initialize App
document.addEventListener("DOMContentLoaded", () => {
    setupEventListeners();
    
    // Perform initial automatic login with default persona
    const initialUser = document.getElementById("persona-switcher").value;
    handlePersonaSwitch(initialUser);

    // Start background syncing loop (polls server state)
    setInterval(pollServerState, 1500);
});

// Event Bindings
function setupEventListeners() {
    // Persona dropdown switch
    document.getElementById("persona-switcher").addEventListener("change", (e) => {
        handlePersonaSwitch(e.target.value);
    });

    // Header "New Account" shortcut
    const openRegBtn = document.getElementById("header-open-register-btn");
    if (openRegBtn) {
        openRegBtn.addEventListener("click", () => {
            showView("view-login");
            switchLoginTab("register");
        });
    }

    // Login / Register Tabs
    const tabDemo = document.getElementById("tab-demo-personas");
    const tabReg = document.getElementById("tab-register-account");
    if (tabDemo) tabDemo.addEventListener("click", () => switchLoginTab("personas"));
    if (tabReg) tabReg.addEventListener("click", () => switchLoginTab("register"));

    // Registration Capital / Fee preview
    const regCap = document.getElementById("reg-capital");
    const regRole = document.getElementById("reg-role");
    if (regCap) regCap.addEventListener("input", updateRegistrationFeePreview);
    if (regRole) regRole.addEventListener("change", updateRegistrationFeePreview);

    const signupForm = document.getElementById("signup-form");
    if (signupForm) signupForm.addEventListener("submit", handleAccountRegistration);

    // Monthly KSh 500 Installment Payment Buttons
    const headerSubBadge = document.getElementById("header-sub-badge");
    const bannerPayBtn = document.getElementById("banner-pay-monthly-btn");
    const fisherPayBtn = document.getElementById("fisher-pay-sub-btn");
    if (headerSubBadge) headerSubBadge.addEventListener("click", payMonthlyInstallment);
    if (bannerPayBtn) bannerPayBtn.addEventListener("click", payMonthlyInstallment);
    if (fisherPayBtn) fisherPayBtn.addEventListener("click", payMonthlyInstallment);

    document.querySelectorAll(".sim-month-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            if (state.currentUser) simulateMonthTick(state.currentUser.username);
        });
    });

    // Network status toggle (Online/Offline simulator)
    document.getElementById("network-toggle").addEventListener("change", (e) => {
        state.networkOnline = e.target.checked;
        const statusLabel = document.getElementById("network-status-label");
        const offlineAlert = document.getElementById("offline-alert");

        if (state.networkOnline) {
            statusLabel.className = "status-badge online";
            statusLabel.innerHTML = `<i class="fa-solid fa-circle-nodes"></i> Online`;
            if (offlineAlert) offlineAlert.classList.add("hidden");
            // Auto sync when back online
            if (state.offlineCache.length > 0) {
                syncOfflineListings();
            }
        } else {
            statusLabel.className = "status-badge offline";
            statusLabel.innerHTML = `<i class="fa-solid fa-wifi-slash"></i> Offline`;
            if (offlineAlert) offlineAlert.classList.remove("hidden");
            updateOfflineStats();
        }
    });

    // Manual sync button
    const syncBtn = document.getElementById("sync-now-btn");
    if (syncBtn) {
        syncBtn.addEventListener("click", syncOfflineListings);
    }

    // Wizard launch
    const newListingBtn = document.getElementById("new-listing-btn");
    if (newListingBtn) {
        newListingBtn.addEventListener("click", launchWizard);
    }

    // Wizard navigation buttons
    document.getElementById("wizard-prev-btn").addEventListener("click", prevWizardStep);
    document.getElementById("wizard-next-btn").addEventListener("click", nextWizardStep);
    document.getElementById("cancel-wizard-btn").addEventListener("click", exitWizard);

    // Wizard selection cards
    document.querySelectorAll(".species-card").forEach(card => {
        card.addEventListener("click", (e) => {
            document.querySelectorAll(".species-card").forEach(c => c.classList.remove("active"));
            const target = e.currentTarget;
            target.classList.add("active");
            state.wizardData.species = target.dataset.species;
            updateWizardSuggestedPrice();
        });
    });

    document.querySelectorAll(".condition-card").forEach(card => {
        card.addEventListener("click", (e) => {
            document.querySelectorAll(".condition-card").forEach(c => c.classList.remove("active"));
            const target = e.currentTarget;
            target.classList.add("active");
            state.wizardData.condition = target.dataset.condition;
        });
    });

    document.querySelectorAll(".urgency-card").forEach(card => {
        card.addEventListener("click", (e) => {
            document.querySelectorAll(".urgency-card").forEach(c => c.classList.remove("active"));
            const target = e.currentTarget;
            target.classList.add("active");
            state.wizardData.urgency = target.dataset.urgency;
        });
    });

    // Weight and Price input listeners to update estimation calculations
    document.getElementById("wizard-weight").addEventListener("input", (e) => {
        state.wizardData.weight = parseFloat(e.target.value) || 0;
        updateWizardEarnings();
    });

    document.getElementById("wizard-price").addEventListener("input", (e) => {
        state.wizardData.priceExpectation = parseFloat(e.target.value) || 0;
        updateWizardEarnings();
    });

    // Decision Helper Form triggers
    const calcDecisionBtn = document.getElementById("calculate-decision-btn");
    if (calcDecisionBtn) {
        calcDecisionBtn.addEventListener("click", calculateDecisionMargins);
    }

    // BMU Verification modal triggers
    document.getElementById("close-bmu-modal-btn").addEventListener("click", () => {
        document.getElementById("bmu-audit-modal").classList.remove("active");
    });
    
    document.getElementById("bmu-verify-form").addEventListener("submit", submitBMUVerification);

    // Order & GPS Delivery Agreement Modal triggers
    const closeOrderBtn = document.getElementById("close-order-modal-btn");
    if (closeOrderBtn) {
        closeOrderBtn.addEventListener("click", () => {
            document.getElementById("order-agreement-modal").classList.remove("active");
        });
    }
    const orderQtyInput = document.getElementById("order-exact-qty");
    if (orderQtyInput) orderQtyInput.addEventListener("input", updateOrderAgreementSummary);
    const orderRiderSel = document.getElementById("order-rider-select");
    if (orderRiderSel) orderRiderSel.addEventListener("change", updateOrderAgreementSummary);
    const orderDestSel = document.getElementById("order-dest-select");
    if (orderDestSel) {
        orderDestSel.addEventListener("change", () => {
            const opt = orderDestSel.options[orderDestSel.selectedIndex];
            document.getElementById("order-dest-lat").value = opt.dataset.lat;
            document.getElementById("order-dest-lng").value = opt.dataset.lng;
            document.getElementById("order-gps-preview").textContent = `GPS: ${opt.dataset.lat}, ${opt.dataset.lng}`;
        });
    }
    const useMyGpsBtn = document.getElementById("btn-order-use-my-gps");
    if (useMyGpsBtn) {
        useMyGpsBtn.addEventListener("click", () => {
            if (!navigator.geolocation) {
                alert("Browser Geolocation is not supported on this device.");
                return;
            }
            navigator.geolocation.getCurrentPosition(pos => {
                const lat = pos.coords.latitude.toFixed(6);
                const lng = pos.coords.longitude.toFixed(6);
                document.getElementById("order-dest-lat").value = lat;
                document.getElementById("order-dest-lng").value = lng;
                document.getElementById("order-gps-preview").textContent = `My Device GPS: ${lat}, ${lng}`;
            }, err => {
                alert("Could not read GPS location: " + err.message);
            });
        });
    }
    const orderForm = document.getElementById("order-agreement-form");
    if (orderForm) orderForm.addEventListener("submit", submitOrderAgreement);

    // Live GPS Tracking Controls
    const mapLayerSel = document.getElementById("gps-map-layer-select");
    if (mapLayerSel) {
        mapLayerSel.addEventListener("change", (e) => {
            state.currentMapLayerKey = e.target.value;
            if (state.mapInstance) {
                applyMapTileLayer();
            }
        });
    }
    const shareGpsBtn = document.getElementById("btn-share-browser-gps");
    if (shareGpsBtn) shareGpsBtn.addEventListener("click", toggleDeviceGpsBroadcast);

    const sellerAgreeBtn = document.getElementById("btn-seller-agree");
    if (sellerAgreeBtn) sellerAgreeBtn.addEventListener("click", () => handleDeliveryAction("agree", { side: "seller" }));
    const riderAcceptBtn = document.getElementById("btn-rider-accept");
    if (riderAcceptBtn) riderAcceptBtn.addEventListener("click", () => handleDeliveryAction("accept", { riderId: state.currentUser.username }));
    const riderStartBtn = document.getElementById("btn-rider-start");
    if (riderStartBtn) riderStartBtn.addEventListener("click", () => handleDeliveryAction("start", {}));
    const confirmExactQtyBtn = document.getElementById("btn-confirm-exact-qty");
    if (confirmExactQtyBtn) confirmExactQtyBtn.addEventListener("click", submitConfirmExactQuantity);

    // Admin Fee Settings & Month Simulator
    const adminFeesForm = document.getElementById("admin-fees-form");
    if (adminFeesForm) adminFeesForm.addEventListener("submit", submitAdminFeeUpdate);
    const adminSimBtn = document.getElementById("admin-sim-month-btn");
    if (adminSimBtn) {
        adminSimBtn.addEventListener("click", () => {
            const targetUser = document.getElementById("admin-sim-user").value;
            simulateMonthTick(targetUser);
        });
    }

    // Cooperative pooling trigger
    const createPoolBtn = document.getElementById("create-pool-btn");
    if (createPoolBtn) {
        createPoolBtn.addEventListener("click", submitCoopAggregation);
    }

    // Passport search trigger
    document.getElementById("passport-search-form").addEventListener("submit", (e) => {
        e.preventDefault();
        const passportId = document.getElementById("passport-search-id").value.trim();
        if (passportId) {
            renderTraceabilityPassport(passportId);
        }
    });

    // Logistics bookings delegation
    document.querySelectorAll(".book-service-btn").forEach(btn => {
        btn.addEventListener("click", handleLogisticsBooking);
    });

    // Logout
    document.getElementById("logout-button").addEventListener("click", () => {
        showView("view-login");
        switchLoginTab("personas");
    });
}

function switchLoginTab(tab) {
    const tabDemo = document.getElementById("tab-demo-personas");
    const tabReg = document.getElementById("tab-register-account");
    const personasSec = document.getElementById("personas-section");
    const regSec = document.getElementById("register-section");
    if (!tabDemo || !tabReg || !personasSec || !regSec) return;

    if (tab === "register") {
        tabDemo.classList.remove("active");
        tabReg.classList.add("active");
        personasSec.classList.add("hidden");
        regSec.classList.remove("hidden");
        updateRegistrationFeePreview();
    } else {
        tabReg.classList.remove("active");
        tabDemo.classList.add("active");
        regSec.classList.add("hidden");
        personasSec.classList.remove("hidden");
    }
}

function updateRegistrationFeePreview() {
    const cap = parseFloat(document.getElementById("reg-capital")?.value) || 0;
    const regEl = document.getElementById("display-reg-fee");
    const moEl = document.getElementById("display-monthly-fee");
    const netEl = document.getElementById("display-net-capital");
    if (regEl) regEl.textContent = "KSh 0.00 (Free)";
    if (moEl) moEl.textContent = "KSh 500.00 / month";
    if (netEl) netEl.textContent = "KSh " + cap.toLocaleString('en-KE', { minimumFractionDigits: 2 });
}

async function handleAccountRegistration(e) {
    e.preventDefault();
    const payload = {
        username: document.getElementById("reg-username").value.trim(),
        displayName: document.getElementById("reg-displayname").value.trim(),
        password: document.getElementById("reg-password").value.trim(),
        location: document.getElementById("reg-location").value,
        role: document.getElementById("reg-role").value,
        initialCapital: parseFloat(document.getElementById("reg-capital").value) || 0
    };

    try {
        const res = await fetch(`${API_URL}/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const ans = await res.json();
        if (!ans.success) {
            alert(ans.message || "Registration failed");
            return;
        }
        // Add to persona switcher and auto-login
        const switcher = document.getElementById("persona-switcher");
        if (switcher && !Array.from(switcher.options).some(o => o.value === ans.user.username)) {
            const opt = document.createElement("option");
            opt.value = ans.user.username;
            opt.textContent = `${ans.user.displayName} (${ans.user.role})`;
            switcher.appendChild(opt);
        }
        switcher.value = ans.user.username;
        alert(ans.message);
        state.currentUser = ans.user;
        applyLoggedInUser(ans.user);
    } catch (err) {
        alert("Failed to register account: " + err.message);
    }
}

async function payMonthlyInstallment() {
    if (!state.currentUser) return;
    if (!confirm(`Pay monthly installment of KSh 500.00 to the System Owner from your wallet?`)) return;
    try {
        const res = await fetch(`${API_URL}/pay-installment`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: state.currentUser.username })
        });
        const ans = await res.json();
        alert(ans.message);
        if (ans.success && ans.user) {
            state.currentUser = ans.user;
            state.lastAlertedDueUser = null;
            updateWalletUI(ans.user.balance);
            updateSubscriptionAndCommissionUI();
            pollServerState();
        }
    } catch (err) {
        alert("Payment error: " + err.message);
    }
}

async function simulateMonthTick(username) {
    try {
        const res = await fetch(`${API_URL}/simulate-month-tick`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username })
        });
        const ans = await res.json();
        alert(ans.message);
        state.lastAlertedDueUser = null;
        if (state.currentUser && state.currentUser.username === username && ans.user) {
            state.currentUser = ans.user;
            updateSubscriptionAndCommissionUI();
        }
        pollServerState();
    } catch (err) {
        alert("Simulation failed: " + err.message);
    }
}

// Switching Persona Handler
async function handlePersonaSwitch(username) {
    showView("view-loading");
    
    try {
        // Authenticate session
        const response = await fetch(`${API_URL}/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: username, password: 'pass' })
        });
        const result = await response.json();
        
        if (result.success) {
            applyLoggedInUser(result.user);
        }
    } catch (e) {
        console.error("Login failed, falling back to local simulation:", e);
        // Fallback for offline load
        state.currentUser = { username: username, role: "Fisher", displayName: "Juma Omari (Offline)", balance: 2500, isTradingRole: true, monthlyDue: false, firstTradeFree: false };
        renderSidebarNavigation();
        showView("view-fisher-dashboard");
    }
}

function applyLoggedInUser(user) {
    state.currentUser = user;
    document.getElementById("user-display-name").textContent = state.currentUser.displayName;
    document.getElementById("user-role-badge").textContent = state.currentUser.role;
    updateWalletUI(state.currentUser.balance);
    updateSubscriptionAndCommissionUI();
    renderSidebarNavigation();

    const tabs = roleViews[state.currentUser.role] || [];
    if (tabs.length > 0) {
        navigateToTab(tabs[0]);
    } else {
        showView("view-login");
    }
}

function updateSubscriptionAndCommissionUI() {
    const user = state.currentUser;
    if (!user) return;

    const commBadge = document.getElementById("header-comm-badge");
    const commText = document.getElementById("header-comm-text");
    const subBadge = document.getElementById("header-sub-badge");
    const subText = document.getElementById("header-sub-text");
    const dueBanner = document.getElementById("monthly-due-banner");
    const dueBannerMsg = document.getElementById("monthly-due-banner-msg");
    const firstTradeBanner = document.getElementById("first-trade-free-banner");

    if (user.isTradingRole) {
        if (commBadge) commBadge.style.display = "flex";
        if (user.firstTradeFree) {
            if (commText) commText.textContent = "1st Trade: 0% FREE";
            if (commBadge) {
                commBadge.style.borderColor = "var(--color-emerald)";
                commBadge.style.background = "rgba(16, 185, 129, 0.15)";
            }
            if (firstTradeBanner) firstTradeBanner.classList.remove("hidden");
        } else {
            if (commText) commText.textContent = "0.5% Owner Comm";
            if (commBadge) {
                commBadge.style.borderColor = "var(--color-teal)";
                commBadge.style.background = "rgba(20, 184, 166, 0.12)";
            }
            if (firstTradeBanner) firstTradeBanner.classList.add("hidden");
        }

        if (subBadge) subBadge.style.display = "flex";
        if (user.monthlyDue) {
            if (subText) subText.textContent = "DUE NOW: KSh 500";
            if (subBadge) {
                subBadge.style.borderColor = "var(--color-red)";
                subBadge.style.background = "rgba(239, 68, 68, 0.2)";
            }
            if (dueBanner) dueBanner.classList.remove("hidden");
            if (dueBannerMsg) {
                dueBannerMsg.textContent = `1-Month Alert for ${user.displayName} (${user.role}): Your monthly cycle is complete. Please pay KSh 500.00 monthly installment to the system owner.`;
            }
            if (state.lastAlertedDueUser !== user.username) {
                state.lastAlertedDueUser = user.username;
                // Non-blocking toast alert in console + subtle notification if desired
                setTimeout(() => {
                    if (state.currentUser && state.currentUser.username === user.username && state.currentUser.monthlyDue) {
                        alert(`MONTHLY INSTALLMENT ALERT (KSh 500)\n\nHello ${user.displayName}, a full 1-month cycle has elapsed. Please pay your KSh 500.00 monthly installment using the alert banner or header badge.`);
                    }
                }, 400);
            }
        } else {
            const days = user.daysUntilDue != null ? user.daysUntilDue : 30;
            if (subText) subText.textContent = `KSh 500 (${days}d left)`;
            if (subBadge) {
                subBadge.style.borderColor = "var(--color-gold)";
                subBadge.style.background = "rgba(245, 158, 11, 0.15)";
            }
            if (dueBanner) dueBanner.classList.add("hidden");
        }
    } else {
        if (commBadge) commBadge.style.display = "none";
        if (subBadge) subBadge.style.display = "none";
        if (dueBanner) dueBanner.classList.add("hidden");
        if (firstTradeBanner) firstTradeBanner.classList.add("hidden");
    }

    // Fisher dashboard card text
    const fisherSubDueTxt = document.getElementById("fisher-sub-due-txt");
    if (fisherSubDueTxt && user.isTradingRole) {
        fisherSubDueTxt.textContent = user.monthlyDue ? "DUE NOW! 1 month elapsed" : `Next due in ${user.daysUntilDue || 30} days`;
        fisherSubDueTxt.style.color = user.monthlyDue ? "var(--color-red)" : "var(--text-muted)";
    }
}

// Wallet Rendering Helper
function updateWalletUI(amount) {
    document.getElementById("wallet-balance").textContent = "KSh " + amount.toLocaleString('en-KE', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

// Side Menu Renderer
function renderSidebarNavigation() {
    const menu = document.getElementById("sidebar-menu");
    menu.innerHTML = "";
    
    const tabs = roleViews[state.currentUser.role] || [];
    tabs.forEach(tab => {
        const li = document.createElement("li");
        li.className = `nav-item ${state.activeTab === tab.id ? 'active' : ''}`;
        li.innerHTML = `<a href="#${tab.id}"><i class="fa-solid ${tab.icon}"></i> ${tab.label}</a>`;
        
        li.addEventListener("click", (e) => {
            e.preventDefault();
            navigateToTab(tab);
        });
        menu.appendChild(li);
    });
}

// Tab navigation router
function navigateToTab(tab) {
    state.activeTab = tab.id;
    
    // Highlight menu
    document.querySelectorAll(".nav-item").forEach(item => {
        item.classList.remove("active");
        if (item.textContent.trim().includes(tab.label)) {
            item.classList.add("active");
        }
    });

    // Render corresponding view
    showView(tab.viewId);
    
    // Trigger immediate page-specific loads
    triggerViewLoad(tab.id);
}

// View Visibility Controller
function showView(viewId) {
    state.activeView = viewId;
    document.querySelectorAll(".view-panel").forEach(panel => {
        panel.classList.remove("active");
    });
    const targetPanel = document.getElementById(viewId);
    if (targetPanel) {
        targetPanel.classList.add("active");
    }
}

// View-specific trigger refreshes
function triggerViewLoad(tabId) {
    // Refresh stats
    pollServerState();

    if (tabId === "dashboard" && state.currentUser.role === "Fisher") {
        renderFisherDashboard();
    } else if (tabId === "tracking") {
        renderLiveTracking();
        setTimeout(() => {
            if (state.mapInstance) state.mapInstance.invalidateSize();
        }, 120);
    } else if (tabId === "bmu") {
        renderBMUInspector();
    } else if (tabId === "coop") {
        renderCooperativeAggregator();
    } else if (tabId === "market") {
        renderMarketplace();
    } else if (tabId === "traceability") {
        renderTraceabilityDashboard();
    } else if (tabId === "logistics") {
        renderLogisticsBookings();
    } else if (tabId === "gov" || tabId === "donor") {
        renderAnalyticsDashboards();
    } else if (tabId === "admin") {
        renderAdminDashboard();
    }
}

// Polling data updates
async function pollServerState() {
    if (!state.networkOnline) {
        if (state.activeView === "view-live-tracking") renderLiveTracking();
        return; // skip API fetches in offline mode
    }

    try {
        const [listingsRes, auctionsRes, poolsRes, bookingsRes, sfpiRes, profilesRes, escrowsRes, deliveriesRes, statsRes] = await Promise.all([
            fetch(`${API_URL}/catch-listings`).then(r => r.json()),
            fetch(`${API_URL}/auctions`).then(r => r.json()),
            fetch(`${API_URL}/coop-pools`).then(r => r.json()),
            fetch(`${API_URL}/bookings`).then(r => r.json()),
            fetch(`${API_URL}/sfpi`).then(r => r.json()),
            fetch(`${API_URL}/trade-profiles`).then(r => r.json()),
            fetch(`${API_URL}/escrow-txs`).then(r => r.json()),
            fetch(`${API_URL}/deliveries`).then(r => r.json()),
            fetch(`${API_URL}/market-fairness`).then(r => r.json())
        ]);

        state.listings = listingsRes;
        state.auctions = auctionsRes;
        state.pools = poolsRes;
        state.bookings = bookingsRes;
        state.sfpi = sfpiRes;
        state.tradeProfiles = profilesRes;
        state.escrowTxs = escrowsRes;
        state.deliveries = deliveriesRes;
        state.marketStats = statsRes;

        // Dynamic visual updates for currently active views
        if (state.activeView === "view-fisher-dashboard") {
            renderFisherDashboard();
        } else if (state.activeView === "view-live-tracking") {
            renderLiveTracking();
        } else if (state.activeView === "view-bmu-panel") {
            renderBMUInspector();
        } else if (state.activeView === "view-coop-panel") {
            renderCooperativeAggregator();
        } else if (state.activeView === "view-buyer-market") {
            updateLiveAuctionsGrid();
        } else if (state.activeView === "view-admin-panel") {
            renderAdminDashboard();
        } else if (state.activeView === "view-analytics") {
            renderAnalyticsDashboards();
        }

        updateUserHeaderWidget();

    } catch (e) {
        console.warn("Polling error (possible server down):", e);
    }
}

function updateUserHeaderWidget() {
    if (!state.currentUser) return;
    fetch(`${API_URL}/users`)
        .then(r => r.json())
        .then(users => {
            state.allUsers = users;
            const match = users.find(u => u.username === state.currentUser.username);
            if (match) {
                state.currentUser = match;
                updateWalletUI(state.currentUser.balance);
                updateSubscriptionAndCommissionUI();
            }
        }).catch(() => {});
}

// --- FISHER LANDING DASHBOARD IMPLEMENTATION ---
function renderFisherDashboard() {
    const tableBody = document.querySelector("#fisher-catches-table tbody");
    tableBody.innerHTML = "";

    // Show offline alerts if cache exists
    const offlineAlert = document.getElementById("offline-alert");
    if (!state.networkOnline && state.offlineCache.length > 0) {
        offlineAlert.classList.remove("hidden");
        document.getElementById("offline-cache-count").textContent = state.offlineCache.length;
    }

    // Merge offline listings and server listings
    const myServerCatches = state.listings.filter(cl => cl.fisherId === state.currentUser.username);
    const displayedCatches = [...state.offlineCache, ...myServerCatches];

    // Compute stats
    const activeCount = displayedCatches.filter(c => c.status !== 'Completed' && c.status !== 'Sold').length;
    let lockedEscrow = 0;
    state.escrowTxs.forEach(tx => {
        if (tx.fisherId === state.currentUser.username && tx.status === 'Locked') {
            lockedEscrow += tx.amount;
        }
    });

    document.getElementById("fisher-stat-active").textContent = activeCount;
    document.getElementById("fisher-stat-escrow").textContent = "KSh " + lockedEscrow.toLocaleString('en-KE', { minimumFractionDigits: 2 });
    
    const rating = state.tradeProfiles[state.currentUser.username]?.rating || 5.0;
    document.getElementById("fisher-stat-rating").textContent = rating.toFixed(1) + " ★";

    if (displayedCatches.length === 0) {
        tableBody.innerHTML = `<tr><td colspan="7" class="text-center">No catches or pre-landing alerts logged yet. Click Create Listing above.</td></tr>`;
        return;
    }

    // Sort by timestamp descending
    displayedCatches.sort((a, b) => b.timestamp - a.timestamp);

    displayedCatches.forEach(cl => {
        const tr = document.createElement("tr");
        const dateStr = new Date(cl.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
        
        let statusBadge = '';
        if (cl.status === 'Pending Verification') statusBadge = `<span class="badge badge-pending">Pending BMU Audit</span>`;
        else if (cl.status === 'Auction Active') statusBadge = `<span class="badge badge-active">Live Auction</span>`;
        else if (cl.status === 'Direct Market') statusBadge = `<span class="badge badge-success">Direct Sale Market</span>`;
        else if (cl.status === 'Pending Escrow') statusBadge = `<span class="badge badge-pending">Funds in Escrow</span>`;
        else if (cl.status === 'Completed') statusBadge = `<span class="badge badge-success">Completed (Paid)</span>`;
        else if (cl.status === 'Offline Cached') statusBadge = `<span class="badge badge-secondary"><i class="fa-solid fa-wifi-slash"></i> Offline Local</span>`;
        else statusBadge = `<span class="badge badge-secondary">${cl.status}</span>`;

        let actionBtn = '';
        if (cl.status === 'Pending Escrow') {
            // Funds locked in escrow, awaiting delivery confirmation
            actionBtn = `
                <div style="display:flex; gap:6px; flex-wrap:wrap;">
                    <button class="btn btn-secondary btn-sm track-gps-btn" data-id="${cl.id}"><i class="fa-solid fa-route"></i> Track GPS</button>
                    <button class="btn btn-primary btn-sm confirm-release-btn" data-id="${cl.id}"><i class="fa-solid fa-circle-check"></i> Release Escrow</button>
                </div>`;
        } else if (cl.status === 'Direct Market') {
            actionBtn = `<button class="btn btn-secondary btn-sm start-auction-btn" data-id="${cl.id}"><i class="fa-solid fa-gavel"></i> Put to Auction</button>`;
        } else if (cl.status === 'Offline Cached') {
            actionBtn = `<span class="text-muted">Awaiting connection</span>`;
        } else {
            actionBtn = `<span class="text-muted">-</span>`;
        }

        let priceCol = '';
        if (cl.status === 'Auction Active') {
            const auction = state.auctions[cl.id] || { currentBid: cl.priceExpectation };
            priceCol = `KSh ${auction.currentBid}/kg<br><small class="text-muted">Bids open</small>`;
        } else if (cl.status === 'Completed' || cl.status === 'Pending Escrow') {
            priceCol = `KSh ${cl.salePrice}/kg<br><small class="text-emerald">Total: KSh ${(cl.salePrice * (cl.verifiedWeight || cl.weight)).toLocaleString()}</small>`;
        } else {
            priceCol = `KSh ${cl.priceExpectation}/kg`;
        }

        tr.innerHTML = `
            <td><strong>${cl.id || 'Pending'}</strong><br><small class="text-muted">${dateStr}</small></td>
            <td>${cl.species}</td>
            <td>${cl.verifiedWeight > 0 ? cl.verifiedWeight + ' kg' : cl.weight + ' kg (Est.)'}</td>
            <td>${cl.condition}</td>
            <td>${statusBadge}</td>
            <td>${priceCol}</td>
            <td>${actionBtn}</td>
        `;

        tableBody.appendChild(tr);
    });

    // Bind dynamic actions
    document.querySelectorAll(".track-gps-btn").forEach(btn => {
        btn.addEventListener("click", (e) => {
            const listingId = e.currentTarget.dataset.id;
            const trip = (state.deliveries || []).find(t => t.listingId === listingId);
            if (trip) state.selectedTripId = trip.id;
            const trackTab = (roleViews[state.currentUser.role] || []).find(t => t.id === "tracking");
            if (trackTab) navigateToTab(trackTab);
        });
    });

    document.querySelectorAll(".confirm-release-btn").forEach(btn => {
        btn.addEventListener("click", async (e) => {
            const id = e.currentTarget.dataset.id;
            const res = await fetch(`${API_URL}/escrow-release`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ listingId: id })
            });
            const ans = await res.json();
            if (ans.success) {
                alert(ans.message || "Escrow release confirmed! Funds deposited into your mobile wallet.");
                pollServerState();
            } else {
                alert(ans.message || "Could not release escrow.");
            }
        });
    });

    document.querySelectorAll(".start-auction-btn").forEach(btn => {
        btn.addEventListener("click", async (e) => {
            const id = e.currentTarget.dataset.id;
            const price = prompt("Enter starting bid rate per kg (KSh):", "350");
            if (price) {
                const res = await fetch(`${API_URL}/start-auction`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ listingId: id, startPrice: parseFloat(price), durationSec: 180 })
                });
                const ans = await res.json();
                if (ans.success) {
                    alert("Auction launched! 38-Minute bidding window is active.");
                    pollServerState();
                }
            }
        });
    });
}

// --- CATCH WIZARD FLOW CONTROL ---
function launchWizard() {
    state.wizardStep = 1;
    state.wizardData = {
        species: 'Tilapia',
        weight: parseFloat(document.getElementById("wizard-weight").value) || 50,
        condition: 'Fresh',
        landingLocation: document.getElementById("wizard-location").value || 'Dunga Beach',
        urgency: 'High',
        priceExpectation: parseFloat(document.getElementById("wizard-price").value) || 350,
        isPrelanding: true
    };
    
    // Set active visual cards
    document.querySelectorAll(".species-card").forEach(c => {
        c.classList.toggle("active", c.dataset.species === state.wizardData.species);
    });
    document.querySelectorAll(".condition-card").forEach(c => {
        c.classList.toggle("active", c.dataset.condition === state.wizardData.condition);
    });
    document.querySelectorAll(".urgency-card").forEach(c => {
        c.classList.toggle("active", c.dataset.urgency === state.wizardData.urgency);
    });

    updateWizardStepPane();
    showView("view-fisher-wizard");
}

function updateWizardStepPane() {
    document.querySelectorAll(".wizard-step-pane").forEach(pane => {
        pane.classList.toggle("active", parseInt(pane.dataset.step) === state.wizardStep);
    });

    document.querySelectorAll(".step-indicator").forEach(ind => {
        const stepNum = parseInt(ind.dataset.step);
        ind.className = "step-indicator";
        if (stepNum === state.wizardStep) ind.classList.add("active");
        else if (stepNum < state.wizardStep) ind.classList.add("completed");
    });

    document.getElementById("wizard-prev-btn").disabled = (state.wizardStep === 1);
    
    const nextBtn = document.getElementById("wizard-next-btn");
    if (state.wizardStep === 6) {
        nextBtn.innerHTML = `Finish & List Catch <i class="fa-solid fa-check"></i>`;
    } else {
        nextBtn.innerHTML = `Next <i class="fa-solid fa-arrow-right"></i>`;
    }
}

function prevWizardStep() {
    if (state.wizardStep > 1) {
        state.wizardStep--;
        updateWizardStepPane();
    }
}

function nextWizardStep() {
    if (state.wizardStep < 6) {
        // Validation on step values
        if (state.wizardStep === 2) {
            const w = parseFloat(document.getElementById("wizard-weight").value);
            if (!w || w <= 0) {
                alert("Please enter a valid weight in kilograms.");
                return;
            }
            state.wizardData.weight = w;
        }
        
        state.wizardStep++;
        updateWizardStepPane();
        
        if (state.wizardStep === 6) {
            updateWizardSuggestedPrice();
        }
    } else {
        submitWizardCatchListing();
    }
}

function updateWizardSuggestedPrice() {
    // Extract price recommendations from SFPI
    const spec = state.wizardData.species;
    const loc = state.wizardData.landingLocation;
    let price = 350.0;
    if (state.sfpi[spec] && state.sfpi[spec][loc]) {
        price = state.sfpi[spec][loc];
    }
    document.getElementById("wizard-sfpi-suggestion").textContent = `KSh ${price.toFixed(2)} / kg`;
    document.getElementById("wizard-price").value = price;
    state.wizardData.priceExpectation = price;
    updateWizardEarnings();
}

function updateWizardEarnings() {
    const w = parseFloat(document.getElementById("wizard-weight").value) || 0;
    const p = parseFloat(document.getElementById("wizard-price").value) || 0;
    const total = w * p;
    document.getElementById("wizard-est-earnings").textContent = `Est. Total Value: KSh ${total.toLocaleString('en-KE', { minimumFractionDigits: 2 })}`;
}

async function submitWizardCatchListing() {
    const weight = parseFloat(document.getElementById("wizard-weight").value);
    const price = parseFloat(document.getElementById("wizard-price").value);
    const isPrelanding = document.getElementById("wizard-is-prelanding").checked;

    state.wizardData.weight = weight;
    state.wizardData.priceExpectation = price;
    state.wizardData.landingLocation = document.getElementById("wizard-location").value;
    state.wizardData.status = isPrelanding ? "Pending Verification" : "Pending Verification";

    const payload = {
        fisherId: state.currentUser.username,
        species: state.wizardData.species,
        weight: state.wizardData.weight,
        condition: state.wizardData.condition,
        landingLocation: state.wizardData.landingLocation,
        urgency: state.wizardData.urgency,
        priceExpectation: state.wizardData.priceExpectation,
        status: state.wizardData.status
    };

    if (!state.networkOnline) {
        // Offline Cache Mechanism
        payload.id = "OFF-" + String(state.offlineCache.length + 1).padStart(3, '0');
        payload.status = "Offline Cached";
        payload.timestamp = Date.now();
        payload.verifiedWeight = 0.0;
        
        state.offlineCache.push(payload);
        localStorage.setItem('samakilink_offline_cache', JSON.stringify(state.offlineCache));
        alert("WiFi connectivity lost. Listing saved locally in IndexedDB cache!");
        exitWizard();
        return;
    }

    try {
        const response = await fetch(`${API_URL}/create-listing`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const ans = await response.json();
        if (ans.success) {
            alert(`Catch listing ${ans.listing.id} broadcast successfully to Lake Victoria Buyers board!`);
            exitWizard();
            pollServerState();
        }
    } catch (e) {
        console.error("Listing upload failed:", e);
        alert("Upload error. Saving to local offline cache.");
    }
}

function exitWizard() {
    showView("view-fisher-dashboard");
}

// Sync Offline Cache
async function syncOfflineListings() {
    if (state.offlineCache.length === 0) return;
    
    try {
        const response = await fetch(`${API_URL}/offline-sync`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(state.offlineCache)
        });
        const ans = await response.json();
        if (ans.success) {
            alert(`Auto-synchronization complete: Uploaded ${state.offlineCache.length} catches logged while offline!`);
            state.offlineCache = [];
            localStorage.removeItem('samakilink_offline_cache');
            pollServerState();
        }
    } catch (e) {
        console.error("Sync failed:", e);
    }
}

function updateOfflineStats() {
    const cacheCount = document.getElementById("offline-cache-count");
    if (cacheCount) {
        cacheCount.textContent = state.offlineCache.length;
    }
}

// Helper mock formats
const String = {
    format: (pattern, value) => {
        let valStr = String(value);
        if (pattern.includes("03d")) return valStr.padStart(3, '0');
        if (pattern.includes("06d")) return valStr.padStart(6, '0');
        return valStr;
    }
};

// --- FAIR OFFER DECISION MAKER ENGINE ---
function calculateDecisionMargins() {
    const species = document.getElementById("helper-species").value;
    const weight = parseFloat(document.getElementById("helper-weight").value) || 0;
    const traderOfferPerKg = parseFloat(document.getElementById("helper-offered-rate").value) || 0;

    const resultCard = document.getElementById("decision-result-card");
    if (!resultCard || weight <= 0 || traderOfferPerKg <= 0) return;

    // Fetch SFPI platform rate
    const loc = state.currentUser.location || "Dunga Beach";
    let platformAverageRate = 350.0;
    if (state.sfpi[species] && state.sfpi[species][loc]) {
        platformAverageRate = state.sfpi[species][loc];
    }

    // Platform Deductions Calculation (0.5% Owner Commission; 0% on 1st Trade)
    const transportCost = 450.0; // Bolt/Uber rider dispatch rate
    const storageCost = 300.0; // flat 1 day cold room hub fee
    const isFirstFree = state.currentUser && state.currentUser.firstTradeFree;
    const commRate = isFirstFree ? 0.0 : 0.005; // 0.5% owner commission
    const commLabel = isFirstFree ? "0% (First Trade FREE)" : "0.5% Owner Commission";
    const commission = (platformAverageRate * weight) * commRate;

    const platformGross = platformAverageRate * weight;
    const platformNet = platformGross - transportCost - storageCost - commission;
    const traderTotal = traderOfferPerKg * weight;
    const profitDiff = platformNet - traderTotal;

    let decisionHtml = '';
    if (profitDiff > 0) {
        decisionHtml = `
            <div class="decision-result-header">
                <span class="decision-badge sell-platform"><i class="fa-solid fa-circle-check"></i> Sell on Platform</span>
                <h3 class="margin-top-lg">Platform Sales generate more earnings!</h3>
            </div>
            
            <div class="comparison-table">
                <div class="comparison-row">
                    <span>Platform Selling Price (${species})</span>
                    <strong>KSh ${platformAverageRate.toFixed(2)}/kg</strong>
                </div>
                <div class="comparison-row">
                    <span>Gross Proceeds (${weight} kg)</span>
                    <span>KSh ${platformGross.toLocaleString()}</span>
                </div>
                <div class="comparison-row text-red">
                    <span>Less: Rider Delivery Fee</span>
                    <span>- KSh ${transportCost.toFixed(2)}</span>
                </div>
                <div class="comparison-row text-red">
                    <span>Less: Cold Hub Storage</span>
                    <span>- KSh ${storageCost.toFixed(2)}</span>
                </div>
                <div class="comparison-row text-red">
                    <span>Less: ${commLabel}</span>
                    <span>- KSh ${commission.toFixed(2)}</span>
                </div>
                <div class="comparison-row total-row text-emerald">
                    <span>Estimated Net Proceeds</span>
                    <strong>KSh ${platformNet.toLocaleString(undefined, {minimumFractionDigits: 2})}</strong>
                </div>
                <div class="comparison-row">
                    <span>Beach Trader Cash Offer</span>
                    <span>KSh ${traderTotal.toLocaleString()} (KSh ${traderOfferPerKg}/kg)</span>
                </div>
            </div>

            <div class="profit-diff-callout text-emerald">
                Earn KSh ${profitDiff.toLocaleString(undefined, {maximumFractionDigits: 0})} MORE by selling on SamakiLink!
            </div>
        `;
    } else {
        decisionHtml = `
            <div class="decision-result-header">
                <span class="decision-badge sell-trader"><i class="fa-solid fa-hand-holding-dollar"></i> Accept Trader Cash</span>
                <h3 class="margin-top-lg">Take the beach cash offer!</h3>
            </div>
            
            <div class="comparison-table">
                <div class="comparison-row">
                    <span>Beach Trader Cash Offer</span>
                    <strong>KSh ${traderOfferPerKg.toFixed(2)}/kg</strong>
                </div>
                <div class="comparison-row total-row text-gold">
                    <span>Cash Total (Immediate)</span>
                    <strong>KSh ${traderTotal.toLocaleString(undefined, {minimumFractionDigits: 2})}</strong>
                </div>
                <div class="comparison-row">
                    <span>Platform Est. Price</span>
                    <span>KSh ${platformAverageRate.toFixed(2)}/kg</span>
                </div>
                <div class="comparison-row text-red">
                    <span>Less: Platform Fees (${commLabel})</span>
                    <span>- KSh ${(transportCost + storageCost + commission).toLocaleString()}</span>
                </div>
                <div class="comparison-row total-row">
                    <span>Platform Net Proceeds</span>
                    <span>KSh ${platformNet.toLocaleString(undefined, {minimumFractionDigits: 2})}</span>
                </div>
            </div>

            <div class="profit-diff-callout text-gold">
                Accepting cash yields KSh ${Math.abs(profitDiff).toLocaleString(undefined, {maximumFractionDigits: 0})} more (due to low weight overhead fees).
            </div>
        `;
    }

    resultCard.innerHTML = decisionHtml;
}

// --- BMU INSPECTOR CONTROLLER ---
function renderBMUInspector() {
    const tableBody = document.querySelector("#bmu-pending-table tbody");
    if (!tableBody) return;
    tableBody.innerHTML = "";

    const pendings = state.listings.filter(cl => cl.status === 'Pending Verification' && cl.landingLocation === state.currentUser.location);
    if (pendings.length === 0) {
        tableBody.innerHTML = `<tr><td colspan="6" class="text-center">No catch lots currently awaiting physical inspection.</td></tr>`;
        return;
    }

    pendings.forEach(cl => {
        const tr = document.createElement("tr");
        const dateStr = new Date(cl.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
        
        tr.innerHTML = `
            <td><strong>${cl.id}</strong></td>
            <td>${cl.fisherId}</td>
            <td>${cl.species}</td>
            <td>${cl.weight} kg (Est.)</td>
            <td>${dateStr}</td>
            <td><button class="btn btn-primary btn-sm inspect-btn" data-id="${cl.id}"><i class="fa-solid fa-microscope"></i> Inspect & Sign</button></td>
        `;
        tableBody.appendChild(tr);
    });

    document.querySelectorAll(".inspect-btn").forEach(btn => {
        btn.addEventListener("click", (e) => {
            const id = e.currentTarget.dataset.id;
            const cl = state.listings.find(item => item.id === id);
            if (cl) {
                document.getElementById("bmu-audit-listing-id").value = cl.id;
                document.getElementById("bmu-verified-weight").value = cl.weight;
                document.getElementById("bmu-listing-snippet").innerHTML = `
                    <div><strong>Listing ID:</strong> ${cl.id}</div>
                    <div><strong>Fisher ID:</strong> ${cl.fisherId}</div>
                    <div><strong>Species:</strong> ${cl.species}</div>
                    <div><strong>Declared Weight:</strong> ${cl.weight} kg</div>
                    <div><strong>Stated Price:</strong> KSh ${cl.priceExpectation}/kg</div>
                `;
                document.getElementById("bmu-audit-modal").classList.add("active");
            }
        });
    });
}

async function submitBMUVerification(e) {
    e.preventDefault();
    const id = document.getElementById("bmu-audit-listing-id").value;
    const vWeight = parseFloat(document.getElementById("bmu-verified-weight").value);
    const score = parseInt(document.getElementById("bmu-quality-score").value);

    const res = await fetch(`${API_URL}/verify-listing`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            listingId: id,
            verifiedWeight: vWeight,
            qualityScore: score,
            bmuValidator: state.currentUser.username
        })
    });
    
    const ans = await res.json();
    if (ans.success) {
        alert(`Catch lot ${id} successfully verified. Quality Grade: ${score}/10. Released to marketplace.`);
        document.getElementById("bmu-audit-modal").classList.remove("active");
        pollServerState();
    }
}

// --- COOPERATIVE AGGREGATION SYSTEM ---
function renderCooperativeAggregator() {
    const listBody = document.getElementById("coop-pools-list");
    const tableBody = document.querySelector("#coop-available-table tbody");
    if (!listBody || !tableBody) return;

    // Render current aggregated pools
    listBody.innerHTML = "";
    if (state.pools.length === 0) {
        listBody.innerHTML = `<div class="empty-state">No bulk aggregation pools created.</div>`;
    } else {
        state.pools.forEach(pool => {
            const div = document.createElement("div");
            div.className = "pool-card";
            div.innerHTML = `
                <div class="pool-card-header">
                    <span>${pool.name}</span>
                    <span class="badge badge-success">${pool.status}</span>
                </div>
                <div class="pool-details-list">
                    <div><strong>Pool ID:</strong> ${pool.id}</div>
                    <div><strong>Included Catches:</strong> ${pool.listings.join(", ")}</div>
                    <div><strong>Status:</strong> Awaiting Institutional Offtaker bidding</div>
                </div>
            `;
            listBody.appendChild(div);
        });
    }

    // Render individual catches ready to pool
    tableBody.innerHTML = "";
    const poolables = state.listings.filter(cl => cl.status === 'Direct Market' && cl.landingLocation === state.currentUser.location);
    if (poolables.length === 0) {
        tableBody.innerHTML = `<tr><td colspan="5" class="text-center">No individual catches available for pooling at your site.</td></tr>`;
        return;
    }

    poolables.forEach(cl => {
        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td><input type="checkbox" class="pool-select-chk" value="${cl.id}"></td>
            <td><strong>${cl.id}</strong></td>
            <td>${cl.fisherId}</td>
            <td>${cl.species}</td>
            <td>${cl.verifiedWeight || cl.weight} kg</td>
        `;
        tableBody.appendChild(tr);
    });
}

async function submitCoopAggregation() {
    const selectedIds = [];
    document.querySelectorAll(".pool-select-chk:checked").forEach(chk => {
        selectedIds.push(chk.value);
    });

    if (selectedIds.length === 0) {
        alert("Please select at least one catch to pool.");
        return;
    }

    const name = prompt("Enter a name for this Bulk Supply Pool:", "Tilapia Bulk Order 500kg");
    if (name) {
        const res = await fetch(`${API_URL}/aggregate-listings`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                coopId: state.currentUser.username,
                name: name,
                listingIds: selectedIds
            })
        });
        const ans = await res.json();
        if (ans.success) {
            alert(`Catches aggregated successfully! Combined into ${ans.pool.id}`);
            pollServerState();
        }
    }
}

// --- MARKETPLACE & LIVE SPEED AUCTIONS ---
function renderMarketplace() {
    updateLiveAuctionsGrid();

    // Render Direct Listings
    const tableBody = document.querySelector("#market-direct-table tbody");
    if (!tableBody) return;
    tableBody.innerHTML = "";

    const directs = state.listings.filter(cl => cl.status === 'Direct Market');
    if (directs.length === 0) {
        tableBody.innerHTML = `<tr><td colspan="9" class="text-center">No catches listed for direct sale.</td></tr>`;
        return;
    }

    directs.forEach(cl => {
        const tr = document.createElement("tr");
        const weight = cl.verifiedWeight || cl.weight;
        const total = weight * cl.priceExpectation;

        tr.innerHTML = `
            <td><strong>${cl.id}</strong></td>
            <td>${cl.species}</td>
            <td>${weight} kg</td>
            <td>${cl.condition}</td>
            <td>${cl.landingLocation}</td>
            <td>${cl.qualityScore}/10</td>
            <td>KSh ${cl.priceExpectation}/kg</td>
            <td><strong>KSh ${total.toLocaleString()}</strong></td>
            <td><button class="btn btn-primary btn-sm buy-now-btn" data-id="${cl.id}"><i class="fa-solid fa-route"></i> Order & Track</button></td>
        `;
        tableBody.appendChild(tr);
    });

    document.querySelectorAll(".buy-now-btn").forEach(btn => {
        btn.addEventListener("click", (e) => {
            const id = e.currentTarget.dataset.id;
            openOrderAgreementModal(id);
        });
    });
}

function openOrderAgreementModal(listingId) {
    const cl = state.listings.find(item => item.id === listingId);
    if (!cl) return;
    const availWeight = cl.verifiedWeight > 0 ? cl.verifiedWeight : cl.weight;
    const unitPrice = cl.salePrice > 0 ? cl.salePrice : cl.priceExpectation;

    document.getElementById("order-listing-id").value = cl.id;
    document.getElementById("order-unit-price").value = unitPrice;
    document.getElementById("order-max-qty").value = availWeight;

    const qtyInput = document.getElementById("order-exact-qty");
    qtyInput.max = availWeight;
    qtyInput.value = Math.min(availWeight, 50);

    document.getElementById("order-listing-snippet").innerHTML = `
        <div><strong>Lot ID:</strong> ${cl.id} (${cl.species})</div>
        <div><strong>Pickup Corner:</strong> ${cl.landingLocation}</div>
        <div><strong>Available Stock:</strong> ${availWeight} kg</div>
        <div><strong>Agreed Rate:</strong> KSh ${unitPrice}/kg</div>
    `;

    updateOrderAgreementSummary();
    document.getElementById("order-agreement-modal").classList.add("active");
}

function updateOrderAgreementSummary() {
    const qty = parseFloat(document.getElementById("order-exact-qty").value) || 0;
    const unitPrice = parseFloat(document.getElementById("order-unit-price").value) || 0;
    const riderSel = document.getElementById("order-rider-select");
    const deliveryFee = parseFloat(riderSel.options[riderSel.selectedIndex]?.dataset.fee) || 450;

    const fishCost = qty * unitPrice;
    const isFirstFree = state.currentUser && state.currentUser.firstTradeFree;
    const commAmt = isFirstFree ? 0 : Math.round((fishCost * 0.005) * 100) / 100;
    const escrowLock = fishCost + deliveryFee;

    document.getElementById("order-sum-qty").textContent = qty.toFixed(1);
    document.getElementById("order-sum-fish").textContent = "KSh " + fishCost.toLocaleString('en-KE', { minimumFractionDigits: 2 });
    document.getElementById("order-sum-delivery").textContent = "KSh " + deliveryFee.toLocaleString('en-KE', { minimumFractionDigits: 2 });
    document.getElementById("order-comm-label").textContent = isFirstFree ? "0% FREE 1st Trade" : "0.5%";
    document.getElementById("order-sum-comm").textContent = isFirstFree ? "KSh 0.00 (FREE)" : "KSh " + commAmt.toLocaleString('en-KE', { minimumFractionDigits: 2 });
    document.getElementById("order-sum-total").textContent = "KSh " + escrowLock.toLocaleString('en-KE', { minimumFractionDigits: 2 });
}

async function submitOrderAgreement(e) {
    e.preventDefault();
    const listingId = document.getElementById("order-listing-id").value;
    const maxQty = parseFloat(document.getElementById("order-max-qty").value) || 0;
    const qty = parseFloat(document.getElementById("order-exact-qty").value) || 0;

    if (qty <= 0 || qty > maxQty + 0.001) {
        alert(`Please enter an exact quantity between 0.5 kg and ${maxQty} kg.`);
        return;
    }

    const destSel = document.getElementById("order-dest-select");
    const destName = destSel.value;
    const destLat = parseFloat(document.getElementById("order-dest-lat").value);
    const destLng = parseFloat(document.getElementById("order-dest-lng").value);
    const riderSel = document.getElementById("order-rider-select");
    const riderId = riderSel.value;
    const deliveryFee = parseFloat(riderSel.options[riderSel.selectedIndex]?.dataset.fee) || 450;

    const res = await fetch(`${API_URL}/escrow-deposit`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            listingId,
            buyerId: state.currentUser.username,
            quantityKg: qty,
            destName,
            destLat,
            destLng,
            deliveryFee,
            riderId
        })
    });
    const ans = await res.json();
    if (!ans.success) {
        alert(ans.message || "Failed to place escrow order.");
        return;
    }

    document.getElementById("order-agreement-modal").classList.remove("active");
    alert(ans.message);
    if (ans.trip) {
        state.selectedTripId = ans.trip.id;
    }
    await pollServerState();
    // Navigate directly to Live GPS Tracking view (Bolt/Uber experience)
    const tabs = roleViews[state.currentUser.role] || [];
    const trackTab = tabs.find(t => t.id === "tracking");
    if (trackTab) {
        navigateToTab(trackTab);
    } else {
        renderMarketplace();
    }
}

function updateLiveAuctionsGrid() {
    const grid = document.getElementById("market-auctions-grid");
    if (!grid) return;
    grid.innerHTML = "";

    const activeAucs = Object.values(state.auctions).filter(a => a.active);
    if (activeAucs.length === 0) {
        grid.innerHTML = `<div class="empty-state w-full text-center card"><i class="fa-solid fa-gavel"></i><h3>No Active Auctions</h3><p>Catches will appear here once sellers list them for bidding.</p></div>`;
        return;
    }

    activeAucs.forEach(auc => {
        const cl = state.listings.find(item => item.id === auc.listingId) || {};
        const card = document.createElement("div");
        card.className = "auction-card";

        const timeLeft = Math.max(0, Math.round((auc.endTimeMillis - Date.now()) / 1000));
        const minStr = Math.floor(timeLeft / 60);
        const secStr = String(timeLeft % 60).padStart(2, '0');

        card.innerHTML = `
            <div class="auction-timer"><i class="fa-solid fa-stopwatch"></i> ${minStr}:${secStr}</div>
            <div class="auction-species">${cl.species}</div>
            <div class="auction-meta">Lot ID: ${auc.listingId} | Weight: ${cl.verifiedWeight || cl.weight} kg | Grade: ${cl.qualityScore || 8}/10</div>
            <div class="bid-info-block">
                <div>
                    <div class="bid-label">Current Bid</div>
                    <div class="bid-amount">KSh ${auc.currentBid}/kg</div>
                </div>
                <div class="text-right">
                    <div class="bid-label">Leading Bidder</div>
                    <div class="bidder-tag">${auc.currentBidder === state.currentUser.username ? 'You (Leading)' : auc.currentBidder}</div>
                </div>
            </div>
            <div class="bid-actions-input">
                <input type="number" class="bid-amt-input" id="bid-input-${auc.listingId}" value="${Math.round(auc.currentBid + 10)}" min="${auc.currentBid + 1}">
                <button class="btn btn-primary btn-sm place-bid-btn" data-id="${auc.listingId}">Place Bid</button>
            </div>
        `;
        grid.appendChild(card);
    });

    document.querySelectorAll(".place-bid-btn").forEach(btn => {
        btn.addEventListener("click", async (e) => {
            const id = e.currentTarget.dataset.id;
            const amt = parseFloat(document.getElementById(`bid-input-${id}`).value);
            
            const res = await fetch(`${API_URL}/place-bid`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ listingId: id, buyerId: state.currentUser.username, amount: amt })
            });
            const ans = await res.json();
            if (ans.success) {
                pollServerState();
            } else {
                alert(ans.message);
            }
        });
    });
}

// --- LIVE BOLT / UBER GPS TRACKING & ESCROW VERIFICATION ---
function renderLiveTracking() {
    const strip = document.getElementById("trip-selector-strip");
    const emptyEl = document.getElementById("tracking-empty-state");
    const detailsEl = document.getElementById("tracking-trip-details");
    if (!strip) return;

    const myRole = state.currentUser ? state.currentUser.role : "";
    const me = state.currentUser ? state.currentUser.username : "";

    // Show trips involving the user (or all trips for Admin/Rider/Coop)
    let visibleTrips = state.deliveries || [];
    if (myRole === "Fisher") {
        const own = visibleTrips.filter(t => t.sellerId === me);
        if (own.length > 0) visibleTrips = own;
    } else if (myRole.includes("Buyer") || myRole.includes("Restaurant") || myRole.includes("Processor") || myRole.includes("Supermarket")) {
        const own = visibleTrips.filter(t => t.buyerId === me);
        if (own.length > 0) visibleTrips = own;
    }

    strip.innerHTML = "";
    if (visibleTrips.length === 0) {
        if (emptyEl) emptyEl.classList.remove("hidden");
        if (detailsEl) detailsEl.classList.add("hidden");
        return;
    }

    if (emptyEl) emptyEl.classList.add("hidden");
    if (detailsEl) detailsEl.classList.remove("hidden");

    if (!state.selectedTripId || !visibleTrips.some(t => t.id === state.selectedTripId)) {
        const activeFirst = visibleTrips.find(t => t.status !== "Confirmed & Paid") || visibleTrips[0];
        state.selectedTripId = activeFirst.id;
    }

    visibleTrips.forEach(t => {
        const pill = document.createElement("button");
        pill.type = "button";
        pill.className = `trip-pill ${t.id === state.selectedTripId ? 'active' : ''}`;
        pill.innerHTML = `<i class="fa-solid fa-motorcycle"></i> ${t.id}: ${t.species} (${t.agreedQuantityKg}kg) <span class="badge ${t.status === 'Confirmed & Paid' ? 'badge-success' : 'badge-active'}">${t.status}</span>`;
        pill.addEventListener("click", () => {
            state.selectedTripId = t.id;
            renderLiveTracking();
        });
        strip.appendChild(pill);
    });

    const trip = visibleTrips.find(t => t.id === state.selectedTripId);
    if (!trip) return;

    // Telemetry header
    document.getElementById("gps-origin-name").textContent = trip.originName;
    document.getElementById("gps-dest-name").textContent = trip.destName;
    document.getElementById("gps-eta-text").textContent = trip.status === "Confirmed & Paid" ? "Delivered" : `${trip.speedKmh.toFixed(0)} km/h • ${trip.etaMinutes} min`;
    document.getElementById("gps-progress-text").textContent = `${Math.round(trip.progress * 100)}%`;

    const badge = document.getElementById("gps-trip-status-badge");
    badge.textContent = trip.status;
    badge.className = `badge ${trip.status === 'Confirmed & Paid' ? 'badge-success' : (trip.status === 'Quantity Disputed' ? 'badge-pending' : 'badge-active')}`;

    const gmapUrl = `https://www.google.com/maps/dir/?api=1&origin=${trip.originLat},${trip.originLng}&destination=${trip.destLat},${trip.destLng}&travelmode=driving`;
    const gmapLink = document.getElementById("open-google-maps-link");
    if (gmapLink) gmapLink.href = gmapUrl;

    // Escrow & Agreement details
    const totalLocked = trip.fishEscrowAmount + trip.deliveryFee;
    document.getElementById("tracking-escrow-amount").textContent = "KSh " + totalLocked.toLocaleString('en-KE', { minimumFractionDigits: 2 });
    const escrowBox = document.getElementById("tracking-escrow-box");
    const escrowMeta = document.getElementById("tracking-escrow-meta");
    if (trip.status === "Confirmed & Paid") {
        escrowBox.classList.add("released");
        escrowMeta.textContent = `ESCROW RELEASED • Owner 0.5% Commission Paid: KSh ${trip.totalCommissionPaid.toFixed(2)}`;
    } else {
        escrowBox.classList.remove("released");
        escrowMeta.textContent = `Escrow ID: ${trip.escrowTxId} (Fish: KSh ${trip.fishEscrowAmount.toLocaleString()} + Rider: KSh ${trip.deliveryFee}) • 0.5% Owner Comm (0% on 1st Trade)`;
    }

    document.getElementById("trk-ids").textContent = `${trip.id} / ${trip.listingId}`;
    document.getElementById("trk-species").textContent = `${trip.species} (@ KSh ${trip.unitPrice}/kg)`;
    document.getElementById("trk-agreed-qty").textContent = `${trip.agreedQuantityKg.toFixed(2)} kg`;
    document.getElementById("trk-seller").textContent = `${trip.sellerId} (${trip.originName})`;
    document.getElementById("trk-buyer").textContent = `${trip.buyerId} (${trip.destName})`;
    document.getElementById("trk-rider").textContent = trip.riderId;
    document.getElementById("trk-coords").textContent = `${trip.currentLat.toFixed(4)}, ${trip.currentLng.toFixed(4)}`;

    // Agreement pills
    const bPill = document.getElementById("agree-buyer-pill");
    const sPill = document.getElementById("agree-seller-pill");
    const rPill = document.getElementById("agree-rider-pill");
    bPill.className = `agree-pill ${trip.buyerAgreed ? 'done' : ''}`;
    sPill.className = `agree-pill ${trip.sellerAgreed ? 'done' : ''}`;
    rPill.className = `agree-pill ${trip.riderAccepted ? 'done' : ''}`;

    // Role-specific action buttons
    const sellerAgreeBtn = document.getElementById("btn-seller-agree");
    const riderAcceptBtn = document.getElementById("btn-rider-accept");
    const riderStartBtn = document.getElementById("btn-rider-start");
    const qtyBox = document.getElementById("qty-verify-box");
    const deliveredInput = document.getElementById("confirm-delivered-qty");
    const disputeEl = document.getElementById("qty-dispute-alert");

    const isDone = trip.status === "Confirmed & Paid";
    sellerAgreeBtn.classList.toggle("hidden", isDone || trip.sellerAgreed);
    riderAcceptBtn.classList.toggle("hidden", isDone || trip.riderAccepted);
    riderStartBtn.classList.toggle("hidden", isDone || trip.status === "In Transit" || trip.status === "Arrived at Destination");
    qtyBox.classList.toggle("hidden", isDone);

    if (!deliveredInput.value || deliveredInput.dataset.tripId !== trip.id) {
        deliveredInput.value = trip.agreedQuantityKg;
        deliveredInput.dataset.tripId = trip.id;
    }

    if (trip.disputeNote) {
        disputeEl.textContent = trip.disputeNote;
        disputeEl.classList.remove("hidden");
    } else {
        disputeEl.classList.add("hidden");
    }

    // Update Google Map / Leaflet or Offline Fallback Radar
    initOrUpdateGpsMap(trip);
}

function getTileUrlForKey(key) {
    if (key === "google_hybrid") return "https://mt1.google.com/vt/lyrs=y&x={x}&y={y}&z={z}";
    if (key === "osm") return "https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png";
    return "https://mt1.google.com/vt/lyrs=m&x={x}&y={y}&z={z}";
}

function applyMapTileLayer() {
    if (!state.mapInstance || typeof L === "undefined") return;
    if (state.mapTileLayer) {
        state.mapInstance.removeLayer(state.mapTileLayer);
    }
    state.mapTileLayer = L.tileLayer(getTileUrlForKey(state.currentMapLayerKey), {
        maxZoom: 19,
        attribution: "GPS Live Tracker"
    }).addTo(state.mapInstance);
}

function initOrUpdateGpsMap(trip) {
    const mapDiv = document.getElementById("gps-google-map");
    const fallbackCanvas = document.getElementById("gps-fallback-canvas");
    if (!mapDiv || !fallbackCanvas) return;

    if (typeof L === "undefined" || !state.networkOnline) {
        mapDiv.classList.add("hidden");
        fallbackCanvas.classList.remove("hidden");
        drawFallbackRadar(fallbackCanvas, trip);
        return;
    }

    mapDiv.classList.remove("hidden");
    fallbackCanvas.classList.add("hidden");

    const originPt = [trip.originLat, trip.originLng];
    const destPt = [trip.destLat, trip.destLng];
    const currPt = [trip.currentLat, trip.currentLng];

    if (!state.mapInstance) {
        state.mapInstance = L.map("gps-google-map", { zoomControl: true }).setView(currPt, 12);
        applyMapTileLayer();
    }

    // Origin Marker
    const originIcon = L.divIcon({
        className: 'custom-gps-pin',
        html: `<div class="gps-pin origin"><i class="fa-solid fa-fish"></i></div>`,
        iconSize: [32, 32],
        iconAnchor: [16, 16]
    });
    const destIcon = L.divIcon({
        className: 'custom-gps-pin',
        html: `<div class="gps-pin dest"><i class="fa-solid fa-flag-checkered"></i></div>`,
        iconSize: [32, 32],
        iconAnchor: [16, 16]
    });
    const riderIcon = L.divIcon({
        className: 'custom-gps-pin',
        html: `<div class="gps-pin rider"><i class="fa-solid fa-motorcycle"></i></div>`,
        iconSize: [36, 36],
        iconAnchor: [18, 18]
    });

    if (!state.mapMarkers.origin) {
        state.mapMarkers.origin = L.marker(originPt, { icon: originIcon }).addTo(state.mapInstance);
        state.mapMarkers.dest = L.marker(destPt, { icon: destIcon }).addTo(state.mapInstance);
        state.mapMarkers.rider = L.marker(currPt, { icon: riderIcon }).addTo(state.mapInstance);
    } else {
        state.mapMarkers.origin.setLatLng(originPt);
        state.mapMarkers.dest.setLatLng(destPt);
        state.mapMarkers.rider.setLatLng(currPt);
    }

    state.mapMarkers.origin.bindPopup(`<strong>Pickup Corner:</strong> ${trip.originName}<br>${trip.species} (${trip.agreedQuantityKg} kg)`);
    state.mapMarkers.dest.bindPopup(`<strong>Customer Dropoff:</strong> ${trip.destName}<br>Buyer: ${trip.buyerId}`);
    state.mapMarkers.rider.bindPopup(`<strong>Rider: ${trip.riderId}</strong><br>Status: ${trip.status}<br>ETA: ${trip.etaMinutes} min`);

    if (state.mapRouteLine) state.mapInstance.removeLayer(state.mapRouteLine);
    if (state.mapCoveredLine) state.mapInstance.removeLayer(state.mapCoveredLine);

    state.mapRouteLine = L.polyline([originPt, destPt], { color: '#3b82f6', weight: 4, dashArray: '8, 8', opacity: 0.7 }).addTo(state.mapInstance);
    state.mapCoveredLine = L.polyline([originPt, currPt], { color: '#10b981', weight: 5, opacity: 0.95 }).addTo(state.mapInstance);

    if (state.mapMarkers.lastTripId !== trip.id) {
        state.mapMarkers.lastTripId = trip.id;
        const bounds = L.latLngBounds([originPt, destPt, currPt]);
        state.mapInstance.fitBounds(bounds, { padding: [45, 45] });
    }
}

function drawFallbackRadar(canvas, trip) {
    const ctx = canvas.getContext("2d");
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    // Dark map grid background
    ctx.fillStyle = "#0f172a";
    ctx.fillRect(0, 0, w, h);
    ctx.strokeStyle = "#1e293b";
    ctx.lineWidth = 1;
    for (let x = 0; x < w; x += 40) {
        ctx.beginPath(); ctx.moveTo(x, 0); ctx.lineTo(x, h); ctx.stroke();
    }
    for (let y = 0; y < h; y += 40) {
        ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(w, y); ctx.stroke();
    }

    const ox = 90, oy = h - 75;
    const dx = w - 90, dy = 75;
    const cx = ox + (dx - ox) * trip.progress;
    const cy = oy + (dy - oy) * trip.progress;

    // Planned route dashed
    ctx.setLineDash([8, 6]);
    ctx.strokeStyle = "#3b82f6";
    ctx.lineWidth = 3;
    ctx.beginPath(); ctx.moveTo(ox, oy); ctx.lineTo(dx, dy); ctx.stroke();
    ctx.setLineDash([]);

    // Covered route
    ctx.strokeStyle = "#10b981";
    ctx.lineWidth = 4;
    ctx.beginPath(); ctx.moveTo(ox, oy); ctx.lineTo(cx, cy); ctx.stroke();

    // Origin, Dest, Rider dots
    ctx.fillStyle = "#14b8a6";
    ctx.beginPath(); ctx.arc(ox, oy, 10, 0, Math.PI * 2); ctx.fill();
    ctx.fillStyle = "#f8fafc";
    ctx.font = "bold 12px Inter, sans-serif";
    ctx.fillText(`Pickup: ${trip.originName}`, ox - 45, oy + 26);

    ctx.fillStyle = "#f59e0b";
    ctx.beginPath(); ctx.arc(dx, dy, 10, 0, Math.PI * 2); ctx.fill();
    ctx.fillStyle = "#f8fafc";
    ctx.fillText(`Dropoff: ${trip.destName}`, dx - 85, dy - 18);

    ctx.fillStyle = "#10b981";
    ctx.beginPath(); ctx.arc(cx, cy, 13, 0, Math.PI * 2); ctx.fill();
    ctx.fillStyle = "#ffffff";
    ctx.fillText(`Rider (${Math.round(trip.progress * 100)}%)`, cx - 32, cy - 20);
}

async function handleDeliveryAction(action, bodyPayload) {
    if (!state.selectedTripId) return;
    const payload = { tripId: state.selectedTripId, ...bodyPayload };
    const res = await fetch(`${API_URL}/delivery/${action}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const ans = await res.json();
    if (ans.success) {
        await pollServerState();
        renderLiveTracking();
    } else {
        alert(ans.message || "Action failed");
    }
}

function toggleDeviceGpsBroadcast() {
    if (!state.selectedTripId) return;
    if (state.gpsWatchId !== null) {
        navigator.geolocation.clearWatch(state.gpsWatchId);
        state.gpsWatchId = null;
        document.getElementById("btn-share-browser-gps").innerHTML = `<i class="fa-solid fa-satellite-dish"></i> Use Device GPS`;
        return;
    }
    if (!navigator.geolocation) {
        alert("Geolocation not supported by this browser.");
        return;
    }
    document.getElementById("btn-share-browser-gps").innerHTML = `<i class="fa-solid fa-tower-broadcast fa-beat"></i> Live GPS Active`;
    state.gpsWatchId = navigator.geolocation.watchPosition(async (pos) => {
        await fetch(`${API_URL}/delivery/update-location`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                tripId: state.selectedTripId,
                lat: pos.coords.latitude,
                lng: pos.coords.longitude
            })
        });
        pollServerState();
    }, err => {
        alert("GPS error: " + err.message);
    }, { enableHighAccuracy: true });
}

async function submitConfirmExactQuantity() {
    if (!state.selectedTripId) return;
    const deliveredQty = parseFloat(document.getElementById("confirm-delivered-qty").value) || 0;
    const res = await fetch(`${API_URL}/delivery/confirm-delivery`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            tripId: state.selectedTripId,
            deliveredQuantityKg: deliveredQty
        })
    });
    const ans = await res.json();
    alert(ans.message);
    await pollServerState();
    renderLiveTracking();
}

// --- TRACEABILITY & QR CERTIFICATE SYSTEM ---
function renderTraceabilityDashboard() {
    const list = document.getElementById("recent-passports-list");
    if (!list) return;
    list.innerHTML = "";

    const soldCatches = state.listings.filter(cl => cl.passportId);
    if (soldCatches.length === 0) {
        list.innerHTML = `<li>No catches verified yet on this landing site.</li>`;
        return;
    }

    soldCatches.forEach(cl => {
        const li = document.createElement("li");
        li.innerHTML = `<span><strong>${cl.id}</strong> - ${cl.species} (${cl.verifiedWeight || cl.weight}kg)</span> <span>${cl.passportId} <i class="fa-solid fa-arrow-right"></i></span>`;
        li.addEventListener("click", () => renderTraceabilityPassport(cl.passportId));
        list.appendChild(li);
    });
}

function renderTraceabilityPassport(passportId) {
    const output = document.getElementById("passport-result-card");
    if (!output) return;

    const cl = state.listings.find(item => item.passportId === passportId);
    if (!cl) {
        output.innerHTML = `<div class="empty-state"><i class="fa-solid fa-circle-xmark text-red"></i><h3>Invalid Passport</h3><p>No traceability matches found for ID "${passportId}".</p></div>`;
        return;
    }

    // Generate simulated QR Code URL using standard public QR generator or beautiful placeholder image canvas
    const qrText = `SamakiLink Certification Passport\nID: ${cl.passportId}\nSpecies: ${cl.species}\nWeight: ${cl.verifiedWeight}kg\nBMU: ${cl.bmuValidator}`;
    const qrUrl = `https://api.qrserver.com/v1/create-qr-code/?size=120x120&data=${encodeURIComponent(qrText)}`;

    output.innerHTML = `
        <div class="passport-container">
            <div class="passport-stamp"><i class="fa-solid fa-shield-halved"></i> Catch Verified</div>
            <h3>Digital Catch Passport</h3>
            <span class="sub-text">ID: ${cl.passportId}</span>
            
            <div class="qr-code-placeholder">
                <img src="${qrUrl}" alt="QR Passport Verification Code">
            </div>

            <div class="passport-meta-block">
                <div class="passport-field"><label>Species</label><span>${cl.species}</span></div>
                <div class="passport-field"><label>Landed Net Weight</label><span>${cl.verifiedWeight || cl.weight} kg</span></div>
                <div class="passport-field"><label>Condition</label><span>${cl.condition}</span></div>
                <div class="passport-field"><label>Landing Site</label><span>${cl.landingLocation}</span></div>
                <div class="passport-field"><label>Quality Seal</label><span class="text-emerald">${cl.qualityScore}/10 BMU Approved</span></div>
                <div class="passport-field"><label>Fisher ID</label><span>${cl.fisherId}</span></div>
                <div class="passport-field"><label>BMU Inspector</label><span>${cl.bmuValidator}</span></div>
                <div class="passport-field"><label>Secured Buyer</label><span>${cl.buyerId}</span></div>
            </div>
        </div>
    `;
}

// --- LOGISTICS (MOVE & COLD HUBS) SYSTEM ---
function renderLogisticsBookings() {
    const tableBody = document.querySelector("#bookings-table tbody");
    if (!tableBody) return;
    tableBody.innerHTML = "";

    // Show bookings matching active user role
    let myBookings = [];
    if (state.currentUser.role === 'Transporter' || state.currentUser.role === 'Cold Storage Operator') {
        myBookings = state.bookings.filter(b => b.providerName === state.currentUser.displayName);
    } else {
        // Buyer view
        myBookings = state.bookings.filter(b => b.buyerId === state.currentUser.username);
    }

    if (myBookings.length === 0) {
        tableBody.innerHTML = `<tr><td colspan="7" class="text-center">No bookings confirmed yet. Select transit/hubs above to test bookings.</td></tr>`;
        return;
    }

    myBookings.forEach(b => {
        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td><strong>${b.id}</strong></td>
            <td>${b.type === 'transporter' ? '<i class="fa-solid fa-truck"></i> Transit' : '<i class="fa-solid fa-warehouse"></i> Cold Hub'}</td>
            <td>${b.itemId}</td>
            <td>${b.providerName}</td>
            <td>KSh ${b.rate.toLocaleString()}</td>
            <td>${b.date}</td>
            <td><span class="badge badge-success">${b.status}</span></td>
        `;
        tableBody.appendChild(tr);
    });
}

async function handleLogisticsBooking(e) {
    const btn = e.currentTarget;
    const payload = {
        type: btn.dataset.type,
        itemId: btn.dataset.item,
        providerName: btn.dataset.provider,
        rate: parseFloat(btn.dataset.rate),
        date: new Date().toLocaleDateString('en-GB'),
        buyerId: state.currentUser.username
    };

    if (state.currentUser.balance < payload.rate) {
        alert("Insufficient mobile wallet balance to book logistics.");
        return;
    }

    const res = await fetch(`${API_URL}/book-service`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const ans = await res.json();
    if (ans.success) {
        alert(ans.message || `Logistics booking ${ans.booking.id} confirmed and paid!`);
        pollServerState();
        renderLogisticsBookings();
    } else {
        alert(ans.message || "Booking failed");
    }
}

// --- GOVERNANCE & DATA OBSERVER ANALYTICS ---
function renderAnalyticsDashboards() {
    const stats = state.marketStats;
    if (!stats || Object.keys(stats).length === 0) return;

    // Update numbers
    document.getElementById("metric-fairness").textContent = stats.marketFairnessIndex.toFixed(1) + "%";
    document.getElementById("metric-volume").textContent = Math.round(stats.totalVolumeKg).toLocaleString() + " kg";
    document.getElementById("metric-losses").textContent = Math.round(stats.postHarvestLossPreventedKg).toLocaleString() + " kg";
    document.getElementById("metric-escrow").textContent = "KSh " + (stats.totalEscrowLocked + stats.totalEscrowReleased).toLocaleString(undefined, {maximumFractionDigits: 0});
}

// --- ADMIN / OWNER SYSTEM REGISTRIES ---
async function renderAdminDashboard() {
    // Load fee & commission stats from backend
    try {
        const stats = await fetch(`${API_URL}/admin/fee-stats`).then(r => r.json());
        if (stats && stats.success) {
            state.feeStats = stats;
            const commPct = ((stats.commissionRate || 0.005) * 100).toFixed(1);
            document.getElementById("admin-stat-earnings").textContent = "KSh " + (stats.ownerBalance || stats.adminEarnings || 0).toLocaleString('en-KE', { minimumFractionDigits: 2 });
            document.getElementById("admin-stat-comm-rev").textContent = "KSh " + (stats.ownerCommissionEarnings || 0).toLocaleString('en-KE', { minimumFractionDigits: 2 });
            document.getElementById("admin-stat-monthly-rev").textContent = "KSh " + (stats.ownerMonthlyEarnings || 0).toLocaleString('en-KE', { minimumFractionDigits: 2 });
            document.getElementById("admin-stat-rate-display").textContent = `${commPct}% / KSh ${(stats.fees?.Seller?.monthlyFee || 500)} mo`;

            // Populate Revenue Audit Trail table
            const payBody = document.querySelector("#admin-payments-table tbody");
            if (payBody) {
                payBody.innerHTML = "";
                if (!stats.payments || stats.payments.length === 0) {
                    payBody.innerHTML = `<tr><td colspan="5" class="text-center">No commission or monthly installment payments logged yet.</td></tr>`;
                } else {
                    [...stats.payments].reverse().forEach(p => {
                        const tr = document.createElement("tr");
                        tr.innerHTML = `
                            <td><strong>${p.txId}</strong></td>
                            <td>${p.username}</td>
                            <td>${p.role}</td>
                            <td>${p.feeType}</td>
                            <td class="text-emerald"><strong>KSh ${p.amount.toLocaleString('en-KE', { minimumFractionDigits: 2 })}</strong></td>
                        `;
                        payBody.appendChild(tr);
                    });
                }
            }
        }
    } catch (e) {
        console.warn("Could not load admin fee stats:", e);
    }

    const tableBody = document.querySelector("#admin-escrow-table tbody");
    if (!tableBody) return;
    tableBody.innerHTML = "";

    if (state.escrowTxs.length === 0) {
        tableBody.innerHTML = `<tr><td colspan="7" class="text-center">No escrow balances registered in system ledger.</td></tr>`;
        return;
    }

    state.escrowTxs.forEach(tx => {
        const tr = document.createElement("tr");
        let btn = '';
        if (tx.status === 'Locked') {
            btn = `<button class="btn btn-danger btn-sm admin-refund-btn" data-id="${tx.listingId}"><i class="fa-solid fa-undo"></i> Force Refund</button>`;
        } else {
            btn = `<span class="text-muted">-</span>`;
        }

        let statusClass = '';
        if (tx.status === 'Locked') statusClass = 'badge-pending';
        else if (tx.status === 'Released') statusClass = 'badge-success';
        else statusClass = 'badge-secondary';

        tr.innerHTML = `
            <td><strong>${tx.id}</strong></td>
            <td>${tx.listingId}</td>
            <td>${tx.buyerId}</td>
            <td>${tx.fisherId}</td>
            <td>KSh ${tx.amount.toLocaleString()}</td>
            <td><span class="badge ${statusClass}">${tx.status}</span></td>
            <td>${btn}</td>
        `;
        tableBody.appendChild(tr);
    });

    document.querySelectorAll(".admin-refund-btn").forEach(b => {
        b.addEventListener("click", async (e) => {
            const id = e.currentTarget.dataset.id;
            const res = await fetch(`${API_URL}/admin/escrow-refund`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ listingId: id })
            });
            const ans = await res.json();
            alert(ans.message || "Refund processed.");
            pollServerState();
        });
    });
}

async function submitAdminFeeUpdate(e) {
    e.preventDefault();
    const payload = {
        commissionPercent: parseFloat(document.getElementById("cfg-commission-pct").value) || 0.5,
        sellerReg: parseFloat(document.getElementById("cfg-seller-reg").value) || 0,
        sellerMonthly: parseFloat(document.getElementById("cfg-seller-monthly").value) || 500,
        buyerReg: parseFloat(document.getElementById("cfg-buyer-reg").value) || 0,
        buyerMonthly: parseFloat(document.getElementById("cfg-buyer-monthly").value) || 500,
        providerReg: parseFloat(document.getElementById("cfg-provider-reg").value) || 0,
        providerMonthly: parseFloat(document.getElementById("cfg-provider-monthly").value) || 500
    };
    const res = await fetch(`${API_URL}/admin/update-fees`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    const ans = await res.json();
    alert(ans.message || "Settings saved!");
    renderAdminDashboard();
}
