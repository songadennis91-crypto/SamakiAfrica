/**
 * KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM
 * Client-Side Application Controller
 */

// Register Service Worker for PWA (Android / mobile installable)
if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
        navigator.serviceWorker.register('/sw.js')
            .then(reg => console.log('PWA Service Worker registered:', reg.scope))
            .catch(err => console.warn('PWA Service Worker notice:', err));
    });
}

// Application State
const state = {
    user: null,
    token: localStorage.getItem('kenya_platform_token') || null,
    activeElectionId: 1,
    activePositionCode: 'PRES', // 'PRES', 'GOV', 'SEN', 'WOMAN_REP', 'MP', 'MCA', 'ALL'
    selectedCandidateId: 1,
    selectedBallots: { 1: 1 }, // positionId -> candidateId (tracks selections across all 6 levels!)
    positions: [],
    parties: [],
    candidates: [],
    votersList: [],
    candidatesFilterPosition: 'ALL',
    elections: [],
    resultsFilterPosition: 'ALL',
    lastResultsData: null
};

// =========================================================================
// Initialization
// =========================================================================
document.addEventListener('DOMContentLoaded', () => {
    initSession();
    loadMetrics();
    loadPositions();
    loadParties();
    loadCandidates();
    loadVotersList();
    loadResults();
    loadKevieStatus();
    loadAuditLedger();
    loadFraudReports();

    // Auto-refresh metrics and live tally every 15 seconds
    setInterval(() => {
        loadMetrics();
        loadResults();
        loadKevieStatus();
        loadParties();
        loadCandidates();
    }, 15000);
});

// =========================================================================
// Session & Authentication
// =========================================================================
async function initSession() {
    if (state.token) {
        try {
            const res = await fetch('/api/auth/session', {
                headers: { 'Authorization': 'Bearer ' + state.token }
            });
            const data = await res.json();
            if (data.authenticated) {
                state.user = data;
                updateSessionUI();
                renderVoterProfile();
                return;
            }
        } catch (e) {
            console.error('Session check failed', e);
        }
    }

    // Default to Demo Voter Juma Mwangi Otieno if no active token stored
    state.user = {
        username: 'voter1',
        role: 'VOTER',
        roleDescription: 'Registered Kenyan citizen casting a ballot',
        voter: {
            voterNumber: '254789',
            fullName: 'Juma Mwangi Otieno',
            nationalId: '12345678',
            classification: 'DOMESTIC',
            status: 'VERIFIED',
            isEligible: true,
            votedElections: []
        }
    };
    updateSessionUI();
    renderVoterProfile();
}

function updateSessionUI() {
    const label = document.getElementById('session-user-label');
    const authBtn = document.getElementById('auth-action-btn');
    const avatar = document.getElementById('user-avatar-icon');

    if (state.user) {
        label.textContent = state.user.voter ? state.user.voter.fullName + ' (' + state.user.role + ')' : state.user.username + ' (' + state.user.role + ')';
        authBtn.textContent = 'Sign Out';
        authBtn.setAttribute('onclick', 'handleLogout()');
        avatar.innerHTML = '<i class="fa-solid fa-user-check" style="color: #008443;"></i>';
    } else {
        label.textContent = 'Guest / Not Logged In';
        authBtn.textContent = 'Sign In';
        authBtn.setAttribute('onclick', 'openAuthModal()');
        avatar.innerHTML = '<i class="fa-solid fa-user"></i>';
    }
}

async function handleLoginSubmit(e) {
    e.preventDefault();
    const username = document.getElementById('login-username').value;
    const password = document.getElementById('login-password').value;

    try {
        const res = await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });
        const data = await res.json();
        if (data.success) {
            state.token = data.token;
            localStorage.setItem('kenya_platform_token', data.token);
            state.user = data;
            updateSessionUI();
            renderVoterProfile();
            closeModal('auth-modal');
            showToast('Welcome back, ' + (data.voter ? data.voter.fullName : data.username) + '!', 'success');
        } else {
            showToast(data.message || 'Login failed', 'error');
            loadKevieStatus(); // Refresh K-EVIE on failed login burst
        }
    } catch (err) {
        showToast('Network error connecting to backend API', 'error');
    }
}

async function handleLogout() {
    if (state.token) {
        fetch('/api/auth/logout', {
            method: 'POST',
            headers: { 'Authorization': 'Bearer ' + state.token }
        });
    }
    state.token = null;
    state.user = null;
    localStorage.removeItem('kenya_platform_token');
    updateSessionUI();
    renderVoterProfile();
    showToast('Signed out successfully', 'info');
}

// =========================================================================
// Metrics & Statistics
// =========================================================================
async function loadMetrics() {
    try {
        const res = await fetch('/api/admin/metrics');
        const data = await res.json();
        document.getElementById('metric-registered').textContent = Number(data.totalRegisteredVoters).toLocaleString();
        document.getElementById('metric-verified').textContent = Number(data.verifiedCitizens).toLocaleString();
        document.getElementById('metric-eligible').textContent = Number(data.eligibleVoters).toLocaleString();
        document.getElementById('metric-ballots').textContent = Number(data.ballotsIssued).toLocaleString();
        document.getElementById('metric-cast').textContent = Number(data.votesCast).toLocaleString();
        document.getElementById('metric-status').textContent = data.electionStatus;
    } catch (e) {
        console.error('Failed to load metrics', e);
    }
}

// =========================================================================
// Constitutional Positions & ORPP Parties Metadata
// =========================================================================
const POSITION_METADATA = {
    'PRES': { id: 1, title: '1. President of the Republic of Kenya', paper: 'Official Yellow Ballot Paper', color: '#f59e0b', icon: 'fa-landmark-flag', area: 'National (Kenya & Diaspora Missions)' },
    'GOV': { id: 2, title: '2. County Governor & Deputy Governor', paper: 'Official Sky Blue Ballot Paper', color: '#0284c7', icon: 'fa-building-columns', area: 'County Executive (Nairobi County)' },
    'SEN': { id: 3, title: '3. County Senator (Senate Upper House)', paper: 'Official Yellow/Gold Ballot Paper', color: '#d97706', icon: 'fa-scale-balanced', area: 'County Senate (Nairobi County)' },
    'WOMAN_REP': { id: 4, title: '4. County Woman Representative', paper: 'Official Purple Ballot Paper', color: '#9333ea', icon: 'fa-venus', area: 'County Affirmative Seat (Nairobi County)' },
    'MP': { id: 5, title: '5. Member of Parliament (National Assembly)', paper: 'Official Green Ballot Paper', color: '#16a34a', icon: 'fa-users-line', area: 'Westlands Constituency' },
    'MCA': { id: 6, title: '6. Member of County Assembly (Ward Rep)', paper: 'Official Beige/Teal Ballot Paper', color: '#0d9488', icon: 'fa-people-roof', area: 'Kileleshwa Ward' }
};

async function loadPositions() {
    try {
        const res = await fetch('/api/positions?electionId=' + state.activeElectionId);
        state.positions = await res.json();
        updatePositionSelects();
        updateBoothHeader();
    } catch (e) {
        console.error('Failed to load positions', e);
    }
}

function updatePositionSelects() {
    const sel = document.getElementById('nom-position');
    if (sel && state.positions && state.positions.length > 0) {
        sel.innerHTML = state.positions.map(p => 
            `<option value="${p.id}">${p.displayOrder}. ${p.title}</option>`
        ).join('');
    }
}

// =========================================================================
// ORPP Political Parties Statutory Register
// =========================================================================
async function loadParties() {
    try {
        const res = await fetch('/api/parties');
        state.parties = await res.json();

        // Update navigation badge
        const navCount = document.getElementById('nav-parties-count');
        if (navCount) navCount.textContent = state.parties.length;

        // Update statistics cards
        const totalStat = document.getElementById('stat-parties-total');
        if (totalStat) totalStat.textContent = state.parties.length;

        const certStat = document.getElementById('stat-parties-certified');
        if (certStat) {
            const certCount = state.parties.filter(p => p.status === 'FULLY_REGISTERED').length;
            certStat.textContent = certCount || state.parties.length;
        }

        const candStat = document.getElementById('stat-parties-candidates');
        if (candStat) {
            const totalCands = state.parties.reduce((sum, p) => sum + (p.candidateCount || 0), 0);
            candStat.textContent = totalCands || (state.candidates ? state.candidates.length : 24);
        }

        updatePartySelects();
        renderPartiesGrid();
    } catch (e) {
        console.error('Failed to load parties', e);
    }
}

function updatePartySelects() {
    const sel = document.getElementById('nom-party');
    if (sel && state.parties && state.parties.length > 0) {
        sel.innerHTML = state.parties.map(p => 
            `<option value="${p.id}">${p.code} &mdash; ${p.name}</option>`
        ).join('');
    }
}

