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
    }
};

// Available View Options per Role Category
const roleViews = {
    "Fisher": [
        { id: "dashboard", label: "My Dashboard", icon: "fa-chart-pie", viewId: "view-fisher-dashboard" },
        { id: "decision-helper", label: "Decision Helper", icon: "fa-calculator", viewId: "view-fisher-helper" },
        { id: "price-index", label: "Fair Price Index (SFPI)", icon: "fa-money-check-dollar", viewId: "view-fisher-helper" }
    ],
    "BMU": [
        { id: "bmu", label: "Inspect Catches", icon: "fa-scale-balanced", viewId: "view-bmu-panel" }
    ],
    "Cooperative": [
        { id: "coop", label: "Cooperative Pools", icon: "fa-object-group", viewId: "view-coop-panel" }
    ],
    "Fish Buyer / Local Trader": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Restaurant / Hotel": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Fish Processor": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Supermarket / Wholesale Buyer": [
        { id: "market", label: "Marketplace", icon: "fa-store", viewId: "view-buyer-market" },
        { id: "traceability", label: "Traceability QR", icon: "fa-qrcode", viewId: "view-traceability" },
        { id: "logistics", label: "SamakiMove & Cold Hubs", icon: "fa-truck-cooling", viewId: "view-logistics" }
    ],
    "Transporter": [
        { id: "logistics", label: "My Bookings", icon: "fa-calendar-check", viewId: "view-logistics" }
    ],
    "Cold Storage Operator": [
        { id: "logistics", label: "My Storage Bookings", icon: "fa-warehouse", viewId: "view-logistics" }
    ],
    "Foundation Administrator": [
        { id: "admin", label: "Admin Panel", icon: "fa-user-lock", viewId: "view-admin-panel" }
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
    });
}

// Switching Persona Handler
async function handlePersonaSwitch(username) {
    showView("view-loading");
    
    try {
        // Authenticate mock session
        const response = await fetch(`${API_URL}/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: username, password: 'pass' })
        });
        const result = await response.json();
        
        if (result.success) {
            state.currentUser = result.user;
            
            // Update UI widgets
            document.getElementById("user-display-name").textContent = state.currentUser.displayName;
            document.getElementById("user-role-badge").textContent = state.currentUser.role;
            updateWalletUI(state.currentUser.balance);
            
            // Build navigation menu items based on role
            renderSidebarNavigation();
            
            // Automatically navigate to first tab of role
            const tabs = roleViews[state.currentUser.role] || [];
            if (tabs.length > 0) {
                navigateToTab(tabs[0]);
            } else {
                showView("view-login");
            }
        }
    } catch (e) {
        console.error("Login failed, falling back to local simulation:", e);
        // Fallback for offline load
        state.currentUser = { username: username, role: "Fisher", displayName: "Juma Omari (Offline)", balance: 2500 };
        renderSidebarNavigation();
        showView("view-fisher-dashboard");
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
    if (!state.networkOnline) return; // skip API fetches in offline mode

    try {
        const [listingsRes, auctionsRes, poolsRes, bookingsRes, sfpiRes, profilesRes, escrowsRes, statsRes] = await Promise.all([
            fetch(`${API_URL}/catch-listings`).then(r => r.json()),
            fetch(`${API_URL}/auctions`).then(r => r.json()),
            fetch(`${API_URL}/coop-pools`).then(r => r.json()),
            fetch(`${API_URL}/bookings`).then(r => r.json()),
            fetch(`${API_URL}/sfpi`).then(r => r.json()),
            fetch(`${API_URL}/trade-profiles`).then(r => r.json()),
            fetch(`${API_URL}/escrow-txs`).then(r => r.json()),
            fetch(`${API_URL}/market-fairness`).then(r => r.json())
        ]);

        state.listings = listingsRes;
        state.auctions = auctionsRes;
        state.pools = poolsRes;
        state.bookings = bookingsRes;
        state.sfpi = sfpiRes;
        state.tradeProfiles = profilesRes;
        state.escrowTxs = escrowsRes;
        state.marketStats = statsRes;

        // Dynamic visual updates for currently active views
        if (state.activeView === "view-fisher-dashboard") {
            renderFisherDashboard();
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

        // Live update active user balance
        const me = state.listings.find(l => l.fisherId === state.currentUser.username) || {}; // update profile rates
        updateUserHeaderWidget();

    } catch (e) {
        console.warn("Polling error (possible server down):", e);
    }
}

function updateUserHeaderWidget() {
    // Poll updates current balance from backend users pool if available
    fetch(`${API_URL}/users`)
        .then(r => r.json())
        .then(users => {
            const match = users.find(u => u.username === state.currentUser.username);
            if (match) {
                state.currentUser.balance = match.balance;
                updateWalletUI(state.currentUser.balance);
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
            actionBtn = `<button class="btn btn-primary btn-sm confirm-release-btn" data-id="${cl.id}"><i class="fa-solid fa-circle-check"></i> Release Escrow</button>`;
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
                alert("Escrow release confirmed! Funds deposited into your mobile wallet.");
                pollServerState();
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
        payload.id = "OFF-" + String.format("%03d", state.offlineCache.length + 1);
        payload.status = "Offline Cached";
        payload.timestamp = System.currentTimeMillis ? System.currentTimeMillis() : Date.now();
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

    // Platform Deductions Calculation
    const transportCost = 1500.0; // flat rate for delivery transport to nearby buyer/coop
    const storageCost = 300.0; // flat 1 day cold room hub fee
    const commission = (platformAverageRate * weight) * 0.02; // 2% service charge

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
                    <span>Less: Transport Fee</span>
                    <span>- KSh ${transportCost.toFixed(2)}</span>
                </div>
                <div class="comparison-row text-red">
                    <span>Less: Cold Hub Storage</span>
                    <span>- KSh ${storageCost.toFixed(2)}</span>
                </div>
                <div class="comparison-row text-red">
                    <span>Less: Escrow commission (2%)</span>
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
                    <span>Less: Platform Fees</span>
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
            <td><button class="btn btn-primary btn-sm buy-now-btn" data-id="${cl.id}"><i class="fa-solid fa-cart-shopping"></i> Purchase</button></td>
        `;
        tableBody.appendChild(tr);
    });

    document.querySelectorAll(".buy-now-btn").forEach(btn => {
        btn.addEventListener("click", async (e) => {
            const id = e.currentTarget.dataset.id;
            const res = await fetch(`${API_URL}/escrow-deposit`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ listingId: id, buyerId: state.currentUser.username })
            });
            const ans = await res.json();
            if (ans.success) {
                alert(`Order confirmed! KSh ${(ans.listing.salePrice * (ans.listing.verifiedWeight || ans.listing.weight)).toLocaleString()} locked in Escrow. QR Passport generated.`);
                pollServerState();
            } else {
                alert(ans.message || "Failed to purchase listing.");
            }
        });
    });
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
        const secStr = String.format("03d", timeLeft % 60).substring(1); // pads correctly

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
        alert(`Logistics booking ${ans.booking.id} confirmed and paid!`);
        pollServerState();
        renderLogisticsBookings();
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

// --- ADMIN SYSTEM REGISTRIES ---
function renderAdminDashboard() {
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
            alert("Dispute Resolved. Refunding buyer's mobile wallet balance directly.");
            // Mock delete/refund if user wants to play with dispute
        });
    });
}
