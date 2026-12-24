package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.Report;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  ReportView         ->  UC-05 Report Issue
 * Method names = messages of SSD / SD UC-05:
 *   1: selectReportIssue()            -> displayIssueForm()
 *   2: submitIssue(type, description)
 *        alt 4a empty -> showError("Please enter the issue details")
 *        ok           -> confirmReportSubmitted("Open")
 * =====================================================================
 */
public class ReportView extends View {

    private final ComboBox<String> typeBox = new ComboBox<>();
    private final TextArea descriptionArea = new TextArea();

    public ReportView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Report Issue"; }

    @Override
    protected Parent buildLayout() {
        typeBox.getItems().addAll(Report.TYPES);
        typeBox.setPromptText("Choose a type");
        descriptionArea.setPromptText("Describe the problem: which listing, what happened, when.");
        descriptionArea.setPrefRowCount(7);
        descriptionArea.setWrapText(true);
        VBox form = UiKit.panel(
                UiKit.field("Issue type", typeBox),
                UiKit.field("Details", descriptionArea),
                UiKit.button("Send to Admin", "primary", () -> submitIssue(typeBox.getValue(), descriptionArea.getText())));
        form.setMaxWidth(700);
        VBox page = new VBox(18, UiKit.label("Report an issue", "h1"),
                UiKit.label("Fake listing, scam, wrong information or a technical problem? The Admin will look into it.", "muted"),
                form);
        page.getStyleClass().add("page");
        selectReportIssue();
        return page;
    }

    // SSD UC-05  1: selectReportIssue()
    public void selectReportIssue() {
        displayIssueForm();
    }

    public void displayIssueForm() {
        typeBox.setValue(null);
        descriptionArea.clear();
    }

    // SSD UC-05  2: submitIssue(type, description)
    public void submitIssue(String type, String description) {
        Report r = attempt(() -> system.submitIssue(type, description));            // SD step 3: submitReport
        if (r != null) confirmReportSubmitted(r.getStatus().label());
    }

    public void confirmReportSubmitted(String status) {
        confirm("Report submitted", "Thank you. The Admin has been notified.\nStatus: " + status);
        displayIssueForm();
    }
}
