package org.kenya.electoral.service;

import org.kenya.electoral.model.KevieAlert;
import org.kenya.electoral.repository.DataStore;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * K-EVIE (Kenya Electoral Virtual Intelligence & Integrity Engine)
 *
 * AI-assisted anomaly detection module.
 * Analyzes telemetry, failed attempts, velocity bursts, duplicate requests,
 * and generates anomaly scores and actionable integrity alerts.
 */
public class KevieAnomalyService {

    private final DataStore dataStore;

    // Sliding window velocity trackers
    private final Map<String, List<Long>> failedLoginsByEntity = new ConcurrentHashMap<>();
    private final Map<String, List<Long>> registrationsByIp = new ConcurrentHashMap<>();
    private final Map<String, List<Long>> votesBySubnet = new ConcurrentHashMap<>();

    private final AtomicInteger currentAnomalyScore = new AtomicInteger(12); // Baseline score

    public KevieAnomalyService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * Reports a failed authentication attempt. Triggers brute force detection.
     */
    public void recordFailedLogin(String identifier, String ipAddress) {
        long now = System.currentTimeMillis();
        String key = ipAddress != null ? ipAddress : identifier;

        List<Long> timestamps = failedLoginsByEntity.computeIfAbsent(key, k -> Collections.synchronizedList(new ArrayList<>()));
        timestamps.add(now);

        // Filter last 5 minutes
        long window = 5 * 60 * 1000L;
        timestamps.removeIf(t -> now - t > window);

        if (timestamps.size() >= 3) {
            int score = Math.min(100, currentAnomalyScore.addAndGet(25));
            String threat = score >= 75 ? "CRITICAL" : (score >= 50 ? "SEVERE" : "HIGH");
            dataStore.addKevieAlert(new KevieAlert(
                    0, score, threat, "BRUTE_FORCE_CREDENTIAL_BURST",
                    "Multiple failed authentication attempts (" + timestamps.size() + ") detected from entity: " + identifier + " (IP: " + ipAddress + ")",
                    identifier, "Temporarily rate-limit IP and require biometric/MFA step-up."
            ));
        }
    }

    /**
     * Records a duplicate National ID or registration anomaly.
     */
    public void recordDuplicateRegistrationAttempt(String nationalId, String ipAddress) {
        int score = Math.min(100, currentAnomalyScore.addAndGet(30));
        String threat = score >= 70 ? "SEVERE" : "HIGH";
        dataStore.addKevieAlert(new KevieAlert(
                0, score, threat, "DUPLICATE_IDENTITY_REGISTRATION",
                "Repeated registration attempt with already-registered National ID: " + nationalId + " from IP: " + ipAddress,
                nationalId, "Flag National ID for identity officer review; verify physical ID card."
        ));
    }

    /**
     * Records an abnormal voting rate or unauthorized ballot attempt.
     */
    public void recordVotingAnomaly(String description, String entityRef) {
        int score = Math.min(100, currentAnomalyScore.addAndGet(20));
        dataStore.addKevieAlert(new KevieAlert(
                0, score, "MODERATE", "VOTING_VELOCITY_ANOMALY",
                description, entityRef, "Audit ballot transmission queue and verify node cryptographic signatures."
        ));
    }

    /**
     * Gets the current platform anomaly score and overall threat assessment.
     */
    public Map<String, Object> getStatusSummary() {
        int score = currentAnomalyScore.get();
        // Decay slightly toward baseline if no recent events
        if (score > 15) {
            score = currentAnomalyScore.updateAndGet(s -> Math.max(12, s - 1));
        }

        String threatLevel;
        String threatStatus;
        if (score < 25) {
            threatLevel = "LOW";
            threatStatus = "No active threats detected. Electoral integrity normal.";
        } else if (score < 50) {
            threatLevel = "MODERATE";
            threatStatus = "Elevated caution: minor authentication irregularities observed.";
        } else if (score < 75) {
            threatLevel = "HIGH";
            threatStatus = "Alert: Potential coordinated access anomaly detected.";
        } else {
            threatLevel = "CRITICAL";
            threatStatus = "URGENT INTEGRITY THREAT: Immediate review required by system administrators.";
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("anomalyScore", score);
        summary.put("threatLevel", threatLevel);
        summary.put("statusDescription", threatStatus);
        summary.put("activeMonitors", 6);
        summary.put("recentAlertsCount", dataStore.getKevieAlerts().size());
        summary.put("lastEvaluated", System.currentTimeMillis());
        return summary;
    }
}
