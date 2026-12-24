package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.Report;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  ReportsView        ->  UC-08 Resolve Report  (Admin)
 * Method names = messages of SSD / SD UC-08:
 *   1: openReportedIssues()           -> displayOpenReports()
 *   4: selectReport(reportId)         -> displayReportDetails()
 *   7: submitResolution(reportId, resolutionRemarks)
 *        alt 5a empty -> showError("Please enter the resolution remarks")
 *        ok           -> confirmReportResolved("Resolved")
 * =====================================================================
 */
public class ReportsView extends View {

    private final TableView<Report> table = new TableView<>();
    private final VBox detail = new VBox(14);

    public ReportsView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Reported Issues"; }

    @Override
    protected Parent buildLayout() {
        TableColumn<Report, String> type = new TableColumn<>("Type");
        type.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        TableColumn<Report, String> by = new TableColumn<>("Reported by");
        by.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getReporter().getName()));
        TableColumn<Report, String> when = new TableColumn<>("Date");
        when.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDateTime() == null ? ""
                : c.getValue().getDateTime().format(UiKit.DATE)));
        table.getColumns().setAll(List.of(type, by, when));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No open reports."));
        table.setPrefWidth(460);
        table.setPrefHeight(480);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, r) -> { if (r != null) selectReport(r.getReportID()); });
        HBox.setHgrow(detail, Priority.ALWAYS);

        VBox page = new VBox(16, UiKit.label("Reported issues", "h1"),
                UiKit.label("Open reports from customers, tenants and agents.", "muted"),
                new HBox(20, table, detail));
        page.getStyleClass().add("page");
        openReportedIssues();
        return page;
    }

    // SD UC-08  1: openReportedIssues()
    public void openReportedIssues() {
        List<Report> reports = attempt(() -> system.openReportedIssues());                   // SD step 2
        if (reports != null) displayOpenReports(reports);
    }

    public void displayOpenReports(List<Report> reports) {
        table.getItems().setAll(reports);
        detail.getChildren().setAll(UiKit.panel(UiKit.label(reports.isEmpty()
                ? "No open reports." : "Select a report on the left.", "muted")));
    }

    // SD UC-08  4: selectReport(reportId)
    public void selectReport(int reportId) {
        Report r = attempt(() -> system.selectReport(reportId));                             // SD step 5
        if (r != null) displayReportDetails(r);
    }

    public void displayReportDetails(Report r) {
        TextArea remarks = new TextArea();
        remarks.setPromptText("What action did you take?");
        remarks.setPrefRowCount(4);
        remarks.setWrapText(true);
        VBox panel = UiKit.panel(
                UiKit.label(r.getType(), "h2"),
                new HBox(8, UiKit.label("Status:", "muted"), UiKit.status(r.getStatus())),
                UiKit.label("From " + r.getReporter().getName() + " (" + r.getReporter().getRole().toLowerCase() + ")  ·  "
                        + (r.getDateTime() == null ? "" : r.getDateTime().format(UiKit.DATE_TIME)), "muted"),
                UiKit.wrap(r.getDescription()),
                UiKit.field("Resolution remarks", remarks),
                UiKit.button("Mark as resolved", "primary", () -> submitResolution(r.getReportID(), remarks.getText())));
        detail.getChildren().setAll(panel);
    }

    // SD UC-08  7: submitResolution(reportId, resolutionRemarks)
    public void submitResolution(int reportId, String resolutionRemarks) {
        if (attempt(() -> system.submitResolution(reportId, resolutionRemarks))) confirmReportResolved("Resolved");
    }

    public void confirmReportResolved(String status) {
        confirm("Report resolved", "Status: " + status + ". The reporter has been notified.");
        openReportedIssues();
    }
}
