// Web Application State
let currentUser = null;
let failedAttempts = 0;
const MAX_ATTEMPTS = 2;
let electionActive = true;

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
const resultsBarsContainer = document.getElementById('results-bars-container');
const existingDeptsList = document.getElementById('existing-depts-list');
const regDepartmentSelect = document.getElementById('reg-department');
const candDepartmentSelect = document.getElementById('cand-department');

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

// Initialize App
document.addEventListener('DOMContentLoaded', () => {
    setupNavigation();
    loadDepartments();
    loadCandidates();
    loadResults();
    checkExistingSession();
    updateElectionStatus();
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

// Tab Navigation
function setupNavigation() {
    navButtons.forEach(btn => {
        btn.addEventListener('click', () => {
            const targetTab = btn.getAttribute('data-tab');
            
            navButtons.forEach(b => b.classList.remove('active'));
            tabs.forEach(t => t.classList.remove('active'));
            
            btn.classList.add('active');
            document.getElementById(targetTab).classList.add('active');
            
            // Context triggers
            if (targetTab === 'admin-tab') {
                loadCandidates();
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

// Check session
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

// Register Voter
registerVoterForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('reg-username').value;
    const password = document.getElementById('reg-password').value;
    const displayName = document.getElementById('reg-display-name').value;
    const department = document.getElementById('reg-department').value;

    try {
        const res = await fetch('/api/register-voter', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password, displayName, department })
        });
        const data = await res.json();
        
        if (data.success) {
            showToast('✅ Account created successfully! Please log in.', 'success');
            registerVoterForm.reset();
        } else {
            showToast(data.message || 'Registration failed', 'error');
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
});

// Login Voter
loginVoterForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    
    if (failedAttempts >= MAX_ATTEMPTS) {
        showToast('❌ Login blocked! Too many failed attempts. Please contact admin.', 'error');
        return;
    }

    const username = document.getElementById('login-username').value;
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
                // Lock login button
                loginVoterForm.querySelector('button[type="submit"]').disabled = true;
            } else {
                showToast(`❌ Wrong credentials! ${attemptsLeft} attempt(s) remaining.`, 'error');
            }
        }
    } catch (err) {
        showToast('Error connecting to backend server', 'error');
    }
});

// Logout
logoutBtn.addEventListener('click', () => {
    currentUser = null;
    failedAttempts = 0;
    localStorage.removeItem('votesphere_session');
    
    // Reset login button
    loginVoterForm.querySelector('button[type="submit"]').disabled = false;
    
    updateUserUI();
    showToast('Logged out successfully.', 'info');
});

// Update UI depending on current logged in user
function updateUserUI() {
    if (currentUser) {
        // Authenticated State
        voterBadge.className = 'voter-status-badge authenticated';
        voterBadgeText.textContent = `${currentUser.displayName} (${currentUser.department})`;
        logoutBtn.style.display = 'inline-block';
        
        authSection.style.display = 'none';
        votingBooth.style.display = 'block';
        
        welcomeMessage.textContent = `Welcome, ${currentUser.displayName}!`;
        voterDeptLabel.textContent = currentUser.department;
        
        loadVotingCandidates();
    } else {
        // Anonymous State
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
                `;
                adminCandidatesTbody.appendChild(tr);
            });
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
        
        // Save selected values to restore them after reloading
        const prevRegVal = regDepartmentSelect.value;
        const prevCandVal = candDepartmentSelect.value;
        
        regDepartmentSelect.innerHTML = '<option value="" disabled selected>Select Department</option>';
        candDepartmentSelect.innerHTML = '<option value="" disabled selected>Select Department</option>';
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
            
            const badge = document.createElement('span');
            badge.className = 'badge badge-primary';
            badge.innerHTML = `<i class="fa-solid fa-building"></i> ${dept}`;
            existingDeptsList.appendChild(badge);
        });
        
        // Restore selected values if they still exist in the updated list
        if (list.includes(prevRegVal)) {
            regDepartmentSelect.value = prevRegVal;
        }
        if (list.includes(prevCandVal)) {
            candDepartmentSelect.value = prevCandVal;
        }
    } catch (err) {
        console.error('Failed to load departments list:', err);
    }
}

// Register Department
registerDepartmentForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const name = document.getElementById('dept-name').value;

    try {
        const res = await fetch('/api/register-department', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name })
        });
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

// Register Candidate
registerCandidateForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('cand-id').value;
    const name = document.getElementById('cand-name').value;
    const party = document.getElementById('cand-party').value;
    const department = document.getElementById('cand-department').value;

    try {
        const res = await fetch('/api/register-candidate', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ id, name, party, department })
        });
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
            
            // Mark if they already voted for this specific candidate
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
        
        // Add event listeners to vote buttons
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
            
            // Update local user session details to voted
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
        
        // Compute total votes
        const totalVotes = list.reduce((acc, c) => acc + c.votes, 0);
        statTotalVotes.textContent = totalVotes;
        
        // Find Leader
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

        // Render progress bars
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

// Results refresh button
refreshResultsBtn.addEventListener('click', () => {
    loadResults();
    showToast('Live results refreshed successfully.', 'success');
});

// System Status Update
async function updateElectionStatus() {
    try {
        const res = await fetch('/api/system-status');
        const data = await res.json();
        electionActive = data.electionActive;
        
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
        
        // Refresh voting booth
        if (currentUser) {
            loadVotingCandidates();
        }
    } catch (err) {
        console.error('Failed to update election status:', err);
    }
}

// Toggle Election Status
if (toggleElectionBtn) {
    toggleElectionBtn.addEventListener('click', async () => {
        try {
            const res = await fetch('/api/toggle-election', { method: 'POST' });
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

// Clear Votes (New Election) Handler
async function clearVotesAndRestart() {
    try {
        const res = await fetch('/api/clear-votes', { method: 'POST' });
        const data = await res.json();
        
        if (data.success) {
            showToast('🎉 Election reset! All vote tallies cleared.', 'success');
            
            // Clear current voter session voted state locally
            if (currentUser) {
                currentUser.voted = false;
                currentUser.votedForId = null;
                localStorage.setItem('votesphere_session', JSON.stringify(currentUser));
                updateUserUI();
            }
            
            // Refresh candidates & results page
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

// Reset Entire System
if (resetSystemBtn) {
    resetSystemBtn.addEventListener('click', async () => {
        if (confirm('⚠️ WARNING: This will completely wipe all candidates, voters, and custom departments, and reset the system to factory defaults. Are you absolutely sure?')) {
            try {
                const res = await fetch('/api/reset-system', { method: 'POST' });
                const data = await res.json();
                
                if (data.success) {
                    showToast('💥 System fully reset to defaults.', 'success');
                    
                    // Clear user session completely
                    currentUser = null;
                    localStorage.removeItem('votesphere_session');
                    updateUserUI();
                    
                    // Reload everything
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
