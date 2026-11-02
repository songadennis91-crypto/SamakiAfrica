// Web Application State
let currentUser = null;
let failedAttempts = 0;
const MAX_ATTEMPTS = 2;
let electionActive = true;
let registrationFee = 0.0;
let candidateFee = 100.0;
let selectedPaymentMethod = 'M-Pesa';
let tempRegisterData = null;
let tempCandidateData = null;
let activePaymentType = 'voter'; // 'voter' or 'candidate'

// Strict Admin Session (In-memory, never auto-logged in across visits or logins)
let adminSessionToken = null;

// STK Push Polling & Timer State
let currentCheckoutId = null;
let stkPollInterval = null;
let stkCountdownInterval = null;
let stkTimeRemaining = 60;
let activeShortcode = "174379";

// DOM Elements
const navButtons = document.querySelectorAll('.nav-btn');
const tabs = document.querySelectorAll('.tab-content');
const alertContainer = document.getElementById('alert-container');
const voterBadge = document.getElementById('voter-badge');
const voterBadgeText = document.getElementById('voter-badge-text');
const logoutBtn = document.getElementById('logout-btn');

// Form Elements
const registerVoterForm = document.getElementById('register-voter-form');
const loginVoterForm = document.getElementById('login-voter-form');
const registerCandidateForm = document.getElementById('register-candidate-form');
const publicCandidateForm = document.getElementById('public-candidate-form');
const registerDepartmentForm = document.getElementById('register-department-form');
const refreshResultsBtn = document.getElementById('refresh-results-btn');

// View Containers
const authSection = document.getElementById('auth-section');
const votingBooth = document.getElementById('voting-booth');
const welcomeMessage = document.getElementById('welcome-message');
const voterDeptLabel = document.getElementById('voter-dept-label');
const votingCandidatesList = document.getElementById('voting-candidates-list');
const adminCandidatesTbody = document.getElementById('admin-candidates-tbody');
const adminNoCandidates = document.getElementById('admin-no-candidates');
const publicCandidatesSummary = document.getElementById('public-candidates-summary');
const candidateFeeSubtitle = document.getElementById('candidate-fee-subtitle');
const resultsBarsContainer = document.getElementById('results-bars-container');
const existingDeptsList = document.getElementById('existing-depts-list');
const regDepartmentSelect = document.getElementById('reg-department');
const candDepartmentSelect = document.getElementById('cand-department');
const publicCandDeptSelect = document.getElementById('public-cand-dept');

// System Settings Controls
const systemStatusBadge = document.getElementById('system-status-badge');
const systemStatusDot = document.getElementById('system-status-dot');
const systemStatusText = document.getElementById('system-status-text');
const toggleElectionBtn = document.getElementById('toggle-election-btn');
const adminClearVotesBtn = document.getElementById('admin-clear-votes-btn');
const resetSystemBtn = document.getElementById('reset-system-btn');
const resetResultsBtn = document.getElementById('reset-results-btn');

// Results stats
const statTotalVotes = document.getElementById('stat-total-votes');
const statLeader = document.getElementById('stat-leader');
const statCandidatesCount = document.getElementById('stat-candidates-count');

// Admin Modals & Monetization DOM Elements
const adminNavBtn = document.getElementById('admin-nav-btn');
const adminPortalTrigger = document.getElementById('admin-portal-trigger');
const adminLoginModal = document.getElementById('admin-login-modal');
const adminLoginForm = document.getElementById('admin-login-form');
const adminPasswordInput = document.getElementById('admin-password');
const closeAdminModalBtn = document.getElementById('close-admin-modal-btn');
const lockAdminBtn = document.getElementById('lock-admin-btn');

// Payment Modal DOM Elements (M-Pesa Send Money)
const paymentCheckoutModal = document.getElementById('payment-checkout-modal');
const closePaymentModalBtn = document.getElementById('close-payment-modal-btn');
const paymentProcessingStep = document.getElementById('payment-processing-step');
const paymentSuccessStep = document.getElementById('payment-success-step');
const promptRecipientDisplay = document.getElementById('prompt-recipient-display');
const promptTargetPhone = document.getElementById('prompt-target-phone');
const promptTargetAmount = document.getElementById('prompt-target-amount');
const promptCountdown = document.getElementById('prompt-countdown');
const stkPromptText = document.getElementById('stk-prompt-text');
const userPermitPin = document.getElementById('user-permit-pin');
const permitPaymentBtn = document.getElementById('permit-payment-btn');
const cancelPromptBtn = document.getElementById('cancel-prompt-btn');
const mpesaSmsReceipt = document.getElementById('mpesa-sms-receipt');
const paymentSuccessSubtitle = document.getElementById('payment-success-subtitle');

// Admin Monetization & Daraja Form Elements
const adminMonetizationForm = document.getElementById('admin-monetization-form');
const adminFeeInput = document.getElementById('admin-fee-input');
const adminCandFeeInput = document.getElementById('admin-cand-fee-input');
const adminPayoutMethod = document.getElementById('admin-payout-method');
const adminMpesaPayoutGroup = document.getElementById('admin-mpesa-payout-group');
const adminBankPayoutGroup = document.getElementById('admin-bank-payout-group');
const adminPayoutDetails = document.getElementById('admin-payout-details');
const adminBankName = document.getElementById('admin-bank-name');
const adminBankAccount = document.getElementById('admin-bank-account');
const adminBankAccName = document.getElementById('admin-bank-acc-name');
const adminMpesaMode = document.getElementById('admin-mpesa-mode');
const adminMpesaShortcode = document.getElementById('admin-mpesa-shortcode');
const adminMpesaTxntype = document.getElementById('admin-mpesa-txntype');
const adminMpesaPasskey = document.getElementById('admin-mpesa-passkey');
const adminMpesaKey = document.getElementById('admin-mpesa-key');
const adminMpesaSecret = document.getElementById('admin-mpesa-secret');
const adminNewPassword = document.getElementById('admin-new-password');
const testMpesaBtn = document.getElementById('test-mpesa-btn');
const testGatewayBtnText = document.getElementById('test-gateway-btn-text');

// Gateway & IntaSend DOM Elements
const adminPaymentGateway = document.getElementById('admin-payment-gateway');
const adminIntasendGroup = document.getElementById('admin-intasend-group');
const adminDarajaGroup = document.getElementById('admin-daraja-group');
const adminIntasendMode = document.getElementById('admin-intasend-mode');
const adminIntasendPublicKey = document.getElementById('admin-intasend-public-key');
const adminIntasendSecretKey = document.getElementById('admin-intasend-secret-key');

const adminEarningsVal = document.getElementById('admin-earnings-val');
const adminTransactionsTbody = document.getElementById('admin-transactions-tbody');
const adminNoTransactions = document.getElementById('admin-no-transactions');

