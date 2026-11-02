package org.kenya.electoral.service;

import org.kenya.electoral.model.FraudReport;
import org.kenya.electoral.repository.DataStore;
import org.kenya.electoral.util.CryptoUtil;

import java.util.*;

/**
 * Service managing citizen electoral integrity and bribery incident reports.
 */
public class FraudReportService {

    private final DataStore dataStore;
    private final AuditLedgerService auditService;

    public FraudReportService(DataStore dataStore, AuditLedgerService auditService) {
        this.dataStore = dataStore;
        this.auditService = auditService;
    }

    /**
     * Submits a new electoral concern report and generates a unique reference case number.
     */
    public FraudReport submitReport(String category, String contact, String location, String description, String ipAddress) {
        String caseNumber = CryptoUtil.generateCaseNumber();
        long id = dataStore.nextFraudId();

        FraudReport report = new FraudReport(id, caseNumber, category, contact, location, description, "SUBMITTED", "");
        dataStore.saveFraudReport(report);

        auditService.log("FRAUD_REPORT_FILED", caseNumber, "CITIZEN",
                "New electoral incident reported: " + category + " at " + location, ipAddress, "SUCCESS");

        return report;
    }

    public Collection<FraudReport> getAllReports() {
        return dataStore.getAllFraudReports();
    }

    public FraudReport getReport(String caseNumber) {
        return dataStore.getFraudReport(caseNumber);
    }

    /**
     * Updates an investigation status and administrative notes.
     */
    public boolean updateCase(String caseNumber, String status, String notes, String adminUser, String ipAddress) {
        FraudReport report = dataStore.getFraudReport(caseNumber);
        if (report == null) return false;

        report.setStatus(status.toUpperCase());
        if (notes != null && !notes.trim().isEmpty()) {
            report.setInvestigatorNotes(notes.trim());
        }
        report.setUpdatedAt(System.currentTimeMillis());

        auditService.log("FRAUD_REPORT_UPDATED", adminUser, "INVESTIGATOR",
                "Case " + caseNumber + " status updated to " + status, ipAddress, "SUCCESS");

        return true;
    }
}
