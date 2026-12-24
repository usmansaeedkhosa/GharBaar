package com.gharbaar.application.controller;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.Admin;
import com.gharbaar.application.domain.Report;
import com.gharbaar.application.domain.ReportStatus;
import com.gharbaar.application.domain.User;
import com.gharbaar.application.service.Notifier;
import com.gharbaar.application.service.Session;
import com.gharbaar.persistence.ReportRepository;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - CONTROLLER]  ReportController     (DCD «controller»)
 * Use cases:  UC-05 Report Issue (any user),  UC-08 Resolve Report (Admin)
 * [GRASP: Controller]
 * =====================================================================
 */
public class ReportController {

    // ---- attributes from the DCD ----
    private final ReportRepository reportRepo;      // - reportRepo: ReportRepository
    private final Notifier notifier;                // - notifier: Notifier

    public ReportController(ReportRepository reportRepo, Notifier notifier) {
        this.reportRepo = reportRepo;
        this.notifier = notifier;
    }

    // ---------------------------------------------------------------
    // [UC-05]  + submitReport(type, description): Report
    // ---------------------------------------------------------------
    public Report submitReport(String type, String description) {
        if (description == null || description.isBlank())                                // alt 4a
            throw new BusinessException("Please enter the issue details");
        User u = Session.getInstance().require(User.class);                              // SD step 4
        Report r = u.fileReport(type, description);                                      // SD step 5-6 [Creator]
        reportRepo.save(r);                                                              // SD step 7
        notifier.notifyAdmins("New issue reported: " + type + " (by " + u.getName() + ")");   // SD step 8
        return r;
    }

    // ---------------------------------------------------------------
    // [UC-08]  + getOpenReports(): List<Report>
    // ---------------------------------------------------------------
    public List<Report> getOpenReports() {
        Session.getInstance().require(Admin.class);
        return reportRepo.findByStatus(ReportStatus.OPEN);                               // SD step 3
    }

    // [UC-08]  + getReport(reportId): Report
    public Report getReport(int reportId) {
        Session.getInstance().require(Admin.class);
        Report r = reportRepo.findById(reportId);                                        // SD step 6
        if (r == null) throw new BusinessException("Report not found.");
        return r;
    }

    // [UC-08]  + resolveReport(reportId, remarks): void
    public void resolveReport(int reportId, String remarks) {
        if (remarks == null || remarks.isBlank())                                        // alt 5a
            throw new BusinessException("Please enter the resolution remarks");
        Report r = getReport(reportId);
        r.resolve(remarks);                                                              // SD step 9 [Expert]
        reportRepo.update(r);                                                            // SD step 10
        User u = r.getReporter();                                                        // SD step 11
        notifier.notify(u, "Your report is resolved: " + r.getResolutionRemarks());      // SD step 12
    }
}