// Initialize App
document.addEventListener('DOMContentLoaded', () => {
    setupNavigation();
    loadDepartments();
    loadCandidates();
    loadResults();
    checkExistingSession();
    updateElectionStatus();
    setupAdminAuth();
    setupPaymentCheckout();
});

// Toast System
function showToast(message, type = 'info') {
    const toast = document.createElement('div');
    toast.className = `alert-toast ${type}`;
    
    let iconClass = 'fa-circle-info';
    if (type === 'success') iconClass = 'fa-circle-check';
    if (type === 'error') iconClass = 'fa-triangle-exclamation';
    
    toast.innerHTML = `
        <i class="fa-solid ${iconClass}"></i>
        <span>${message}</span>
    `;
    
    toast.onclick = () => toast.remove();
    alertContainer.appendChild(toast);
    
    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateX(50px)';
        toast.style.transition = 'all 0.3s ease-out';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

// Helper to provide Admin Auth Headers
function getAdminHeaders() {
    const headers = { 'Content-Type': 'application/json' };
    if (adminSessionToken) {
        headers['Authorization'] = `Bearer ${adminSessionToken}`;
    }
    return headers;
}

// Lock Admin Panel immediately and require password
async function lockAdminPanel(showNotice = false) {
    if (adminSessionToken) {
        try {
            await fetch('/api/admin/logout', {
                method: 'POST',
                headers: { 'Authorization': `Bearer ${adminSessionToken}` }
            });
        } catch (e) {}
    }
    adminSessionToken = null;
    document.body.classList.remove('admin-authenticated');
    if (adminNavBtn) adminNavBtn.style.display = 'none';
    if (resetResultsBtn) resetResultsBtn.style.display = 'none';

    // Switch out of admin tab if active
    const activeTab = document.querySelector('.tab-content.active');
    if (activeTab && activeTab.id === 'admin-tab') {
        const voterTabBtn = document.querySelector('.nav-btn[data-tab="voter-tab"]');
        if (voterTabBtn) voterTabBtn.click();
    }

    if (showNotice) {
        showToast('🔒 Admin Panel locked.', 'info');
    }
}

// Tab Navigation
function setupNavigation() {
    navButtons.forEach(btn => {
        btn.addEventListener('click', (e) => {
            const targetTab = btn.getAttribute('data-tab');
            
            // STRICT ADMIN PROTECTION:
            // Admin tab cannot be accessed without an active session token!
            if (targetTab === 'admin-tab') {
                if (!adminSessionToken) {
                    e.preventDefault();
                    e.stopPropagation();
                    return;
                }
            }
            
            navButtons.forEach(b => b.classList.remove('active'));
            tabs.forEach(t => t.classList.remove('active'));
            
            btn.classList.add('active');
            document.getElementById(targetTab).classList.add('active');
            
            // Context triggers
            if (targetTab === 'admin-tab') {
                loadCandidates();
                loadAdminSettings();
            } else if (targetTab === 'candidate-tab') {
                loadCandidates();
                loadDepartments();
            } else if (targetTab === 'results-tab') {
                loadResults();
            } else if (targetTab === 'voter-tab') {
                if (currentUser) {
                    loadVotingCandidates();
                }
            }
        });
    });
}

// Check existing voter session
function checkExistingSession() {
    const saved = localStorage.getItem('votesphere_session');
    if (saved) {
        try {
            currentUser = JSON.parse(saved);
            updateUserUI();
        } catch (e) {
            localStorage.removeItem('votesphere_session');
        }
    }
}

// Submit Voter Registration
async function submitVoterRegistration(username, password, displayName, department, phone = '', checkoutRequestId = '', paymentMethod = 'M-Pesa Send Money') {
    try {
        const payload = { username, password, displayName, department, phone };
        if (checkoutRequestId) {
            payload.checkoutRequestId = checkoutRequestId;
        }
        if (paymentMethod) {
            payload.paymentMethod = paymentMethod;
            payload.paymentPhone = phone;
        }
        
        const res = await fetch('/api/register-voter', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        
        if (data.success) {
            showToast('✅ ' + data.message, 'success');
            registerVoterForm.reset();
            
            // Auto-fill login credentials for user convenience
            const loginUser = document.getElementById('login-username');
            const loginPass = document.getElementById('login-password');
            if (loginUser) loginUser.value = username;
            if (loginPass) loginPass.value = password;

            if (adminSessionToken) {
                loadAdminSettings(); // Refresh admin payout stats if active
            }
        } else {
            showToast(data.message || 'Registration failed', 'error');
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
}

// Register Voter Form Submit (M-Pesa Send Money Flow)
registerVoterForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('reg-username').value.trim();
    const password = document.getElementById('reg-password').value;
    const displayName = document.getElementById('reg-display-name').value.trim();
    const department = document.getElementById('reg-department').value;
    const regPhoneEl = document.getElementById('reg-phone');
    const phone = regPhoneEl ? regPhoneEl.value.trim() : '';

    if (!phone) {
        showToast('Please enter your M-Pesa phone number.', 'error');
        if (regPhoneEl) regPhoneEl.focus();
        return;
    }

    // Always require M-Pesa Send Money payment before registration completes!
    tempRegisterData = { username, password, displayName, department, phone };
    activePaymentType = 'voter';
    
    // Launch Send Money prompt
    const feeVal = registrationFee > 0 ? registrationFee : 50.0;
    await startMpesaSendMoneyFlow(phone, username, feeVal, 'voter');
});

// Register Candidate Form Submit (Public M-Pesa Send Money Flow)
if (publicCandidateForm) {
    publicCandidateForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const id = document.getElementById('public-cand-id').value.trim();
        const name = document.getElementById('public-cand-name').value.trim();
        const phone = document.getElementById('public-cand-phone').value.trim();
        const party = document.getElementById('public-cand-party').value.trim();
        const department = document.getElementById('public-cand-dept').value;

        if (!phone) {
            showToast('Please enter your M-Pesa phone number.', 'error');
            const phoneEl = document.getElementById('public-cand-phone');
            if (phoneEl) phoneEl.focus();
            return;
        }

        tempCandidateData = { id, name, party, department, phone };
        activePaymentType = 'candidate';

        const feeAmount = candidateFee > 0 ? candidateFee : 100.0;
        await startMpesaSendMoneyFlow(phone, name, feeAmount, 'candidate');
    });
}

