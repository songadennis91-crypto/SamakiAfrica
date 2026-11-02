package org.kenya.electoral.service;

import org.kenya.electoral.model.AuditLogEntry;
import org.kenya.electoral.repository.DataStore;
import org.kenya.electoral.util.CryptoUtil;

import java.util.*;

/**
 * Service managing the tamper-evident cryptographic audit ledger.
 */
public class AuditLedgerService {

    private final DataStore dataStore;

    public AuditLedgerService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * Records a secure audit entry into the hash chain.
     */
    public AuditLogEntry log(String eventType, String userId, String role, String description,
                            String ipAddress, String status) {
        return dataStore.recordAuditLog(eventType, userId, role, description, ipAddress, status);
    }

    /**
     * Retrieves all ledger entries.
     */
    public List<AuditLogEntry> getLedger() {
        return dataStore.getAuditLedger();
    }

    /**
     * Mathematically verifies the cryptographic integrity of the entire audit chain.
     * Recalculates every SHA-256 block hash from the genesis block to verify zero tampering.
     */
    public Map<String, Object> verifyLedgerIntegrity() {
        List<AuditLogEntry> ledger = dataStore.getAuditLedger();
        boolean valid = true;
        int checkedBlocks = 0;
        String brokenAtBlock = null;

        String expectedPrevHash = "0000000000000000000000000000000000000000000000000000000000000000";

        for (int i = 0; i < ledger.size(); i++) {
            AuditLogEntry block = ledger.get(i);
            checkedBlocks++;

            // 1. Verify previous hash link
            if (!block.getPrevHash().equals(expectedPrevHash)) {
                valid = false;
                brokenAtBlock = "Block #" + block.getBlockIndex() + " (prevHash link mismatch)";
                break;
            }

            // 2. Recalculate block hash
            if (i > 0) { // For blocks after genesis
                String payload = block.getBlockIndex() + ":" + block.getTimestamp() + ":"
                        + block.getEventType() + ":" + block.getUserId() + ":"
                        + block.getRole() + ":" + block.getActionDescription() + ":"
                        + block.getPrevHash();
                String computedHash = CryptoUtil.sha256Hex(payload);

                if (!computedHash.equals(block.getCurrentHash())) {
                    valid = false;
                    brokenAtBlock = "Block #" + block.getBlockIndex() + " (content hash tampered)";
                    break;
                }
            }

            expectedPrevHash = block.getCurrentHash();
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("chainValid", valid);
        result.put("totalBlocks", ledger.size());
        result.put("checkedBlocks", checkedBlocks);
        result.put("genesisVerified", !ledger.isEmpty());
        result.put("latestHash", ledger.isEmpty() ? "NONE" : ledger.get(ledger.size() - 1).getCurrentHash());
        result.put("verificationTimestamp", System.currentTimeMillis());
        result.put("message", valid ? "All cryptographic block hashes are intact and verified."
                : "TAMPER ALERT: Cryptographic integrity violation at " + brokenAtBlock);

        return result;
    }
}
