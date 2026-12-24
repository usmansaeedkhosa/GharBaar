package com.gharbaar.application.domain;

import com.gharbaar.application.BusinessException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  Report                        (DCD class)
 * An issue reported by any user (UC-05), resolved by the Admin (UC-08).
 * [GRASP: Information Expert]  validates itself and resolves itself:
 *     resolve(remarks)   SD UC-08 step 9
 *     isOpen()
 * [UML: Association]  User 1 --files--> 0..* Report
 * =====================================================================
 */
public class Report {

    public static final List<String> TYPES = List.of(
            "Fake Listing", "Fraud / Scam", "Wrong Information", "Agent Behaviour", "Technical Problem", "Other");

    // ---- attributes from the DCD ----
    private int reportID;
    private final String type;
    private final String description;
    private ReportStatus status;
    private String resolutionRemarks;
    private final LocalDateTime dateTime;
    private final User reporter;

    // + Report(reporter, type, description)     {status = OPEN}   SD UC-05 step 6
    public Report(User reporter, String type, String description) {
        if (type == null || !TYPES.contains(type)) throw new BusinessException("Please select an issue type.");
        if (description == null || description.isBlank())                            // alternative flow 4a
            throw new BusinessException("Please enter the issue details.");
        if (description.trim().length() < 10) throw new BusinessException("Issue details must be at least 10 characters.");
        this.reporter = reporter;
        this.type = type;
        this.description = description.trim();
        this.status = ReportStatus.OPEN;
        this.dateTime = LocalDateTime.now();
    }

    /** Rebuilt from the database. */
    public Report(int id, User reporter, String type, String description, ReportStatus status,
                  String remarks, LocalDateTime dateTime) {
        this.reportID = id;
        this.reporter = reporter;
        this.type = type;
        this.description = description;
        this.status = status;
        this.resolutionRemarks = remarks;
        this.dateTime = dateTime;
    }

    // + resolve(remarks): void
    public void resolve(String remarks) {
        if (!isOpen()) throw new BusinessException("This report is already resolved.");
        if (remarks == null || remarks.isBlank())                                      // alternative flow 5a
            throw new BusinessException("Please enter the resolution remarks.");
        this.resolutionRemarks = remarks.trim();
        this.status = ReportStatus.RESOLVED;
    }

    // + isOpen(): boolean / + getReporter(): User
    public boolean isOpen() { return status == ReportStatus.OPEN; }
    public User getReporter() { return reporter; }

    public void assignId(int id) { if (reportID == 0) reportID = id; }

    public int getReportID() { return reportID; }
    public String getType() { return type; }
    public String getDescription() { return description; }
    public ReportStatus getStatus() { return status; }
    public String getResolutionRemarks() { return resolutionRemarks; }
    public LocalDateTime getDateTime() { return dateTime; }
}
