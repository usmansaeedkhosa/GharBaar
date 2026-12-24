package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.TenancyClaim;
import javafx.scene.Parent;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDate;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  TenancyClaimView   ->  UC-13 Submit Tenancy Claim
 *                                             (highly ranked use case)
 * Method names = messages of SSD / SD UC-13:
 *   1: selectSubmitTenancyClaim(propertyId)  -> displayClaimForm()
 *   2: submitClaim(startDate, endDate, proofDocument)
 *        alt 4a blank fields      -> showError("Missing fields highlighted")
 *        alt 3a unsupported file  -> showError("Unsupported file, showing accepted formats")
 *        alt flagged (5a)         -> confirmClaimSubmitted("Pending, flagged for Admin review")
 *        else                     -> confirmClaimSubmitted("Pending")
 * =====================================================================
 */
public class TenancyClaimView extends View {

    private final PropertyListing listing;
    private final DatePicker startPicker = new DatePicker();
    private final DatePicker endPicker = new DatePicker();
    private final Label fileLabel = UiKit.label("No file chosen", "muted");
    private File proofDocument;
    private int propertyId;
    private Stage dialog;

    public TenancyClaimView(GharBaarSystem system, MainWindow window, PropertyListing listing) {
        super(system, window);
        this.listing = listing;
    }

    @Override public String getTitle() { return "Submit Tenancy Claim"; }

    @Override
    protected Parent buildLayout() {
        VBox box = new VBox(16,
                UiKit.label("Submit tenancy claim", "h2"),
                UiKit.wrap("Tell us when you lived at \"" + listing.getTitle() + "\". Upload your rent agreement "
                        + "or a utility bill as proof. Only the Admin can see this document.", "muted"),
                new HBox(14, UiKit.field("Start date", startPicker), UiKit.field("End date", endPicker)),
                UiKit.field("Proof document (PDF, JPG or PNG, max 4 MB)",
                        new HBox(12, UiKit.button("Choose file...", null, this::chooseFile), fileLabel)),
                new HBox(10, UiKit.button("Submit claim", "primary",
                                () -> submitClaim(startPicker.getValue(), endPicker.getValue(), proofDocument)),
                        UiKit.button("Cancel", null, () -> dialog.close())));
        box.getStyleClass().add("page");
        return box;
    }

    private void chooseFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Choose proof document");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF or image", "*.pdf", "*.jpg", "*.jpeg", "*.png"));
        File f = fc.showOpenDialog(dialog);
        if (f != null) { proofDocument = f; fileLabel.setText(f.getName()); }
    }

    // SSD UC-13  1: selectSubmitTenancyClaim(propertyId)
    public void selectSubmitTenancyClaim(int propertyId) {
        this.propertyId = propertyId;
        displayClaimForm();
    }

    public void displayClaimForm() {
        dialog = window.openDialog(this, 560, 470);
        dialog.show();
    }

    // SSD UC-13  2: submitClaim(startDate, endDate, proofDocument)
    public void submitClaim(LocalDate startDate, LocalDate endDate, File proofDocument) {
        highlightMissing(startDate, endDate, proofDocument);
        TenancyClaim c = attempt(() -> system.submitClaim(propertyId, startDate, endDate, proofDocument));   // SD step 3
        if (c == null) return;
        if (c.isFlagged()) confirmClaimSubmitted("Pending, flagged for Admin review");
        else confirmClaimSubmitted("Pending");
    }

    private void highlightMissing(LocalDate s, LocalDate e, File f) {
        String red = "-fx-border-color: #a3322a; -fx-border-width: 2;";
        startPicker.setStyle(s == null ? red : "");
        endPicker.setStyle(e == null ? red : "");
        fileLabel.getStyleClass().setAll(f == null ? "error-text" : "muted");
    }

    public void confirmClaimSubmitted(String status) {
        confirm("Claim submitted", "Your tenancy claim has been sent to the Admin.\nStatus: " + status);
        dialog.close();
    }
}