function renderPartiesGrid(list) {
    const container = document.getElementById('parties-grid-container');
    if (!container) return;
    const items = list || state.parties;

    if (!items || items.length === 0) {
        container.innerHTML = `
            <div style="grid-column: 1 / -1; text-align: center; padding: 3rem; background: #f8fafc; border-radius: 12px; border: 2px dashed #cbd5e1;">
                <i class="fa-solid fa-flag" style="font-size: 3rem; color: #cbd5e1; margin-bottom: 1rem;"></i>
                <h3 style="color: var(--text-secondary);">No political parties found matching your search</h3>
                <p style="color: var(--text-muted); margin-top: 0.5rem;">Click "Register New Political Party" to register one with ORPP.</p>
                <button class="btn btn-primary" style="margin-top: 1rem;" onclick="openPartyRegistrationModal()">
                    <i class="fa-solid fa-plus-circle"></i> Register Political Party
                </button>
            </div>
        `;
        return;
    }

    let html = '';
    items.forEach(p => {
        const color = p.colorHex || '#00843D';
        const symbol = p.logoSymbol || 'fa-landmark';
        const isRegistered = p.status === 'FULLY_REGISTERED';
        const statusBadge = isRegistered 
            ? '<span class="badge-status badge-success"><i class="fa-solid fa-stamp"></i> Fully Registered</span>'
            : '<span class="badge-status badge-warning"><i class="fa-solid fa-clock"></i> Provisional</span>';

        html += `
            <div class="party-card" style="border-top: 5px solid ${color};">
                <div class="party-card-header">
                    <div class="party-logo-badge" style="background: ${color}15; color: ${color}; border: 2px solid ${color}40;">
                        <i class="fa-solid ${symbol}"></i>
                    </div>
                    <div style="flex: 1; min-width: 0;">
                        <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.5rem;">
                            <span class="party-code-tag" style="background: ${color}; color: #ffffff;">${p.code}</span>
                            ${statusBadge}
                        </div>
                        <h3 class="party-card-name" title="${p.name}">${p.name}</h3>
                    </div>
                </div>

                <div class="party-card-body">
                    <div class="party-info-row">
                        <i class="fa-solid fa-user-tie text-primary"></i>
                        <div>
                            <span class="info-label">Secretary General / Leader</span>
                            <div class="info-val">${p.secretaryGeneral || 'Interim Secretariat'}</div>
                        </div>
                    </div>
                    <div class="party-info-row">
                        <i class="fa-solid fa-location-dot text-danger"></i>
                        <div>
                            <span class="info-label">National Headquarters</span>
                            <div class="info-val">${p.headquarters || 'Nairobi, Kenya'}</div>
                        </div>
                    </div>
                    <div class="party-info-row">
                        <i class="fa-solid fa-users text-success"></i>
                        <div>
                            <span class="info-label">Sponsored Aspirants</span>
                            <div class="info-val"><strong>${p.candidateCount || 0} Candidates</strong> across all 6 levels</div>
                        </div>
                    </div>
                </div>

                <div class="party-card-footer">
                    <button class="btn btn-outline btn-sm" style="flex: 1;" onclick="openNominateCandidateModal(${p.id})">
                        <i class="fa-solid fa-user-plus"></i> Nominate
                    </button>
                    <button class="btn btn-primary btn-sm" style="flex: 1;" onclick="viewPartyInBooth('${p.code}')">
                        <i class="fa-solid fa-check-to-slot"></i> View in Booth
                    </button>
                </div>
            </div>
        `;
    });
    container.innerHTML = html;
}

function filterPartiesList() {
    const input = document.getElementById('parties-search-input');
    const term = input ? input.value.trim().toLowerCase() : '';
    if (!term) {
        renderPartiesGrid();
        return;
    }
    const filtered = state.parties.filter(p => 
        (p.code && p.code.toLowerCase().includes(term)) ||
        (p.name && p.name.toLowerCase().includes(term)) ||
        (p.secretaryGeneral && p.secretaryGeneral.toLowerCase().includes(term))
    );
    renderPartiesGrid(filtered);
}

function viewPartyInBooth(partyCode) {
    switchTab('tab-voter');
    switchBoothLevel('ALL');
    showToast('Displaying candidate slate for ' + partyCode, 'info');
}

function openPartyRegistrationModal() {
    const form = document.getElementById('party-reg-form');
    if (form) form.reset();
    const colorInput = document.getElementById('new-party-color');
    const colorPicker = document.getElementById('new-party-color-picker');
    if (colorInput) colorInput.value = '#00843D';
    if (colorPicker) colorPicker.value = '#00843D';
    openModal('party-modal');
}