// Submit Candidate Registration
async function submitCandidateRegistration(id, name, party, department, phone = '', checkoutRequestId = '') {
    try {
        const payload = { id, name, party, department, phone };
        if (checkoutRequestId) {
            payload.checkoutRequestId = checkoutRequestId;
        }

        const res = await fetch('/api/register-candidate', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const data = await res.json();

        if (data.success) {
            showToast('🏛️ ' + data.message, 'success');
            if (publicCandidateForm) publicCandidateForm.reset();
            await loadCandidates();
            await loadResults();

            if (adminSessionToken) {
                await loadAdminSettings();
            }
        } else {
            showToast(data.message || 'Candidate registration failed.', 'error');
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
}

// Login Voter Form Submit
loginVoterForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    
    // STRICT SECURITY: Whenever any voter login is performed, lock admin panel immediately!
    lockAdminPanel();

    if (failedAttempts >= MAX_ATTEMPTS) {
        showToast('❌ Login blocked! Too many failed attempts. Please contact admin.', 'error');
        return;
    }

    const username = document.getElementById('login-username').value.trim();
    const password = document.getElementById('login-password').value;

    try {
        const res = await fetch('/api/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });
        const data = await res.json();

        if (data.success) {
            currentUser = data.voter;
            failedAttempts = 0;
            localStorage.setItem('votesphere_session', JSON.stringify(currentUser));
            showToast(`🎉 Welcome back, ${currentUser.displayName}!`, 'success');
            updateUserUI();
            loginVoterForm.reset();
        } else {
            failedAttempts++;
            const attemptsLeft = MAX_ATTEMPTS - failedAttempts;
            if (attemptsLeft <= 0) {
                showToast('❌ Wrong credentials! Login blocked. Too many failed attempts.', 'error');
                loginVoterForm.querySelector('button[type="submit"]').disabled = true;
            } else {
                showToast(`❌ Wrong credentials! ${attemptsLeft} attempt(s) remaining.`, 'error');
            }
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
});

// Logout Voter
logoutBtn.addEventListener('click', () => {
    currentUser = null;
    failedAttempts = 0;
    localStorage.removeItem('votesphere_session');
    
    // STRICT SECURITY: Lock admin panel on voter logout as well
    lockAdminPanel();

    loginVoterForm.querySelector('button[type="submit"]').disabled = false;
    updateUserUI();
    showToast('Logged out successfully.', 'info');
});

// Update UI depending on current logged in user
function updateUserUI() {
    if (currentUser) {
        voterBadge.className = 'voter-status-badge authenticated';
        voterBadgeText.textContent = `${currentUser.displayName} (${currentUser.department})`;
        logoutBtn.style.display = 'inline-block';
        
        authSection.style.display = 'none';
        votingBooth.style.display = 'block';
        
        welcomeMessage.textContent = `Welcome, ${currentUser.displayName}!`;
        voterDeptLabel.textContent = currentUser.department;
        
        loadVotingCandidates();
    } else {
        voterBadge.className = 'voter-status-badge anonymous';
        voterBadgeText.textContent = 'Not Logged In';
        logoutBtn.style.display = 'none';
        
        authSection.style.display = 'grid';
        votingBooth.style.display = 'none';
    }
}

// Fetch and load candidates list in Admin Panel table
async function loadCandidates() {
    try {
        const res = await fetch('/api/candidates');
        const list = await res.json();
        
        adminCandidatesTbody.innerHTML = '';
        if (list.length === 0) {
            adminNoCandidates.style.display = 'flex';
        } else {
            adminNoCandidates.style.display = 'none';
            list.forEach(c => {
                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td><strong>${c.id}</strong></td>
                    <td>${c.name}</td>
                    <td><span class="party-tag">${c.party}</span></td>
                    <td><span class="badge badge-success"><i class="fa-solid fa-building"></i> ${c.department}</span></td>
                    <td style="font-family: monospace; font-size: 12px; color: var(--secondary);">${c.phone ? c.phone : '<span style="color: var(--text-muted);">N/A</span>'}</td>
                `;
                adminCandidatesTbody.appendChild(tr);
            });
        }

        // Also update Candidate Portal directory summary
        if (publicCandidatesSummary) {
            publicCandidatesSummary.innerHTML = '';
            if (list.length === 0) {
                publicCandidatesSummary.innerHTML = '<div style="font-size: 12px; color: var(--text-muted); padding: 8px 0;"><i class="fa-solid fa-circle-info"></i> No candidates registered yet. Be the first to register!</div>';
            } else {
                list.forEach(c => {
                    const item = document.createElement('div');
                    item.style.cssText = 'background: rgba(255, 255, 255, 0.03); border: 1px solid var(--border-color); border-radius: 8px; padding: 10px 14px; display: flex; align-items: center; justify-content: space-between; gap: 8px;';
                    item.innerHTML = `
                        <div>
                            <div style="font-weight: 700; color: #fff; font-size: 13px;">${c.name} <span style="font-size: 11px; color: var(--text-muted); font-weight: normal;">(${c.id})</span></div>
                            <div style="font-size: 11px; color: var(--text-muted); margin-top: 2px;">
                                <i class="fa-solid fa-flag text-secondary"></i> ${c.party} &bull; <i class="fa-solid fa-building"></i> ${c.department}
                                ${c.phone ? `&bull; <span style="font-family: monospace; color: var(--secondary);">${c.phone}</span>` : ''}
                            </div>
                        </div>
                        <span class="badge badge-success" style="font-size: 11px; font-weight: 700; background: rgba(16, 185, 129, 0.15); color: var(--success);"><i class="fa-solid fa-check-circle"></i> Nominated</span>
                    `;
                    publicCandidatesSummary.appendChild(item);
                });
            }
        }

        statCandidatesCount.textContent = list.length;
    } catch (err) {
        console.error('Failed to load candidates list:', err);
    }
}

// Fetch and load departments list
async function loadDepartments() {
    try {
        const res = await fetch('/api/departments');
        const list = await res.json();
        
        const prevRegVal = regDepartmentSelect.value;
        const prevCandVal = candDepartmentSelect.value;
        const prevPublicCandVal = publicCandDeptSelect ? publicCandDeptSelect.value : '';
        
        regDepartmentSelect.innerHTML = '<option value="" disabled selected>Select Department</option>';
        candDepartmentSelect.innerHTML = '<option value="" disabled selected>Select Department</option>';
        if (publicCandDeptSelect) {
            publicCandDeptSelect.innerHTML = '<option value="" disabled selected>Select Department</option>';
        }
        existingDeptsList.innerHTML = '';
        
        list.forEach(dept => {
            const optV = document.createElement('option');
            optV.value = dept;
            optV.textContent = dept;
            regDepartmentSelect.appendChild(optV);
            
            const optC = document.createElement('option');
            optC.value = dept;
            optC.textContent = dept;
            candDepartmentSelect.appendChild(optC);

            if (publicCandDeptSelect) {
                const optP = document.createElement('option');
                optP.value = dept;
                optP.textContent = dept;
                publicCandDeptSelect.appendChild(optP);
            }
            
            const badge = document.createElement('span');
            badge.className = 'badge badge-primary';
            badge.innerHTML = `<i class="fa-solid fa-building"></i> ${dept}`;
            existingDeptsList.appendChild(badge);
        });
        
        if (list.includes(prevRegVal)) {
            regDepartmentSelect.value = prevRegVal;
        }
        if (list.includes(prevCandVal)) {
            candDepartmentSelect.value = prevCandVal;
        }
        if (publicCandDeptSelect && list.includes(prevPublicCandVal)) {
            publicCandDeptSelect.value = prevPublicCandVal;
        }
    } catch (err) {
        console.error('Failed to load departments list:', err);
    }
}

// Register Department (Protected)
registerDepartmentForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const name = document.getElementById('dept-name').value.trim();

    try {
        const res = await fetch('/api/register-department', {
            method: 'POST',
            headers: getAdminHeaders(),
            body: JSON.stringify({ name })
        });

        if (res.status === 401) {
            lockAdminPanel(true);
            return;
        }

        const data = await res.json();
        if (data.success) {
            showToast('✅ Department registered successfully!', 'success');
            registerDepartmentForm.reset();
            await loadDepartments();
        } else {
            showToast(data.message || 'Registration failed', 'error');
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
});

// Register Candidate (Protected Admin)
registerCandidateForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('cand-id').value.trim();
    const name = document.getElementById('cand-name').value.trim();
    const candPhoneEl = document.getElementById('cand-phone');
    const phone = candPhoneEl ? candPhoneEl.value.trim() : '';
    const party = document.getElementById('cand-party').value.trim();
    const department = document.getElementById('cand-department').value;

    try {
        const res = await fetch('/api/register-candidate', {
            method: 'POST',
            headers: getAdminHeaders(),
            body: JSON.stringify({ id, name, party, department, phone })
        });

        if (res.status === 401) {
            lockAdminPanel(true);
            return;
        }

        const data = await res.json();
        if (data.success) {
            showToast('✅ Candidate registered successfully!', 'success');
            registerCandidateForm.reset();
            loadCandidates();
        } else {
            showToast(data.message || 'Registration failed', 'error');
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
});

// Fetch and load voting candidates list in Voting Booth
async function loadVotingCandidates() {
    if (!currentUser) return;
    
    try {
        const res = await fetch('/api/candidates');
        const list = await res.json();
        
        votingCandidatesList.innerHTML = '';
        
        list.forEach(c => {
            const card = document.createElement('div');
            card.className = 'candidate-vote-card';
            
            const isVotedForThis = currentUser.voted && currentUser.votedForId === c.id;
            if (isVotedForThis) {
                card.classList.add('voted-for');
            }
            
            card.innerHTML = `
                <div class="card-header-flex">
                    <div class="candidate-avatar">
                        <i class="fa-solid fa-user-tie"></i>
                    </div>
                    ${isVotedForThis ? '<span class="badge badge-success"><i class="fa-solid fa-circle-check"></i> Your Choice</span>' : ''}
                </div>
                <div class="candidate-info-block">
                    <h4>${c.name}</h4>
                    <span class="party-tag"><i class="fa-solid fa-flag"></i> ${c.party}</span>
                </div>
                <div class="candidate-dept-tag">
                    <i class="fa-solid fa-building"></i> ${c.department}
                </div>
                <div class="vote-actions">
                    <button class="btn btn-primary btn-block vote-btn" 
                            data-id="${c.id}" 
                            ${(currentUser.voted || !electionActive) ? 'disabled' : ''}>
                        <i class="fa-solid fa-check-to-slot"></i> ${(currentUser.voted) ? 'Voting Closed' : (!electionActive ? 'Election Closed' : 'Vote for Candidate')}
                    </button>
                </div>
            `;
            votingCandidatesList.appendChild(card);
        });
        
        const voteBtns = votingCandidatesList.querySelectorAll('.vote-btn');
        voteBtns.forEach(btn => {
            btn.addEventListener('click', async () => {
                const candidateId = btn.getAttribute('data-id');
                await castVote(candidateId);
            });
        });
    } catch (err) {
        showToast('Failed to load voting candidates list', 'error');
    }
}

// Cast Vote
async function castVote(candidateId) {
    if (!currentUser) return;

    try {
        const res = await fetch('/api/vote', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: currentUser.username, candidateId })
        });
        const data = await res.json();

        if (data.success) {
            showToast('🎉 Vote cast successfully! Thank you for participating.', 'success');
            
            currentUser.voted = true;
            currentUser.votedForId = candidateId;
            localStorage.setItem('votesphere_session', JSON.stringify(currentUser));
            
            updateUserUI();
            loadResults();
        } else {
            showToast(data.message || 'Failed to submit vote', 'error');
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
}

// Fetch and load live results
async function loadResults() {
    try {
        const res = await fetch('/api/results');
        const list = await res.json();
        
        resultsBarsContainer.innerHTML = '';
        const totalVotes = list.reduce((acc, c) => acc + c.votes, 0);
        statTotalVotes.textContent = totalVotes;
        
        let leaderName = 'N/A';
        let maxVotes = 0;
        list.forEach(c => {
            if (c.votes > maxVotes) {
                maxVotes = c.votes;
                leaderName = c.name;
            } else if (c.votes === maxVotes && maxVotes > 0) {
                leaderName = 'Tie';
            }
        });
        statLeader.textContent = leaderName;

        if (list.length === 0) {
            resultsBarsContainer.innerHTML = `
                <div class="no-data-msg">
                    <i class="fa-solid fa-chart-line"></i> No candidates registered to aggregate results.
                </div>
            `;
            return;
        }

        list.forEach(c => {
            const pct = totalVotes > 0 ? ((c.votes / totalVotes) * 100).toFixed(1) : '0.0';
            const resultRow = document.createElement('div');
            resultRow.className = 'result-row';
            resultRow.innerHTML = `
                <div class="result-row-labels">
                    <div>
                        <span class="result-cand-name">${c.name}</span>
                        <span class="result-cand-meta">(${c.party} • ${c.department})</span>
                    </div>
                    <div>
                        <span class="result-votes-count">${c.votes} vote(s)</span>
                        <span class="result-votes-pct text-secondary">${pct}%</span>
                    </div>
                </div>
                <div class="progress-track">
                    <div class="progress-fill" style="width: ${pct}%"></div>
                </div>
            `;
            resultsBarsContainer.appendChild(resultRow);
        });
    } catch (err) {
        console.error('Failed to load results:', err);
    }
}

refreshResultsBtn.addEventListener('click', () => {
    loadResults();
    showToast('Live results refreshed successfully.', 'success');
});

// Update System Election Status
async function updateElectionStatus() {
    try {
        const res = await fetch('/api/system-status');
        const data = await res.json();
        electionActive = data.electionActive;
        registrationFee = data.registrationFee || 0.0;
        candidateFee = data.candidateFee !== undefined ? data.candidateFee : 100.0;
        
        const regForm = document.getElementById('register-voter-form');
        if (regForm) {
            const regCard = regForm.closest('.card');
            if (regCard) {
                const regSubtitle = regCard.querySelector('.card-subtitle');
                if (regSubtitle) {
                    const feeVal = registrationFee > 0 ? registrationFee : 50.0;
                    regSubtitle.innerHTML = `Register to participate. <span class="badge badge-success" style="background: rgba(16, 185, 129, 0.15); color: var(--success); margin-left: 4px; font-weight: 700; border: 1px solid rgba(16, 185, 129, 0.3);"><i class="fa-solid fa-money-bill-transfer"></i> Fee: KES ${feeVal.toFixed(2)} (Send Money)</span>`;
                }
            }
        }

        if (candidateFeeSubtitle) {
            const cFee = candidateFee > 0 ? candidateFee : 100.0;
            candidateFeeSubtitle.innerHTML = `Register as a candidate. <span class="badge badge-success" style="background: rgba(16, 185, 129, 0.15); color: var(--success); margin-left: 4px; font-weight: 700; border: 1px solid rgba(16, 185, 129, 0.3);"><i class="fa-solid fa-money-bill-transfer"></i> Fee: KES ${cFee.toFixed(2)} (Send Money)</span>`;
        }
        
        if (systemStatusBadge && systemStatusDot && systemStatusText && toggleElectionBtn) {
            if (electionActive) {
                systemStatusBadge.className = 'voter-status-badge authenticated';
                systemStatusText.textContent = 'Elections Open';
                systemStatusDot.style.backgroundColor = 'var(--success)';
                systemStatusDot.style.boxShadow = '0 0 8px var(--success)';
                toggleElectionBtn.className = 'btn btn-danger-outline btn-block';
                toggleElectionBtn.innerHTML = '<i class="fa-solid fa-power-off"></i> Close Election';
            } else {
                systemStatusBadge.className = 'voter-status-badge anonymous';
                systemStatusText.textContent = 'Elections Closed';
                systemStatusDot.style.backgroundColor = 'var(--danger)';
                systemStatusDot.style.boxShadow = '0 0 8px var(--danger)';
                toggleElectionBtn.className = 'btn btn-success btn-block';
                toggleElectionBtn.innerHTML = '<i class="fa-solid fa-power-off"></i> Open Election';
            }
        }
        
        if (currentUser) {
            loadVotingCandidates();
        }
    } catch (err) {
        console.error('Failed to update election status:', err);
    }
}

// Toggle Election Status (Protected)
if (toggleElectionBtn) {
    toggleElectionBtn.addEventListener('click', async () => {
        try {
            const res = await fetch('/api/toggle-election', {
                method: 'POST',
                headers: getAdminHeaders()
            });
            if (res.status === 401) {
                lockAdminPanel(true);
                return;
            }
            const data = await res.json();
            if (data.success) {
                showToast(`Election status updated!`, 'success');
                await updateElectionStatus();
            }
        } catch (err) {
            showToast('Error connecting to backend server', 'error');
        }
    });
}

// Clear Votes (Protected)
async function clearVotesAndRestart() {
    try {
        const res = await fetch('/api/clear-votes', {
            method: 'POST',
            headers: getAdminHeaders()
        });
        if (res.status === 401) {
            lockAdminPanel(true);
            return;
        }
        const data = await res.json();
        
        if (data.success) {
            showToast('🎉 Election reset! All vote tallies cleared.', 'success');
            if (currentUser) {
                currentUser.voted = false;
                currentUser.votedForId = null;
                localStorage.setItem('votesphere_session', JSON.stringify(currentUser));
                updateUserUI();
            }
            await loadCandidates();
            await loadResults();
        } else {
            showToast(data.message || 'Failed to clear votes', 'error');
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
}

if (adminClearVotesBtn) {
    adminClearVotesBtn.addEventListener('click', async () => {
        if (confirm('Are you sure you want to clear all cast votes and start a new election? This cannot be undone.')) {
            await clearVotesAndRestart();
        }
    });
}

if (resetResultsBtn) {
    resetResultsBtn.addEventListener('click', async () => {
        if (confirm('Are you sure you want to reset the election results and clear all votes?')) {
            await clearVotesAndRestart();
        }
    });
}

// Reset Entire System (Protected)
if (resetSystemBtn) {
    resetSystemBtn.addEventListener('click', async () => {
        if (confirm('⚠️ WARNING: This will completely wipe all candidates, voters, and custom departments, and reset the system to factory defaults. Are you absolutely sure?')) {
            try {
                const res = await fetch('/api/reset-system', {
                    method: 'POST',
                    headers: getAdminHeaders()
                });
                if (res.status === 401) {
                    lockAdminPanel(true);
                    return;
                }
                const data = await res.json();
                
                if (data.success) {
                    showToast('💥 System fully reset to defaults.', 'success');
                    currentUser = null;
                    localStorage.removeItem('votesphere_session');
                    updateUserUI();
                    
                    await loadDepartments();
                    await loadCandidates();
                    await loadResults();
                    await updateElectionStatus();
                } else {
                    showToast(data.message || 'Failed to reset system', 'error');
                }
            } catch (err) {
                showToast('Error connecting to backend server', 'error');
            }
        }
    });
}

// Setup Stealth Admin Authentication triggers & submission
function setupAdminAuth() {
    // Helper to open admin login modal
    window.openAdminLoginModal = function() {
        if (adminPasswordInput) adminPasswordInput.value = '';
        if (adminLoginModal) adminLoginModal.style.display = 'flex';
        if (adminPasswordInput) setTimeout(() => adminPasswordInput.focus(), 150);
    };

    // 1. Secret URL Trigger: Check for ?admin or #admin on page load
    try {
        const urlParams = new URLSearchParams(window.location.search);
        if (urlParams.has('admin') || urlParams.has('manage') || window.location.hash === '#admin') {
            window.openAdminLoginModal();
            try {
                history.replaceState(null, '', window.location.pathname);
            } catch (e) {}
        }
    } catch (e) {}

    // 2. Secret Keyboard Shortcut: Ctrl + Shift + A (or Cmd + Shift + A)
    document.addEventListener('keydown', (e) => {
        if ((e.ctrlKey || e.metaKey) && e.shiftKey && (e.key === 'A' || e.key === 'a')) {
            e.preventDefault();
            window.openAdminLoginModal();
        }
    });

    // 3. Secret Multi-Click: 4 quick clicks on the VoteSphere logo
    let logoClicks = 0;
    let logoTimer = null;
    const logo = document.querySelector('.logo');
    if (logo) {
        logo.addEventListener('click', () => {
            logoClicks++;
            if (logoTimer) clearTimeout(logoTimer);
            logoTimer = setTimeout(() => { logoClicks = 0; }, 1500);
            if (logoClicks >= 4) {
                logoClicks = 0;
                clearTimeout(logoTimer);
                window.openAdminLoginModal();
            }
        });
    }

    // Lock Admin Panel button inside admin header
    if (lockAdminBtn) {
        lockAdminBtn.addEventListener('click', () => {
            lockAdminPanel(true);
        });
    }

    // Modal Close button
    if (closeAdminModalBtn) {
        closeAdminModalBtn.addEventListener('click', () => {
            if (adminLoginModal) adminLoginModal.style.display = 'none';
        });
    }

    // Admin login form submit handler
    if (adminLoginForm) {
        adminLoginForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const password = adminPasswordInput.value.trim();

            try {
                const res = await fetch('/api/admin/login', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ password })
                });
                const data = await res.json();

                if (data.success) {
                    adminSessionToken = data.token;
                    document.body.classList.add('admin-authenticated');
                    if (adminLoginModal) adminLoginModal.style.display = 'none';
                    showToast('🔑 Admin authenticated! Admin Panel unlocked.', 'success');
                    
                    // Reveal Admin controls dynamically
                    if (adminNavBtn) {
                        adminNavBtn.style.display = 'inline-flex';
                    }
                    if (resetResultsBtn) {
                        resetResultsBtn.style.display = 'inline-flex';
                    }

                    // Activate Admin Tab
                    navButtons.forEach(b => b.classList.remove('active'));
                    tabs.forEach(t => t.classList.remove('active'));
                    
                    if (adminNavBtn) adminNavBtn.classList.add('active');
                    const adminTabEl = document.getElementById('admin-tab');
                    if (adminTabEl) adminTabEl.classList.add('active');
                    
                    loadCandidates();
                    loadAdminSettings();
                } else {
                    showToast(data.message || 'Invalid admin password.', 'error');
                }
            } catch (err) {
                showToast('Error verifying credentials with server', 'error');
            }
        });
    }
}

function stopStkPollingAndTimer() {
    if (stkPollInterval) {
        clearInterval(stkPollInterval);
        stkPollInterval = null;
    }
    if (stkCountdownInterval) {
        clearInterval(stkCountdownInterval);
        stkCountdownInterval = null;
    }
}

// Initiate M-Pesa Send Money Flow
async function startMpesaSendMoneyFlow(phone, username, requestedAmount = null, type = 'voter') {
    stopStkPollingAndTimer();
    activePaymentType = type;

    let feeAmount;
    if (requestedAmount !== null && requestedAmount !== undefined && requestedAmount > 0) {
        feeAmount = requestedAmount;
    } else {
        feeAmount = type === 'candidate' 
            ? (candidateFee > 0 ? candidateFee : 100.0)
            : (registrationFee > 0 ? registrationFee : 50.0);
    }
    
    // Open payment modal directly to Send Money prompt
    if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'flex';
    if (paymentProcessingStep) paymentProcessingStep.style.display = 'block';
    if (paymentSuccessStep) paymentSuccessStep.style.display = 'none';

    if (promptTargetPhone) promptTargetPhone.textContent = phone;
    if (promptTargetAmount) promptTargetAmount.textContent = `KES ${feeAmount.toFixed(2)}`;
    if (userPermitPin) {
        userPermitPin.value = '';
        setTimeout(() => userPermitPin.focus(), 250);
    }

    try {
        // Trigger STK Push / Send Money Request on server
        const res = await fetch('/api/mpesa/stkpush', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                phone: phone,
                amount: feeAmount.toString(),
                username: username
            })
        });

        const data = await res.json();
        if (!data.success) {
            showToast(data.message || 'Failed to dispatch M-Pesa prompt', 'error');
            if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'none';
            return;
        }

        currentCheckoutId = data.checkoutRequestId;
        const recipientName = data.recipientName || 'DENNIS';
        const recipientPhone = data.recipientPhone || '0796687221';
        const displayPhone = data.phone || phone;

        if (promptRecipientDisplay) {
            promptRecipientDisplay.textContent = `${recipientName} (${recipientPhone})`;
        }
        if (promptTargetPhone) {
            promptTargetPhone.textContent = displayPhone;
        }
        if (promptTargetAmount) {
            promptTargetAmount.textContent = `KES ${feeAmount.toFixed(2)}`;
        }
        if (stkPromptText) {
            stkPromptText.innerHTML = `Please check your phone (<strong>${displayPhone}</strong>). An M-Pesa prompt has been dispatched to pay <strong>KES ${feeAmount.toFixed(2)}</strong> to <strong>${recipientName}</strong>. Enter your PIN on your phone.`;
        }

        showToast(`📲 Prompt sent to ${displayPhone}! Check your phone to enter PIN.`, 'info');

        // Start 60-second countdown
        stkTimeRemaining = 60;
        if (promptCountdown) promptCountdown.textContent = `${stkTimeRemaining}s`;

        stkCountdownInterval = setInterval(() => {
            stkTimeRemaining--;
            if (promptCountdown) promptCountdown.textContent = `${stkTimeRemaining}s`;
            if (stkTimeRemaining <= 0) {
                stopStkPollingAndTimer();
                showToast('M-Pesa prompt timed out. Please try again.', 'error');
                if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'none';
            }
        }, 1000);

        // Poll Safaricom query status every 2.5 seconds (for real Daraja phone STK confirmation)
        stkPollInterval = setInterval(async () => {
            if (!currentCheckoutId) return;
            try {
                const qRes = await fetch('/api/mpesa/query', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ checkoutRequestId: currentCheckoutId })
                });
                const qData = await qRes.json();

                if (qData.success && qData.status === 'COMPLETED') {
                    stopStkPollingAndTimer();
                    onPaymentSuccess(qData.receipt, qData.message, recipientName, recipientPhone, feeAmount);
                } else if (qData.status === 'FAILED') {
                    stopStkPollingAndTimer();
                    showToast(qData.message || 'Payment cancelled on phone', 'error');
                    if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'none';
                }
            } catch (err) {
                console.warn('STK Query poll error:', err);
            }
        }, 2500);

    } catch (err) {
        showToast('Error connecting to M-Pesa gateway', 'error');
        if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'none';
    }
}

// Payment Success Transition Handler
function onPaymentSuccess(receiptNumber, message, recipientName, recipientPhone, amount) {
    if (paymentProcessingStep) paymentProcessingStep.style.display = 'none';
    if (paymentSuccessStep) paymentSuccessStep.style.display = 'block';

    const defaultFee = activePaymentType === 'candidate' ? (candidateFee > 0 ? candidateFee : 100.0) : (registrationFee > 0 ? registrationFee : 50.0);
    const feeVal = amount ? amount : defaultFee;
    const recName = recipientName || 'DENNIS';
    const recPhone = recipientPhone || '0796687221';
    
    const now = new Date();
    const dateStr = `${now.getDate()}/${now.getMonth() + 1}/${now.getFullYear().toString().slice(-2)}`;
    const timeStr = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

    const smsText = message || `${receiptNumber} Confirmed. Ksh${feeVal.toFixed(2)} sent to ${recName} ${recPhone} on ${dateStr} at ${timeStr}. Real money received!`;
    if (mpesaSmsReceipt) {
        mpesaSmsReceipt.innerHTML = `
            <div style="font-weight: 700; color: var(--success); margin-bottom: 6px;"><i class="fa-solid fa-check-circle"></i> SAFARICOM M-PESA RECEIPT</div>
            <div>${smsText}</div>
            <div style="margin-top: 8px; font-size: 11px; color: var(--text-muted);">Allocated fee sent to Dennis. System balance updated.</div>
        `;
    }

    if (paymentSuccessSubtitle) {
        paymentSuccessSubtitle.textContent = activePaymentType === 'candidate'
            ? '💰 Money received! Finalizing candidate nomination...'
            : '💰 Money received! Activating voter account and signing you in...';
    }

    showToast(`🎉 ${receiptNumber} Confirmed! Money sent to ${recName}.`, 'success');

    setTimeout(async () => {
        if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'none';
        if (userPermitPin) userPermitPin.value = '';

        if (activePaymentType === 'candidate' && tempCandidateData) {
            const { id, name, party, department, phone } = tempCandidateData;
            await submitCandidateRegistration(id, name, party, department, phone, currentCheckoutId);
            tempCandidateData = null;
            currentCheckoutId = null;
        } else if (tempRegisterData) {
            const { username, password, displayName, department, phone } = tempRegisterData;
            await submitVoterRegistration(username, password, displayName, department, phone, currentCheckoutId, 'M-Pesa Send Money');
            tempRegisterData = null;
            currentCheckoutId = null;
        }
    }, 2200);
}

// Setup payment checkout modal and PIN confirmation triggers
function setupPaymentCheckout() {
    // Modal close button
    if (closePaymentModalBtn) {
        closePaymentModalBtn.addEventListener('click', () => {
            stopStkPollingAndTimer();
            if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'none';
            tempRegisterData = null;
            tempCandidateData = null;
            currentCheckoutId = null;
        });
    }

    // Cancel prompt button inside processing screen
    if (cancelPromptBtn) {
        cancelPromptBtn.addEventListener('click', () => {
            stopStkPollingAndTimer();
            if (paymentCheckoutModal) paymentCheckoutModal.style.display = 'none';
            tempRegisterData = null;
            tempCandidateData = null;
            currentCheckoutId = null;
            showToast('M-Pesa Send Money prompt cancelled.', 'info');
        });
    }

    // Enter key submits PIN
    if (userPermitPin) {
        userPermitPin.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') {
                e.preventDefault();
                if (permitPaymentBtn) permitPaymentBtn.click();
            }
        });
    }

    // "Send Money (Confirm PIN)" Button Handler
    if (permitPaymentBtn) {
        permitPaymentBtn.addEventListener('click', async () => {
            if (!currentCheckoutId) {
                showToast('No active checkout request. Please try again.', 'error');
                return;
            }
            const pin = userPermitPin ? userPermitPin.value.trim() : '';
            if (!pin || pin.length < 4) {
                showToast('Please enter your 4-digit M-Pesa PIN.', 'error');
                if (userPermitPin) userPermitPin.focus();
                return;
            }

            try {
                permitPaymentBtn.disabled = true;
                permitPaymentBtn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Confirming with M-Pesa...';

                const res = await fetch('/api/mpesa/permit', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ checkoutRequestId: currentCheckoutId, pin: pin })
                });
                const data = await res.json();
                permitPaymentBtn.disabled = false;
                permitPaymentBtn.innerHTML = '<i class="fa-solid fa-paper-plane"></i> Send Money (Confirm PIN)';

                if (data.success) {
                    stopStkPollingAndTimer();
                    onPaymentSuccess(data.receipt, data.message, data.recipientName, data.recipientPhone, data.amount);
                } else {
                    showToast(data.message || 'Could not verify PIN', 'error');
                }
            } catch (err) {
                permitPaymentBtn.disabled = false;
                permitPaymentBtn.innerHTML = '<i class="fa-solid fa-paper-plane"></i> Send Money (Confirm PIN)';
                showToast('Error verifying PIN with server', 'error');
            }
        });
    }
}

// Load current payout configuration, Daraja keys, and logs
async function loadAdminSettings() {
    if (!adminSessionToken) return;

    try {
        const res = await fetch('/api/admin/settings', {
            headers: getAdminHeaders()
        });

        if (res.status === 401) {
            lockAdminPanel(true);
            return;
        }

        const data = await res.json();
        if (data.success) {
            if (adminFeeInput) adminFeeInput.value = data.registrationFee;
            if (adminCandFeeInput) adminCandFeeInput.value = data.candidateFee !== undefined ? data.candidateFee : 100.0;
            if (adminPayoutDetails) adminPayoutDetails.value = data.payoutDetails || '';
            if (adminEarningsVal) adminEarningsVal.textContent = `KES ${data.adminEarnings.toFixed(2)}`;

            if (adminPaymentGateway) {
                adminPaymentGateway.value = data.paymentGateway || 'INTASEND';
                updateGatewayUI(data.paymentGateway || 'INTASEND');
            }
            if (adminIntasendMode) adminIntasendMode.value = data.intasendMode || 'LIVE';
            if (adminIntasendPublicKey) adminIntasendPublicKey.value = data.intasendPublicKey || '';
            if (adminIntasendSecretKey) adminIntasendSecretKey.value = data.intasendSecretKey || '';

            if (adminPayoutMethod) {
                adminPayoutMethod.value = data.payoutMethod || 'M-Pesa';
                if (data.payoutMethod === 'Bank Account') {
                    if (adminBankPayoutGroup) adminBankPayoutGroup.style.display = 'block';
                    if (adminMpesaPayoutGroup) adminMpesaPayoutGroup.style.display = 'none';
                } else {
                    if (adminBankPayoutGroup) adminBankPayoutGroup.style.display = 'none';
                    if (adminMpesaPayoutGroup) adminMpesaPayoutGroup.style.display = 'block';
                }
            }
            if (adminBankName) adminBankName.value = data.adminBankName || 'National Bank';
            if (adminBankAccount) adminBankAccount.value = data.adminBankAccount || '4522 4103 3495 0005';
            if (adminBankAccName) adminBankAccName.value = data.adminBankAccName || 'Dennis';

            if (adminMpesaMode) adminMpesaMode.value = data.mpesaMode || 'LIVE';
            if (adminMpesaShortcode) {
                adminMpesaShortcode.value = data.mpesaShortcode || '174379';
                activeShortcode = data.mpesaShortcode || '174379';
            }
            if (adminMpesaTxntype) adminMpesaTxntype.value = data.mpesaTransactionType || 'CustomerPayBillOnline';
            if (adminMpesaPasskey) adminMpesaPasskey.value = data.mpesaPasskey || '';
            if (adminMpesaKey) adminMpesaKey.value = data.mpesaConsumerKey || '';
            if (adminMpesaSecret) adminMpesaSecret.value = data.mpesaConsumerSecret || '';

            if (adminTransactionsTbody) {
                adminTransactionsTbody.innerHTML = '';
                if (data.transactions.length === 0) {
                    if (adminNoTransactions) adminNoTransactions.style.display = 'flex';
                } else {
                    if (adminNoTransactions) adminNoTransactions.style.display = 'none';
                    data.transactions.sort((a, b) => b.timestamp - a.timestamp);
                    data.transactions.forEach(t => {
                        const tr = document.createElement('tr');
                        tr.innerHTML = `
                            <td style="padding: 8px; font-size: 13px; text-align: left;">
                                <strong>${t.username}</strong>
                                ${t.phone ? `<span style="display: block; font-size: 11px; color: var(--text-muted); font-family: monospace;">${t.phone}</span>` : ''}
                            </td>
                            <td style="padding: 8px; font-size: 13px; color: var(--secondary); text-align: left; font-weight: 600;">KES ${t.amount.toFixed(2)}</td>
                            <td style="padding: 8px; font-size: 13px; text-align: left;"><span class="party-tag" style="padding: 2px 6px; font-size: 11px;">${t.method}</span></td>
                        `;
                        adminTransactionsTbody.appendChild(tr);
                    });
                }
            }
        }
    } catch (err) {
        console.error('Failed to load admin settings details:', err);
    }
}

// Toggle gateway settings view
function updateGatewayUI(gateway) {
    const isIntasend = (gateway === 'INTASEND');
    if (adminIntasendGroup) adminIntasendGroup.style.display = isIntasend ? 'block' : 'none';
    if (adminDarajaGroup) adminDarajaGroup.style.display = isIntasend ? 'none' : 'block';
    if (testGatewayBtnText) {
        testGatewayBtnText.textContent = isIntasend ? 'Test IntaSend API' : 'Test Daraja API';
    }
}

if (adminPaymentGateway) {
    adminPaymentGateway.addEventListener('change', () => {
        updateGatewayUI(adminPaymentGateway.value);
    });
}

// Toggle payout method fields on change
if (adminPayoutMethod) {
    adminPayoutMethod.addEventListener('change', () => {
        if (adminPayoutMethod.value === 'Bank Account') {
            if (adminBankPayoutGroup) adminBankPayoutGroup.style.display = 'block';
            if (adminMpesaPayoutGroup) adminMpesaPayoutGroup.style.display = 'none';
        } else {
            if (adminBankPayoutGroup) adminBankPayoutGroup.style.display = 'none';
            if (adminMpesaPayoutGroup) adminMpesaPayoutGroup.style.display = 'block';
        }
    });
}

// Save monetization & Gateway settings on form submit (Protected)
if (adminMonetizationForm) {
    adminMonetizationForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        
        const payload = {
            registrationFee: adminFeeInput.value.trim(),
            candidateFee: adminCandFeeInput ? adminCandFeeInput.value.trim() : '100',
            payoutMethod: adminPayoutMethod ? adminPayoutMethod.value : 'M-Pesa',
            payoutDetails: adminPayoutDetails ? adminPayoutDetails.value.trim() : '',
            adminBankName: adminBankName ? adminBankName.value.trim() : 'National Bank',
            adminBankAccount: adminBankAccount ? adminBankAccount.value.trim() : '4522 4103 3495 0005',
            adminBankAccName: adminBankAccName ? adminBankAccName.value.trim() : 'Dennis',
            paymentGateway: adminPaymentGateway ? adminPaymentGateway.value : 'INTASEND',
            intasendMode: adminIntasendMode ? adminIntasendMode.value : 'LIVE',
            intasendPublicKey: adminIntasendPublicKey ? adminIntasendPublicKey.value.trim() : '',
            intasendSecretKey: adminIntasendSecretKey ? adminIntasendSecretKey.value.trim() : '',
            mpesaMode: adminMpesaMode ? adminMpesaMode.value : 'LIVE',
            mpesaShortcode: adminMpesaShortcode ? adminMpesaShortcode.value.trim() : '',
            mpesaTransactionType: adminMpesaTxntype ? adminMpesaTxntype.value : 'CustomerPayBillOnline',
            mpesaPasskey: adminMpesaPasskey ? adminMpesaPasskey.value.trim() : '',
            mpesaConsumerKey: adminMpesaKey ? adminMpesaKey.value.trim() : '',
            mpesaConsumerSecret: adminMpesaSecret ? adminMpesaSecret.value.trim() : '',
            adminPassword: adminNewPassword ? adminNewPassword.value.trim() : ''
        };

        try {
            const res = await fetch('/api/admin/settings', {
                method: 'POST',
                headers: getAdminHeaders(),
                body: JSON.stringify(payload)
            });

            if (res.status === 401) {
                lockAdminPanel(true);
                return;
            }

            const data = await res.json();
            if (data.success) {
                showToast('⚙️ Settings & Payment Gateway configuration saved successfully!', 'success');
                if (adminNewPassword && adminNewPassword.value.trim()) {
                    showToast('🔑 Admin password has been updated.', 'info');
                    adminNewPassword.value = '';
                }
                await loadAdminSettings();
                await updateElectionStatus();
            } else {
                showToast(data.message || 'Failed to update settings', 'error');
            }
        } catch (err) {
            showToast('Error syncing settings with server', 'error');
        }
    });
}

// Test Payment Gateway API Connection Button Handler (Protected)
if (testMpesaBtn) {
    testMpesaBtn.addEventListener('click', async () => {
        const gwName = adminPaymentGateway && adminPaymentGateway.value === 'INTASEND' ? 'IntaSend' : 'Safaricom Daraja';
        showToast(`Connecting to ${gwName} API...`, 'info');
        try {
            const res = await fetch('/api/admin/test-mpesa', {
                method: 'POST',
                headers: getAdminHeaders()
            });

            if (res.status === 401) {
                lockAdminPanel(true);
                return;
            }

            const data = await res.json();
            if (data.success) {
                showToast(data.message, 'success');
            } else {
                showToast(data.message || `Failed to connect to ${gwName} API`, 'error');
            }
        } catch (err) {
            showToast(`Error testing connection to ${gwName} API`, 'error');
        }
    });
}
