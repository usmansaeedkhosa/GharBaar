package com.gharbaar.persistence;

import com.gharbaar.application.domain.Report;
import com.gharbaar.application.domain.ReportStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  ReportRepository      (DCD: «pure fabrication»)
 * Table: reports
 * =====================================================================
 */
public class ReportRepository {

    private static final String SELECT = "SELECT r.*, " + UserRepository.COLS + " FROM reports r "
            + "JOIN users u ON u.user_id = r.reporter_id LEFT JOIN tenants t ON t.user_id = u.user_id ";

    private final PersistenceHandler db;            // [UML: Aggregation]

    public ReportRepository(PersistenceHandler db) { this.db = db; }

    // + save(r: Report): void                       SD UC-05 step 7
    public void save(Report r) {
        r.assignId(db.insert("INSERT INTO reports (reporter_id, type, description, status) VALUES (?,?,?,?)",
                r.getReporter().getUserID(), r.getType(), r.getDescription(), r.getStatus().name()));
    }

    // + update(r: Report): void                     SD UC-08 step 10
    public void update(Report r) {
        db.execute("UPDATE reports SET status=?, resolution_remarks=? WHERE report_id=?",
                r.getStatus().name(), r.getResolutionRemarks(), r.getReportID());
    }

    // + findById(reportId): Report                  SD UC-08 step 6
    public Report findById(int reportId) {
        return db.queryOne(SELECT + "WHERE r.report_id=?", this::map, reportId);
    }

    // + findByStatus(s): List<Report>               SD UC-08 step 3
    public List<Report> findByStatus(ReportStatus s) {
        return db.query(SELECT + "WHERE r.status=? ORDER BY r.date_time DESC", this::map, s.name());
    }

    private Report map(ResultSet rs) throws SQLException {
        return new Report(rs.getInt("report_id"), UserRepository.mapUser(rs), rs.getString("type"),
                rs.getString("description"), ReportStatus.valueOf(rs.getString("status")),
                rs.getString("resolution_remarks"), PersistenceHandler.dateTime(rs, "date_time"));
    }
}