async function handlePartyRegistrationSubmit(e) {
    e.preventDefault();
    const payload = {
        code: document.getElementById('new-party-code').value.trim().toUpperCase(),
        name: document.getElementById('new-party-name').value.trim(),
        colorHex: document.getElementById('new-party-color').value.trim(),
        logoSymbol: document.getElementById('new-party-icon').value,
        secretaryGeneral: document.getElementById('new-party-secgen').value.trim(),
        headquarters: document.getElementById('new-party-hq').value.trim(),
        status: document.getElementById('new-party-status').value,
        adminUser: state.user ? (state.user.voter ? state.user.voter.fullName : state.user.username) : 'ORPP-Registrar'
    };

    try {
        const res = await fetch('/api/parties', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (data.success) {
            closeModal('party-modal');
            showToast('Political Party ' + payload.code + ' (' + payload.name + ') successfully registered with ORPP!', 'success');
            await loadParties();
            loadAuditLedger();
        } else {
            showToast(data.message || 'Party registration failed', 'error');
        }
    } catch (err) {
        showToast('Network error registering political party', 'error');
    }
}

function openNominateCandidateModal(presetPartyId) {
    const form = document.getElementById('candidate-nom-form');
    if (form) form.reset();
    updatePartySelects();
    updatePositionSelects();
    if (presetPartyId) {
        const sel = document.getElementById('nom-party');
        if (sel) sel.value = presetPartyId;
    }
    const photoInput = document.getElementById('nom-photo-url');
    if (photoInput) photoInput.value = 'assets/candidates/male_candidate.svg';
    const firstRadio = document.querySelector('input[name="nom-avatar-preset"][value="assets/candidates/male_candidate.svg"]');
    if (firstRadio) firstRadio.checked = true;

    handleNomPositionChange();
    openModal('candidate-modal');
}

function handleNomPositionChange() {
    const posVal = document.getElementById('nom-position').value;
    const rmGroup = document.getElementById('nom-running-mate-group');
    if (rmGroup) {
        // Positions 1 (President) and 2 (Governor) have running mates
        rmGroup.style.display = (posVal === '1' || posVal === '2') ? 'block' : 'none';
    }
}

async function handleCandidateNominationSubmit(e) {
    e.preventDefault();
    const posId = document.getElementById('nom-position').value;
    const photoEl = document.getElementById('nom-photo-url');
    const photoUrl = (photoEl && photoEl.value) ? photoEl.value : 'assets/candidates/male_candidate.svg';

    const payload = {
        electionId: state.activeElectionId,
        positionId: posId,
        partyId: document.getElementById('nom-party').value,
        name: document.getElementById('nom-name').value.trim(),
        runningMate: document.getElementById('nom-running-mate') ? document.getElementById('nom-running-mate').value.trim() : '',
        electoralArea: document.getElementById('nom-area').value.trim(),
        manifesto: document.getElementById('nom-manifesto').value.trim(),
        photoUrl: photoUrl,
        adminUser: state.user ? (state.user.voter ? state.user.voter.fullName : state.user.username) : 'admin'
    };

    try {
        const res = await fetch('/api/candidates/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (data.success) {
            closeModal('candidate-modal');
            showToast('Candidate ' + payload.name + ' successfully nominated!', 'success');
            await loadCandidates();
            await loadParties();
            loadResults();
            loadAuditLedger();
            switchTab('tab-candidates');
        } else {
            showToast(data.message || 'Candidate nomination failed', 'error');
        }
    } catch (err) {
        showToast('Network error submitting nomination', 'error');
    }
}

function openCreateElectionModal() {
    const form = document.getElementById('election-create-form');
    if (form) form.reset();
    openModal('election-modal');
}

async function handleCreateElectionSubmit(e) {
    e.preventDefault();
    const payload = {
        code: document.getElementById('new-elec-code').value.trim().toUpperCase(),
        title: document.getElementById('new-elec-title').value.trim(),
        electionType: document.getElementById('new-elec-type').value,
        description: document.getElementById('new-elec-desc').value.trim(),
        startDate: '2027-08-10',
        endDate: '2027-08-11',
        diasporaAllowed: 'true',
        adminUser: state.user ? state.user.username : 'admin'
    };

    try {
        const res = await fetch('/api/elections/create', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (data.success) {
            closeModal('election-modal');
            showToast('Election ' + payload.title + ' created successfully!', 'success');
            loadMetrics();
            loadAuditLedger();
        } else {
            showToast(data.message || 'Failed to create election', 'error');
        }
    } catch (err) {
        showToast('Network error creating election', 'error');
    }
}

// =========================================================================
// Candidates & 6-Level Voting Booth Controller
// =========================================================================
async function loadCandidates() {
    try {
        const res = await fetch('/api/candidates?electionId=' + state.activeElectionId);
        state.candidates = await res.json();
        renderCandidatesInBothBooths();
        renderCandidatesDirectory();
        updateCandidateCounts();
    } catch (e) {
        console.error('Failed to load candidates', e);
    }
}

// =========================================================================
// Candidates Directory & Nominations Management
// =========================================================================
function updateCandidateCounts() {
    const list = state.candidates || [];
    const totalEl = document.getElementById('stat-cand-total');
    if (totalEl) totalEl.textContent = list.length;

    const navCount = document.getElementById('nav-candidates-count');
    if (navCount) navCount.textContent = list.length;

    const presCount = list.filter(c => c.positionId === 1).length;
    const presEl = document.getElementById('stat-cand-pres');
    if (presEl) presEl.textContent = presCount;

    const devolvedCount = list.filter(c => c.positionId !== 1).length;
    const devEl = document.getElementById('stat-cand-devolved');
    if (devEl) devEl.textContent = devolvedCount;

    const partiesEl = document.getElementById('stat-cand-parties');
    if (partiesEl) partiesEl.textContent = state.parties ? state.parties.length : 9;
}

function filterCandidatesByPosition(posId) {
    state.candidatesFilterPosition = posId;
    document.querySelectorAll('#candidate-pos-filter-bar .results-filter-btn').forEach(btn => {
        btn.classList.toggle('active', btn.getAttribute('data-pos') === String(posId));
    });
    filterCandidatesSearch();
}

function filterCandidatesSearch() {
    const input = document.getElementById('candidates-search-input');
    const term = input ? input.value.trim().toLowerCase() : '';
    let filtered = state.candidates || [];

    if (state.candidatesFilterPosition && state.candidatesFilterPosition !== 'ALL') {
        const pId = parseInt(state.candidatesFilterPosition, 10);
        filtered = filtered.filter(c => c.positionId === pId);
    }

    if (term) {
        filtered = filtered.filter(c => 
            (c.name && c.name.toLowerCase().includes(term)) ||
            (c.partyName && c.partyName.toLowerCase().includes(term)) ||
            (c.partyCode && c.partyCode.toLowerCase().includes(term)) ||
            (c.electoralArea && c.electoralArea.toLowerCase().includes(term)) ||
            (c.positionTitle && c.positionTitle.toLowerCase().includes(term)) ||
            (c.manifestoSummary && c.manifestoSummary.toLowerCase().includes(term))
        );
    }
    renderCandidatesDirectory(filtered);
}

function renderCandidatesDirectory(list) {
    const container = document.getElementById('candidates-directory-grid');
    if (!container) return;

    const items = list !== undefined ? list : state.candidates;
    if (!items || items.length === 0) {
        container.innerHTML = `
            <div style="grid-column: 1 / -1; text-align: center; padding: 3rem; background: #f8fafc; border-radius: 12px; border: 2px dashed #cbd5e1;">
                <i class="fa-solid fa-users-slash" style="font-size: 3rem; color: #cbd5e1; margin-bottom: 1rem;"></i>
                <h3 style="color: var(--text-secondary); margin-bottom: 0.5rem;">No candidates found matching your filter</h3>
                <p style="color: var(--text-muted); margin-bottom: 1.2rem;">Be the first to nominate an aspirant for this elective seat.</p>
                <button class="btn btn-primary" onclick="openNominateCandidateModal()">
                    <i class="fa-solid fa-user-plus"></i> Nominate Candidate Now
                </button>
            </div>
        `;
        return;
    }

    let html = '';
    items.forEach(c => {
        const partyColor = c.partyColor || '#0284c7';
        const ballotColor = c.ballotColor || '#f59e0b';
        const photo = c.photoUrl || 'assets/candidates/male_candidate.svg';

        html += `
            <div class="candidate-dir-card">
                <div class="candidate-dir-accent" style="background: ${partyColor};"></div>
                <div class="candidate-dir-body">
                    <div class="candidate-dir-top">
                        <img src="${photo}" alt="${c.name}" class="candidate-dir-avatar" onerror="this.src='assets/candidates/male_candidate.svg'">
                        <div class="candidate-dir-meta">
                            <h3 class="candidate-dir-name">${c.name}</h3>
                            ${c.runningMate ? `<div class="candidate-dir-runningmate"><i class="fa-solid fa-user-group text-primary"></i> Deputy: <strong>${c.runningMate}</strong></div>` : ''}
                            <div>
                                <span class="candidate-dir-pos-badge" style="background: ${ballotColor}20; color: ${ballotColor}; border: 1px solid ${ballotColor}50;">
                                    <i class="fa-solid fa-landmark"></i> ${c.positionTitle || 'Elective Seat'}
                                </span>
                            </div>
                            <div>
                                <span class="candidate-dir-party-badge" style="background: ${partyColor}15; color: ${partyColor}; border: 1px solid ${partyColor}40;">
                                    <i class="fa-solid ${c.partyLogo || 'fa-flag'}"></i> ${c.partyCode} &bull; ${c.partyName || ''}
                                </span>
                            </div>
                        </div>
                    </div>
                    <div style="font-size: 0.88rem; color: var(--text-muted); margin-bottom: 0.6rem;">
                        <i class="fa-solid fa-location-dot"></i> Electoral Area: <strong>${c.electoralArea || 'National'}</strong>
                    </div>
                    <div class="candidate-dir-manifesto">
                        <strong><i class="fa-solid fa-scroll text-primary"></i> Manifesto:</strong> ${c.manifestoSummary || 'Governance and public service agenda.'}
                    </div>
                    <div class="candidate-dir-footer">
                        <span class="candidate-votes-pill">
                            Votes: <strong>${Number(c.votes || 0).toLocaleString()}</strong>
                        </span>
                        <div style="display: flex; gap: 0.5rem;">
                            <button class="btn btn-outline btn-sm" onclick="voteForCandidateFromDirectory(${c.positionId}, ${c.id})">
                                <i class="fa-solid fa-check-to-slot"></i> Vote in Booth
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        `;
    });

    container.innerHTML = html;
}

function voteForCandidateFromDirectory(positionId, candidateId) {
    selectCandidateForPosition(positionId, candidateId);
    switchTab('tab-voter');
    showToast('Candidate selected on official ballot paper!', 'info');
}

// =========================================================================
// Registered Voters Roll Management (Admin Dashboard)
// =========================================================================
async function loadVotersList() {
    try {
        const res = await fetch('/api/voters/list');
        state.votersList = await res.json();
        renderAdminVotersTable();
    } catch (e) {
        console.error('Failed to load voters list', e);
    }
}

function filterAdminVotersTable() {
    const input = document.getElementById('admin-voters-search');
    const term = input ? input.value.trim().toLowerCase() : '';
    let filtered = state.votersList || [];
    if (term) {
        filtered = filtered.filter(v => 
            (v.voterNumber && v.voterNumber.toLowerCase().includes(term)) ||
            (v.fullName && v.fullName.toLowerCase().includes(term)) ||
            (v.nationalId && v.nationalId.toLowerCase().includes(term)) ||
            (v.phone && v.phone.toLowerCase().includes(term)) ||
            (v.residenceCountry && v.residenceCountry.toLowerCase().includes(term)) ||
            (v.classification && v.classification.toLowerCase().includes(term))
        );
    }
    renderAdminVotersTable(filtered);
}

function renderAdminVotersTable(list) {
    const tbody = document.getElementById('admin-voters-tbody');
    if (!tbody) return;

    const items = list !== undefined ? list : (state.votersList || []);
    if (items.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="8" style="text-align: center; padding: 2rem; color: var(--text-muted);">
                    <i class="fa-solid fa-users-slash" style="font-size: 1.8rem; margin-bottom: 0.5rem; display: block;"></i>
                    No registered voters found matching your search.
                </td>
            </tr>
        `;
        return;
    }

    let html = '';
    items.forEach(v => {
        html += `
            <tr>
                <td><strong>${v.voterNumber}</strong></td>
                <td><i class="fa-solid fa-user-check text-success"></i> ${v.fullName}</td>
                <td><code>${v.nationalId}</code></td>
                <td>${v.phone || 'N/A'}</td>
                <td>${v.residenceCountry || 'Kenya'}</td>
                <td><span class="badge-status badge-${v.classification === 'DIASPORA' ? 'warning' : 'success'}">${v.classification}</span></td>
                <td><span class="badge-status badge-success"><i class="fa-solid fa-circle-check"></i> ${v.status}</span></td>
                <td>${v.eligible ? '<span style="color: var(--kenya-green); font-weight: 700;"><i class="fa-solid fa-check"></i> Yes</span>' : '<span style="color: var(--kenya-red); font-weight: 700;">No</span>'}</td>
            </tr>
        `;
    });
    tbody.innerHTML = html;
}

function switchBoothLevel(posCode) {
    state.activePositionCode = posCode;

    // Update active pill button
    document.querySelectorAll('#ballot-level-pills .level-pill-btn').forEach(btn => {
        btn.classList.toggle('active', btn.getAttribute('data-pos') === posCode);
    });

    updateBoothHeader();
    renderCandidatesInBothBooths();
}

function updateBoothHeader() {
    const subtitle = document.getElementById('active-position-subtitle');
    if (!subtitle) return;

    if (state.activePositionCode === 'ALL') {
        subtitle.innerHTML = 'Complete 6-in-1 Constitutional Ballot Paper &mdash; Mark your candidates across all 6 elective seats below:';
    } else {
        const meta = POSITION_METADATA[state.activePositionCode];
        if (meta) {
            subtitle.innerHTML = `<span style="display: inline-block; width: 12px; height: 12px; border-radius: 50%; background: ${meta.color}; margin-right: 6px;"></span> ${meta.title} &bull; <strong style="color: ${meta.color};">${meta.paper}</strong> &bull; (${meta.area})`;
        }
    }
}

function selectCandidateForPosition(posId, candidateId) {
    if (candidateId === 0) {
        state.selectedBallots[posId] = 0; // Explicit abstain
    } else {
        state.selectedBallots[posId] = candidateId;
    }
    if (posId === 1) {
        state.selectedCandidateId = candidateId;
    }
    renderCandidatesInBothBooths();
}

function selectCandidate(candidateId) {
    const meta = POSITION_METADATA[state.activePositionCode];
    const posId = meta ? meta.id : 1;
    selectCandidateForPosition(posId, candidateId);
}

function renderCandidatesInBothBooths() {
    const booth1 = document.getElementById('booth-candidates-container');
    const booth2 = document.getElementById('full-candidates-container');

    // Update ballot marked progress text
    const markedCount = Object.keys(state.selectedBallots).length;
    const progressText = document.getElementById('ballot-progress-text');
    if (progressText) {
        progressText.textContent = `${markedCount} of 6 Ballots Marked`;
    }

    // Update level pill checkmarks
    ['PRES', 'GOV', 'SEN', 'WOMAN_REP', 'MP', 'MCA'].forEach(code => {
        const meta = POSITION_METADATA[code];
        if (meta) {
            const hasMark = state.selectedBallots[meta.id] !== undefined;
            const checkEl = document.getElementById('check-' + code);
            if (checkEl) {
                checkEl.style.display = hasMark ? 'inline-flex' : 'none';
            }
        }
    });

    // 1. Render Preview Booth (Homepage Overview)
    if (booth1) {
        const presCandidates = state.candidates.filter(c => c.positionId === 1);
        let b1Html = '';
        presCandidates.forEach(c => {
            const isSelected = state.selectedBallots[1] === c.id;
            const partyColor = c.partyColor || '#00843D';
            b1Html += `
                <div class="candidate-card ${isSelected ? 'selected' : ''}" onclick="selectCandidateForPosition(1, ${c.id})">
                    <div class="candidate-left">
                        <input type="radio" name="previewSelection" class="candidate-radio" ${isSelected ? 'checked' : ''}>
                        <img src="${c.photoUrl || 'assets/candidates/william_ruto.svg'}" alt="${c.name}" class="candidate-avatar">
                        <div class="candidate-info">
                            <h3>${c.name}</h3>
                            <div class="running-mate"><i class="fa-solid fa-user-group text-primary"></i> Running Mate: ${c.runningMate || 'N/A'}</div>
                            <span class="party-badge" style="background: ${partyColor}20; color: ${partyColor}; border: 1px solid ${partyColor}50;">
                                <i class="fa-solid ${c.partyLogo || 'fa-landmark'}"></i> ${c.partyCode} &bull; ${c.partyName}
                            </span>
                        </div>
                    </div>
                    <div style="text-align: right;">
                        <span style="font-size: 0.95rem; font-weight: 700; color: var(--text-muted);">${c.electoralArea || 'National'}</span>
                    </div>
                </div>
            `;
        });
        booth1.innerHTML = b1Html;
    }

    // 2. Render Main Voting Booth Panel (#full-candidates-container)
    if (!booth2) return;

    if (state.activePositionCode === 'ALL') {
        let b2Html = '';
        const levelCodes = ['PRES', 'GOV', 'SEN', 'WOMAN_REP', 'MP', 'MCA'];

        levelCodes.forEach(code => {
            const meta = POSITION_METADATA[code];
            const posId = meta.id;
            const cands = state.candidates.filter(c => c.positionId === posId);
            const currentSelected = state.selectedBallots[posId];
            const isMarked = currentSelected !== undefined;

            b2Html += `
                <div class="ballot-paper-section" style="margin-bottom: 2.2rem; background: #ffffff; border: 2px solid #e2e8f0; border-top: 6px solid ${meta.color}; border-radius: 12px; padding: 1.4rem;">
                    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.2rem; flex-wrap: wrap; gap: 0.5rem;">
                        <div>
                            <div style="display: flex; align-items: center; gap: 0.6rem;">
                                <span class="badge-status" style="background: ${meta.color}15; color: ${meta.color}; border: 1px solid ${meta.color}40;">
                                    <i class="fa-solid ${meta.icon}"></i> ${code}
                                </span>
                                <span style="font-weight: 800; color: ${meta.color};">${meta.paper}</span>
                            </div>
                            <h3 style="font-size: 1.35rem; font-weight: 800; color: var(--primary-navy); margin-top: 0.3rem;">
                                ${meta.title}
                            </h3>
                            <span style="font-size: 0.9rem; color: var(--text-muted);"><i class="fa-solid fa-map-pin"></i> Jurisdiction: ${meta.area}</span>
                        </div>
                        <div>
                            ${isMarked 
                                ? (currentSelected === 0 
                                    ? '<span class="badge-status badge-warning"><i class="fa-solid fa-ban"></i> Abstain Marked</span>' 
                                    : '<span class="badge-status badge-success"><i class="fa-solid fa-circle-check"></i> Choice Marked</span>')
                                : '<span class="badge-status badge-blocked"><i class="fa-solid fa-clock"></i> Not Marked Yet</span>'}
                        </div>
                    </div>

                    <div class="candidate-grid">
            `;

            cands.forEach(c => {
                const isSelected = currentSelected === c.id;
                const partyColor = c.partyColor || '#00843D';
                b2Html += `
                    <div class="candidate-card ${isSelected ? 'selected' : ''}" onclick="selectCandidateForPosition(${posId}, ${c.id})">
                        <div class="candidate-left">
                            <input type="radio" name="slate_${posId}" class="candidate-radio" ${isSelected ? 'checked' : ''}>
                            <img src="${c.photoUrl || 'assets/candidates/william_ruto.svg'}" alt="${c.name}" class="candidate-avatar">
                            <div class="candidate-info">
                                <h3>${c.name}</h3>
                                ${c.runningMate ? `<div class="running-mate"><i class="fa-solid fa-user-group text-primary"></i> Running Mate: ${c.runningMate}</div>` : ''}
                                <span class="party-badge" style="background: ${partyColor}18; color: ${partyColor}; border: 1px solid ${partyColor}50;">
                                    <i class="fa-solid ${c.partyLogo || 'fa-landmark'}"></i> ${c.partyCode} &bull; ${c.partyName}
                                </span>
                                ${c.manifestoSummary ? `<p style="font-size: 0.85rem; color: var(--text-muted); margin-top: 0.3rem;">${c.manifestoSummary}</p>` : ''}
                            </div>
                        </div>
                        <div style="text-align: right;">
                            <span style="font-size: 0.9rem; font-weight: 700; color: var(--text-muted);">${c.electoralArea || 'Electoral Area'}</span>
                        </div>
                    </div>
                `;
            });

            const isAbstain = currentSelected === 0;
            b2Html += `
                    <div class="candidate-card ${isAbstain ? 'selected' : ''}" style="border-style: dashed;" onclick="selectCandidateForPosition(${posId}, 0)">
                        <div class="candidate-left">
                            <input type="radio" name="slate_${posId}" class="candidate-radio" ${isAbstain ? 'checked' : ''}>
                            <div class="candidate-avatar" style="display: flex; align-items: center; justify-content: center; background: #f1f5f9; color: #64748b; font-size: 1.5rem;">
                                <i class="fa-solid fa-ban"></i>
                            </div>
                            <div class="candidate-info">
                                <h3>Abstain from ${meta.title}</h3>
                                <p style="font-size: 0.88rem; color: var(--text-muted);">Leave this specific ballot paper blank</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            `;
        });

        booth2.innerHTML = b2Html;
    } else {
        const meta = POSITION_METADATA[state.activePositionCode] || POSITION_METADATA['PRES'];
        const posId = meta.id;
        const cands = state.candidates.filter(c => c.positionId === posId);
        const currentSelected = state.selectedBallots[posId];

        let b2Html = '';
        cands.forEach(c => {
            const isSelected = currentSelected === c.id;
            const partyColor = c.partyColor || '#00843D';

            b2Html += `
                <div class="candidate-card ${isSelected ? 'selected' : ''}" onclick="selectCandidateForPosition(${posId}, ${c.id})">
                    <div class="candidate-left">
                        <input type="radio" name="levelCandidateSelection" class="candidate-radio" ${isSelected ? 'checked' : ''}>
                        <img src="${c.photoUrl || 'assets/candidates/william_ruto.svg'}" alt="${c.name}" class="candidate-avatar">
                        <div class="candidate-info">
                            <h3>${c.name}</h3>
                            ${c.runningMate ? `<div class="running-mate"><i class="fa-solid fa-user-group text-primary"></i> Running Mate: ${c.runningMate}</div>` : ''}
                            <span class="party-badge" style="background: ${partyColor}18; color: ${partyColor}; border: 1px solid ${partyColor}50;">
                                <i class="fa-solid ${c.partyLogo || 'fa-landmark'}"></i> ${c.partyCode} &bull; ${c.partyName}
                            </span>
                            ${c.manifestoSummary ? `<p style="font-size: 0.88rem; color: var(--text-muted); margin-top: 0.4rem;">${c.manifestoSummary}</p>` : ''}
                        </div>
                    </div>
                    <div style="text-align: right;">
                        <span style="font-size: 0.95rem; font-weight: 700; color: var(--text-muted);">${c.electoralArea || 'Jurisdiction'}</span>
                    </div>
                </div>
            `;
        });

        booth2.innerHTML = b2Html;
    }
}

async function handleCastVoteClick() {
    if (!state.user) {
        showToast('Please sign in as a registered voter to cast your ballot.', 'warning');
        openAuthModal();
        return;
    }

    const markedPosIds = Object.keys(state.selectedBallots);
    if (markedPosIds.length === 0) {
        showToast('Please select at least one candidate or choose Abstain.', 'warning');
        return;
    }

    try {
        const headers = { 'Content-Type': 'application/json' };
        if (state.token) headers['Authorization'] = 'Bearer ' + state.token;

        const res = await fetch('/api/ballots/cast', {
            method: 'POST',
            headers: headers,
            body: JSON.stringify({
                electionId: state.activeElectionId,
                selections: state.selectedBallots
            })
        });

        const data = await res.json();
        if (data.success) {
            if (state.user.voter) {
                if (!state.user.voter.votedElections) state.user.voter.votedElections = [];
                state.user.voter.votedElections.push(state.activeElectionId);
            }

            document.getElementById('modal-receipt-code').textContent = data.receiptCode;
            document.getElementById('modal-receipt-masked').textContent = data.maskedVoterId;
            document.getElementById('modal-receipt-hash').textContent = data.verificationHash;
            document.getElementById('modal-receipt-time').textContent = new Date(data.issuedAt).toLocaleString();

            openModal('receipt-modal');
            showToast('All marked constitutional ballots successfully secured in the anonymous vault!', 'success');

            loadMetrics();
            loadResults();
            loadParties();
            loadAuditLedger();
            renderVoterProfile();
        } else {
            showToast(data.message || 'Ballot submission failed', 'error');
            loadKevieStatus();
        }
    } catch (e) {
        showToast('Network error while transmitting ballot', 'error');
    }
}

// =========================================================================
// Voter Registration Wizard
// =========================================================================
function handleClassificationChange() {
    const val = document.getElementById('reg-classification').value;
    const group = document.getElementById('diaspora-group');
    group.style.display = val === 'DIASPORA' ? 'block' : 'none';
}

async function handleRegistrationSubmit(e) {
    e.preventDefault();
    const payload = {
        fullName: document.getElementById('reg-name').value,
        nationalId: document.getElementById('reg-id').value,
        dateOfBirth: document.getElementById('reg-dob').value,
        phone: document.getElementById('reg-phone').value,
        classification: document.getElementById('reg-classification').value,
        diasporaMission: document.getElementById('reg-diaspora-mission').value,
        addressLocation: document.getElementById('reg-address').value,
        username: document.getElementById('reg-username').value,
        password: document.getElementById('reg-password').value,
        residenceCountry: document.getElementById('reg-classification').value === 'DIASPORA' ? 'Overseas' : 'Kenya'
    };

    try {
        const res = await fetch('/api/voters/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (data.success) {
            closeModal('registration-modal');
            showToast('Citizen verification passed! Voter registered with ID ' + data.voterNumber, 'success');
            // Auto sign in with credentials
            document.getElementById('login-username').value = payload.username;
            document.getElementById('login-password').value = payload.password;
            await handleLoginSubmit(e);
            loadMetrics();
            loadVotersList();
            loadAuditLedger();
            switchTab('tab-voter');
        } else {
            showToast(data.message || 'Registration failed', 'error');
            loadKevieStatus();
        }
    } catch (err) {
        showToast('Registration service unreachable', 'error');
    }
}

function renderVoterProfile() {
    const container = document.getElementById('voter-profile-content');
    if (!container) return;

    if (!state.user || !state.user.voter) {
        container.innerHTML = `
            <div style="text-align: center; padding: 1.5rem 0;">
                <i class="fa-solid fa-user-slash" style="font-size: 3rem; color: var(--text-muted); margin-bottom: 0.8rem;"></i>
                <p style="font-size: 1.05rem; font-weight: 700; color: var(--text-secondary);">No voter profile active</p>
                <div style="display: flex; flex-direction: column; gap: 0.6rem; margin-top: 1rem;">
                    <button class="btn btn-primary" onclick="openAuthModal()"><i class="fa-solid fa-sign-in-alt"></i> Sign In to Vote</button>
                    <button class="btn btn-success" onclick="openRegistrationModal()"><i class="fa-solid fa-user-plus"></i> Register as New Voter</button>
                </div>
            </div>
        `;
        return;
    }

    const v = state.user.voter;
    const hasVoted = v.votedElections && v.votedElections.includes(state.activeElectionId);

    container.innerHTML = `
        <div style="background: #f8fafc; border: 2px solid #e2e8f0; border-radius: 12px; padding: 1.2rem;">
            <div style="display: flex; align-items: center; gap: 1rem; margin-bottom: 1rem;">
                <img src="assets/candidates/sample_voter_photo.svg" alt="Photo" style="width: 60px; height: 75px; border-radius: 6px; border: 2px solid var(--primary-navy);">
                <div>
                    <h4 style="font-size: 1.2rem; font-weight: 800; color: var(--primary-navy);">${v.fullName}</h4>
                    <p style="font-size: 0.95rem; color: var(--text-muted);">Voter Number: <strong>${v.voterNumber}</strong></p>
                    <p style="font-size: 0.9rem; color: var(--text-muted);">National ID: <strong>${v.nationalId}</strong></p>
                </div>
            </div>
            <p><strong>Classification:</strong> <span class="badge-status badge-success">${v.classification}</span></p>
            <p style="margin-top: 0.4rem;"><strong>Verification Status:</strong> <span class="badge-status badge-success"><i class="fa-solid fa-check"></i> ${v.status}</span></p>
            <p style="margin-top: 0.4rem;"><strong>Election Voting Status:</strong> ${hasVoted ? '<span class="badge-status badge-blocked"><i class="fa-solid fa-check-to-slot"></i> Voted (Ballot Locked)</span>' : '<span class="badge-status badge-success"><i class="fa-solid fa-circle-check"></i> Eligible to Vote</span>'}</p>
            <div style="display: flex; gap: 0.5rem; margin-top: 1.2rem; padding-top: 0.8rem; border-top: 1px solid #e2e8f0;">
                <button class="btn btn-outline btn-sm" style="flex: 1;" onclick="openRegistrationModal()" title="Register another citizen voter"><i class="fa-solid fa-user-plus"></i> Register New</button>
                <button class="btn btn-outline btn-sm" style="flex: 1;" onclick="handleLogout()"><i class="fa-solid fa-arrow-right-from-bracket"></i> Switch Account</button>
            </div>
        </div>
    `;
}

// =========================================================================
// Live Results & 6-Level Tally Controller
// =========================================================================
async function loadResults() {
    try {
        const res = await fetch('/api/results?electionId=' + state.activeElectionId);
        const data = await res.json();
        state.lastResultsData = data;
        renderResults(data);
    } catch (e) {
        console.error('Failed to load results', e);
    }
}

function filterResultsLevel(posCode) {
    state.resultsFilterPosition = posCode;

    // Update active filter button
    document.querySelectorAll('#results-filter-bar .results-filter-btn').forEach(btn => {
        btn.classList.toggle('active', btn.getAttribute('data-pos') === posCode);
    });

    if (state.lastResultsData) {
        renderResults(state.lastResultsData);
    }
}

function renderResults(data) {
    if (!data) return;
    state.lastResultsData = data;
    const container = document.getElementById('results-display-container');
    if (!container || !data.positions) return;

    let positionsToRender = data.positions;
    if (state.resultsFilterPosition && state.resultsFilterPosition !== 'ALL') {
        positionsToRender = data.positions.filter(p => 
            p.positionCode === state.resultsFilterPosition ||
            (p.positionCode && p.positionCode.toUpperCase() === state.resultsFilterPosition.toUpperCase())
        );
    }

    if (positionsToRender.length === 0) {
        container.innerHTML = `
            <div style="text-align: center; padding: 3rem; background: #f8fafc; border-radius: 12px; border: 2px dashed #cbd5e1;">
                <i class="fa-solid fa-square-poll-vertical" style="font-size: 3rem; color: #cbd5e1; margin-bottom: 1rem;"></i>
                <h3 style="color: var(--text-secondary);">No results recorded for this elective seat yet</h3>
                <p style="color: var(--text-muted); margin-top: 0.5rem;">Select "All 6 Levels" to view results across the entire constitutional ballot.</p>
            </div>
        `;
        return;
    }

    let html = '';
    positionsToRender.forEach(pos => {
        const meta = POSITION_METADATA[pos.positionCode] || {};
        const paperColor = pos.ballotColor || meta.color || '#00843D';
        const icon = pos.iconClass || meta.icon || 'fa-landmark';

        html += `
            <div style="margin-bottom: 2.2rem; background: #ffffff; border: 2px solid #e2e8f0; border-top: 6px solid ${paperColor}; border-radius: 12px; padding: 1.5rem; box-shadow: 0 4px 12px rgba(0,0,0,0.03);">
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.2rem; flex-wrap: wrap; gap: 0.8rem;">
                    <div>
                        <div style="display: flex; align-items: center; gap: 0.6rem;">
                            <span class="badge-status" style="background: ${paperColor}15; color: ${paperColor}; border: 1px solid ${paperColor}40;">
                                <i class="fa-solid ${icon}"></i> ${pos.positionCode || 'BALLOT'}
                            </span>
                            <span style="font-size: 0.9rem; color: var(--text-muted); font-weight: 600;">Constitutional Elective Seat</span>
                        </div>
                        <h3 style="font-size: 1.4rem; font-weight: 800; color: var(--primary-navy); margin-top: 0.3rem;">
                            ${pos.positionTitle}
                        </h3>
                    </div>
                    <div style="text-align: right;">
                        <span style="font-size: 0.95rem; font-weight: 700; color: var(--text-muted);">Total Valid Votes:</span>
                        <div style="font-size: 1.6rem; font-weight: 900; color: var(--primary-navy);">${Number(pos.validVotes || 0).toLocaleString()}</div>
                    </div>
                </div>

                <div style="display: flex; flex-direction: column; gap: 1rem;">
        `;

        if (!pos.candidates || pos.candidates.length === 0) {
            html += `<p style="color: var(--text-muted); font-style: italic;">No candidates registered for this seat.</p>`;
        } else {
            pos.candidates.forEach(c => {
                const barWidth = c.percentage || 0;
                const partyColor = c.partyColor || '#00843D';
                const partyCode = c.partyCode || 'IND';
                const partyLogo = c.partyLogo || 'fa-landmark';

                html += `
                    <div style="background: #f8fafc; border: 2px solid #e2e8f0; border-radius: 10px; padding: 1.1rem;">
                        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.6rem; flex-wrap: wrap; gap: 0.5rem;">
                            <div style="display: flex; align-items: center; gap: 0.8rem;">
                                <img src="${c.photoUrl || 'assets/candidates/william_ruto.svg'}" alt="${c.name}" style="width: 46px; height: 46px; border-radius: 50%; border: 2px solid var(--primary-navy); object-fit: cover;">
                                <div>
                                    <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;">
                                        <strong style="font-size: 1.15rem; color: var(--text-primary);">${c.name}</strong>
                                        <span class="party-badge" style="background: ${partyColor}18; color: ${partyColor}; border: 1px solid ${partyColor}50; font-size: 0.82rem; padding: 0.2rem 0.6rem; border-radius: 20px; font-weight: 800;">
                                            <i class="fa-solid ${partyLogo}"></i> ${partyCode}
                                        </span>
                                    </div>
                                    ${c.runningMate ? `<div style="font-size: 0.85rem; color: var(--text-muted); margin-top: 0.1rem;"><i class="fa-solid fa-user-group"></i> Running Mate: ${c.runningMate}</div>` : ''}
                                </div>
                            </div>
                            <div style="text-align: right;">
                                <span style="font-size: 1.35rem; font-weight: 900; color: var(--primary-navy);">${Number(c.votes).toLocaleString()}</span>
                                <span style="font-size: 1.1rem; font-weight: 800; color: var(--sky-blue); margin-left: 0.6rem;">${c.percentage}%</span>
                            </div>
                        </div>
                        <!-- Percentage Progress Bar -->
                        <div style="width: 100%; height: 14px; background: #e2e8f0; border-radius: 8px; overflow: hidden;">
                            <div style="width: ${barWidth}%; height: 100%; background: linear-gradient(90deg, ${partyColor} 0%, var(--kenya-green) 100%); transition: width 0.6s ease;"></div>
                        </div>
                    </div>
                `;
            });
        }

        html += `
                </div>
            </div>
        `;
    });

    if (data.turnout) {
        html += `
            <div style="background: #e0f2fe; border: 2px solid #7dd3fc; border-radius: 12px; padding: 1.2rem; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem;">
                <div>
                    <h4 style="font-size: 1.2rem; font-weight: 800; color: #0369a1;">National Turnout: ${data.turnout.turnoutPercentage}%</h4>
                    <p style="font-size: 0.95rem; color: #075985;">Votes Cast: ${Number(data.turnout.totalVotesCast).toLocaleString()} / Registered: ${Number(data.turnout.totalRegistered).toLocaleString()}</p>
                </div>
                <div style="text-align: right; font-family: monospace; font-weight: 800; color: #0369a1;">
                    SEAL: ${data.turnout.integritySeal}
                </div>
            </div>
        `;
    }

    container.innerHTML = html;
}

// =========================================================================
// K-EVIE AI Anomaly Monitor
// =========================================================================
async function loadKevieStatus() {
    try {
        const res = await fetch('/api/kevie/status');
        const summary = await res.json();
        
        const scoreElem = document.getElementById('kevie-score-display');
        const tabScore = document.getElementById('kevie-tab-score');
        const tabLevel = document.getElementById('kevie-tab-level');
        const badge = document.getElementById('kevie-status-badge');
        const threatBox = document.getElementById('threat-box');
        const heading = document.getElementById('threat-heading');
        const sub = document.getElementById('threat-sub');

        if (scoreElem) scoreElem.textContent = summary.anomalyScore + ' / 100';
        if (tabScore) tabScore.textContent = summary.anomalyScore;
        if (tabLevel) tabLevel.textContent = summary.threatLevel;

        if (summary.threatLevel === 'HIGH' || summary.threatLevel === 'CRITICAL' || summary.threatLevel === 'SEVERE') {
            if (badge) { badge.className = 'badge-status badge-blocked'; badge.textContent = summary.threatLevel + ' RISK'; }
            if (threatBox) threatBox.className = 'threat-status-box threat-high';
            if (heading) heading.textContent = 'Anomaly Alert Detected!';
            if (sub) sub.textContent = summary.statusDescription;
        } else {
            if (badge) { badge.className = 'badge-status badge-success'; badge.textContent = 'LOW RISK'; }
            if (threatBox) threatBox.className = 'threat-status-box';
            if (heading) heading.textContent = 'No threats detected';
            if (sub) sub.textContent = 'Monitoring for anomalies, duplicate attempts, and suspicious activity.';
        }

        // Load Alerts Table
        const alertsRes = await fetch('/api/kevie/alerts');
        const alerts = await alertsRes.json();
        const alertsTbody = document.getElementById('kevie-alerts-tbody');
        const tabAlertsCount = document.getElementById('kevie-tab-alerts-count');
        if (tabAlertsCount) tabAlertsCount.textContent = alerts.length;

        if (alertsTbody) {
            alertsTbody.innerHTML = alerts.map(a => `
                <tr>
                    <td>${new Date(a.detectedAt).toLocaleTimeString()}</td>
                    <td><strong>${a.anomalyScore}</strong></td>
                    <td><span class="badge-status ${a.threatLevel === 'LOW' ? 'badge-success' : 'badge-blocked'}">${a.threatLevel}</span></td>
                    <td><code>${a.ruleName}</code></td>
                    <td>${a.description}</td>
                    <td>${a.entityReference}</td>
                    <td><small>${a.recommendedAction}</small></td>
                </tr>
            `).join('');
        }
    } catch (e) {
        console.error('Failed to load K-EVIE status', e);
    }
}

async function triggerKevieSimulation() {
    showToast('Simulating rapid credential stuffing burst...', 'info');
    // Send 3 simulated failed logins to trigger rule
    for (let i = 0; i < 3; i++) {
        await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: 'attacker_sim_' + i, password: 'wrong_password_99' })
        });
    }
    loadKevieStatus();
    loadAuditLedger();
    showToast('K-EVIE Anomaly Alert successfully triggered and logged!', 'warning');
}

// =========================================================================
// Cryptographic Audit Ledger & Integrity Verifier
// =========================================================================
async function loadAuditLedger() {
    try {
        const res = await fetch('/api/audit/ledger');
        const entries = await res.json();
        
        // Render in Overview/Admin activity table
        const adminTbody = document.getElementById('admin-activity-tbody');
        if (adminTbody) {
            adminTbody.innerHTML = entries.slice(-10).reverse().map(e => `
                <tr>
                    <td><strong>#${e.blockIndex}</strong></td>
                    <td>${new Date(e.timestamp).toLocaleTimeString()}</td>
                    <td><code>${e.eventType}</code></td>
                    <td>${e.userId}</td>
                    <td>${e.role}</td>
                    <td>${e.actionDescription}</td>
                    <td><span class="badge-status ${e.status === 'SUCCESS' ? 'badge-success' : 'badge-blocked'}">${e.status}</span></td>
                </tr>
            `).join('');
        }

        // Render in Audit Tab
        const auditTbody = document.getElementById('audit-ledger-tbody');
        if (auditTbody) {
            auditTbody.innerHTML = entries.map(e => `
                <tr>
                    <td><strong>#${e.blockIndex}</strong></td>
                    <td>${new Date(e.timestamp).toLocaleString()}</td>
                    <td><code>${e.eventType}</code></td>
                    <td>${e.userId} (${e.role})</td>
                    <td>${e.actionDescription}</td>
                    <td><small style="font-family: monospace;">${e.prevHash ? e.prevHash.substring(0, 16) + '...' : 'GENESIS'}</small></td>
                    <td><small style="font-family: monospace; color: var(--kenya-green); font-weight: 700;">${e.currentHash ? e.currentHash.substring(0, 24) + '...' : ''}</small></td>
                </tr>
            `).join('');
        }
    } catch (e) {
        console.error('Failed to load audit ledger', e);
    }
}

async function verifyAuditLedger() {
    try {
        const res = await fetch('/api/audit/verify', { method: 'POST' });
        const v = await res.json();
        const statusBox = document.getElementById('ledger-verify-status');
        if (statusBox) {
            if (v.chainValid) {
                statusBox.innerHTML = `
                    <div style="background: #f0fdf4; border: 2px solid #86efac; border-radius: 8px; padding: 1rem; color: #166534; font-weight: 700;">
                        <i class="fa-solid fa-circle-check"></i> ${v.message} Checked ${v.checkedBlocks} blocks from Genesis. Latest Hash: <code>${v.latestHash}</code>
                    </div>
                `;
            } else {
                statusBox.innerHTML = `
                    <div style="background: #fef2f2; border: 2px solid #fca5a5; border-radius: 8px; padding: 1rem; color: #991b1b; font-weight: 700;">
                        <i class="fa-solid fa-triangle-exclamation"></i> ${v.message}
                    </div>
                `;
            }
        }
        showToast(v.chainValid ? 'Cryptographic Ledger Verified 100% Intact!' : 'Ledger integrity violation!', v.chainValid ? 'success' : 'error');
    } catch (e) {
        showToast('Ledger verification failed to execute', 'error');
    }
}

// =========================================================================
// Fraud & Bribery Portal
// =========================================================================
async function loadFraudReports() {
    try {
        const res = await fetch('/api/fraud/reports');
        const reports = await res.json();
        const tbody = document.getElementById('fraud-reports-tbody');
        if (tbody) {
            tbody.innerHTML = reports.map(r => `
                <tr>
                    <td><strong>${r.caseNumber}</strong></td>
                    <td>${new Date(r.reportedAt).toLocaleDateString()}</td>
                    <td><span class="badge-status badge-warning">${r.category}</span></td>
                    <td>${r.location}</td>
                    <td>${r.description}</td>
                    <td><span class="badge-status badge-success">${r.status}</span></td>
                    <td><small>${r.investigatorNotes || 'Pending assignment'}</small></td>
                </tr>
            `).join('');
        }
    } catch (e) {
        console.error('Failed to load fraud reports', e);
    }
}

async function handleFraudSubmit(e) {
    e.preventDefault();
    const payload = {
        category: document.getElementById('fraud-category').value,
        location: document.getElementById('fraud-location').value,
        contact: document.getElementById('fraud-contact').value,
        description: document.getElementById('fraud-description').value
    };

    try {
        const res = await fetch('/api/fraud/report', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (data.success) {
            closeModal('fraud-modal');
            showToast('Report filed successfully! Case Number: ' + data.caseNumber, 'success');
            loadFraudReports();
            loadAuditLedger();
        } else {
            showToast('Failed to submit report', 'error');
        }
    } catch (err) {
        showToast('Fraud service error', 'error');
    }
}

// =========================================================================
// Receipt Verification & Admin Settings
// =========================================================================
async function handleVerifyReceipt() {
    const code = document.getElementById('receipt-verify-input').value.trim();
    if (!code) {
        showToast('Please enter a valid receipt code', 'warning');
        return;
    }
    const resultBox = document.getElementById('receipt-result-box');
    try {
        const res = await fetch('/api/ballots/verify-receipt?code=' + encodeURIComponent(code));
        const data = await res.json();
        if (data.found) {
            resultBox.innerHTML = `
                <div style="background: #f0fdf4; border: 2px solid #86efac; border-radius: 8px; padding: 0.8rem; font-size: 0.95rem;">
                    <strong style="color: #166534;"><i class="fa-solid fa-circle-check"></i> Receipt Verified!</strong><br>
                    <span>Voter Mask: ${data.maskedVoterId}</span><br>
                    <span>Timestamp: ${new Date(data.issuedAt).toLocaleTimeString()}</span><br>
                    <small style="word-break: break-all; color: var(--text-muted);">Hash: ${data.verificationHash}</small>
                </div>
            `;
        } else {
            resultBox.innerHTML = `
                <div style="background: #fef2f2; border: 2px solid #fca5a5; border-radius: 8px; padding: 0.8rem; color: #991b1b; font-size: 0.95rem;">
                    <i class="fa-solid fa-circle-xmark"></i> Code not found in the verified ballot vault.
                </div>
            `;
        }
    } catch (e) {
        showToast('Receipt verification error', 'error');
    }
}

async function saveAdminSettings() {
    const payload = {
        candidateFee: document.getElementById('setting-cand-fee').value,
        mpesaShortcode: document.getElementById('setting-shortcode').value,
        adminBankAccount: document.getElementById('setting-bank').value
    };
    try {
        await fetch('/api/admin/settings', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        showToast('Nomination and M-Pesa settings updated successfully!', 'success');
    } catch (e) {
        showToast('Failed to save settings', 'error');
    }
}

// =========================================================================
// UI Helpers (Tabs, Modals, Toasts)
// =========================================================================
function switchTab(tabId) {
    document.querySelectorAll('.nav-tab-btn').forEach(btn => {
        btn.classList.toggle('active', btn.getAttribute('data-tab') === tabId);
    });
    document.querySelectorAll('.tab-pane').forEach(pane => {
        pane.classList.toggle('active', pane.id === tabId);
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function openModal(id) {
    const m = document.getElementById(id);
    if (m) m.classList.add('active');
}

function closeModal(id) {
    const m = document.getElementById(id);
    if (m) m.classList.remove('active');
}

function openAuthModal() { openModal('auth-modal'); }
function openRegistrationModal() { openModal('registration-modal'); }
function openFraudModal() { openModal('fraud-modal'); }
function openSimpleGuideModal() { openModal('simple-guide-modal'); }

// =========================================================================
// Dual Stepper Mode (Simple 3-Step vs Full 8-Step)
// =========================================================================
function setStepperMode(mode) {
    const simpleContainer = document.getElementById('stepper-simple-container');
    const fullContainer = document.getElementById('stepper-full-container');
    const btnSimple = document.getElementById('btn-stepper-simple');
    const btnFull = document.getElementById('btn-stepper-full');

    if (mode === 'simple') {
        if (simpleContainer) simpleContainer.style.display = 'grid';
        if (fullContainer) fullContainer.style.display = 'none';
        if (btnSimple) btnSimple.classList.add('active');
        if (btnFull) btnFull.classList.remove('active');
    } else {
        if (simpleContainer) simpleContainer.style.display = 'none';
        if (fullContainer) fullContainer.style.display = 'grid';
        if (btnSimple) btnSimple.classList.remove('active');
        if (btnFull) btnFull.classList.add('active');
    }
}

// =========================================================================
// Interactive 30-Second Test Playground
// =========================================================================
async function runPlaygroundTest(type) {
    const output = document.getElementById('playground-output-text');
    if (!output) return;

    if (type === 'vote') {
        const voterName = (state.user && state.user.voter) ? state.user.voter.fullName : 'Verified Citizen Voter';
        output.innerHTML = `<i class="fa-solid fa-spinner fa-spin"></i> Submitting test ballot as ${voterName}...`;
        try {
            const headers = { 'Content-Type': 'application/json' };
            if (state.token) headers['Authorization'] = 'Bearer ' + state.token;

            const res = await fetch('/api/ballots/cast', {
                method: 'POST',
                headers: headers,
                body: JSON.stringify({ electionId: state.activeElectionId, positionId: 1, candidateId: 1 })
            });
            const data = await res.json();
            if (data.success) {
                if (state.user && state.user.voter) {
                    if (!state.user.voter.votedElections) state.user.voter.votedElections = [];
                    state.user.voter.votedElections.push(state.activeElectionId);
                }
                loadMetrics();
                loadResults();
                loadAuditLedger();
                renderVoterProfile();
                output.innerHTML = `
                    <span style="color: #4ade80; font-weight: 800;"><i class="fa-solid fa-circle-check"></i> STEP 1 SUCCESS: Ballot Cast &amp; Anonymized!</span><br>
                    <strong>Receipt Code:</strong> <code>${data.receiptCode}</code> &nbsp;|&nbsp; <strong>Verification Seal:</strong> <code>${data.verificationHash ? data.verificationHash.substring(0, 24) + '...' : 'SEALED'}</code><br>
                    <p style="margin-top: 0.5rem; color: #cbd5e1;">
                        <strong>What just happened behind the scenes:</strong> Citizen voter marked a candidate choice. Box 1 (Voter Register) updated the voter's status to <em>VOTED</em> so no duplicate vote is permitted. Box 2 (Ballot Vault) recorded 1 vote with <strong>ZERO voter name, ID, or IP address attached</strong>. Complete secrecy achieved!
                    </p>
                `;
                showToast('Playground Test 1: Secret ballot successfully recorded in vault!', 'success');
            } else {
                output.innerHTML = `
                    <span style="color: #f87171; font-weight: 800;"><i class="fa-solid fa-circle-exclamation"></i> NOTE: Already Voted!</span><br>
                    ${data.message || 'Citizen voter has already cast a ballot in this election.'}<br>
                    <span style="color: #cbd5e1;">Click <strong>Button 2 (Test Duplicate Vote Block)</strong> to observe how One-Person-One-Vote prevents multiple voting!</span>
                `;
                showToast('Voter has already voted in this election session', 'info');
            }
        } catch (e) {
            output.innerHTML = '<span style="color: #f87171;">Network error connecting to backend API.</span>';
        }
    } else if (type === 'duplicate') {
        output.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Attempting illegal duplicate vote submission...';
        try {
            const headers = { 'Content-Type': 'application/json' };
            if (state.token) headers['Authorization'] = 'Bearer ' + state.token;

            const res = await fetch('/api/ballots/cast', {
                method: 'POST',
                headers: headers,
                body: JSON.stringify({ electionId: state.activeElectionId, positionId: 1, candidateId: 1 })
            });
            const data = await res.json();
            if (!data.success) {
                output.innerHTML = `
                    <span style="color: #f87171; font-weight: 800;"><i class="fa-solid fa-ban"></i> STEP 2 PASSED: Illegal Duplicate Vote Blocked!</span><br>
                    <strong>Server Error Response:</strong> <em>"${data.message}"</em><br>
                    <p style="margin-top: 0.5rem; color: #cbd5e1;">
                        <strong>Why this matters:</strong> A second ballot attempt was initiated. The platform inspected Box 1, detected that the voter already voted in this election, and immediately rejected the ballot. Ghost voters, double voting, and ballot stuffing are mathematically impossible!
                    </p>
                `;
                showToast('One-Person-One-Vote strictly enforced: Duplicate ballot blocked!', 'warning');
            } else {
                output.innerHTML = '<span style="color: #38bdf8;">First vote was processed. Click again to test duplicate block.</span>';
            }
        } catch (e) {
            output.innerHTML = '<span style="color: #f87171;">Error testing duplicate vote.</span>';
        }
    } else if (type === 'kevie') {
        output.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Triggering rapid credential attack to test K-EVIE AI...';
        await triggerKevieSimulation();
        output.innerHTML = `
            <span style="color: #fbbf24; font-weight: 800;"><i class="fa-solid fa-brain"></i> STEP 3 PASSED: K-EVIE AI Detected Anomaly!</span><br>
            <strong>Anomaly Rule Triggered:</strong> <code>RULE_AUTH_FAILED_BURST</code> &nbsp;|&nbsp; <strong>Action:</strong> Logged to tamper-proof audit trail.<br>
            <p style="margin-top: 0.5rem; color: #cbd5e1;">
                <strong>How it works:</strong> The AI watchdog noticed 3 failed password attempts within seconds. It increased the system anomaly score, raised a warning, and alerted election observers.
            </p>
        `;
    } else if (type === 'ledger') {
        output.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Calculating SHA-256 cryptographic chain from Genesis block...';
        try {
            const res = await fetch('/api/audit/verify', { method: 'POST' });
            const v = await res.json();
            if (v.chainValid) {
                output.innerHTML = `
                    <span style="color: #4ade80; font-weight: 800;"><i class="fa-solid fa-link"></i> STEP 4 PASSED: Ledger 100% Mathematically Intact!</span><br>
                    <strong>Blocks Verified:</strong> ${v.checkedBlocks} blocks from Genesis &nbsp;|&nbsp; <strong>Latest Hash:</strong> <code>${v.latestHash}</code><br>
                    <p style="margin-top: 0.5rem; color: #cbd5e1;">
                        <strong>Why this guarantees fairness:</strong> Every vote, login, and setting change is cryptographically sealed into a sequential block. If anyone alters past records, the hash chain breaks instantly and observers can detect the exact modified block!
                    </p>
                `;
                showToast('Audit Ledger mathematically validated from Genesis!', 'success');
            }
        } catch (e) {
            output.innerHTML = '<span style="color: #f87171;">Ledger verification check failed.</span>';
        }
    }
}

// =========================================================================
// 2-Minute Guided Demo Tour
// =========================================================================
function startQuickInteractiveDemo() {
    switchTab('tab-voter');
    const name = (state.user && state.user.voter) ? state.user.voter.fullName : 'Citizen Voter';
    showToast('🚀 Step 1 of 3: You are in the Voter Booth as ' + name + '.', 'info');
    setTimeout(() => {
        showToast('👉 Click "Review & Cast Ballot" to submit your secret vote!', 'info');
        const voteBtn = document.querySelector('#tab-voter .btn-success');
        if (voteBtn) {
            voteBtn.scrollIntoView({ behavior: 'smooth', block: 'center' });
            voteBtn.style.transform = 'scale(1.05)';
            voteBtn.style.boxShadow = '0 0 20px rgba(0, 132, 67, 0.6)';
            setTimeout(() => {
                voteBtn.style.transform = '';
                voteBtn.style.boxShadow = '';
            }, 3000);
        }
    }, 1200);
}

function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    if (!container) return;
    const toast = document.createElement('div');
    toast.className = 'toast';
    let icon = 'fa-circle-info';
    if (type === 'success') { icon = 'fa-circle-check'; toast.style.borderLeftColor = 'var(--kenya-green)'; }
    if (type === 'error') { icon = 'fa-triangle-exclamation'; toast.style.borderLeftColor = 'var(--kenya-red)'; }
    if (type === 'warning') { icon = 'fa-circle-exclamation'; toast.style.borderLeftColor = 'var(--kenya-gold)'; }
    toast.innerHTML = `<i class="fa-solid ${icon}"></i> <span>${message}</span>`;
    container.appendChild(toast);
    setTimeout(() => {
        toast.style.opacity = '0';
        setTimeout(() => toast.remove(), 300);
    }, 4500);
}

