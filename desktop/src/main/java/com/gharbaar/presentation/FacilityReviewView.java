package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.Facility;
import com.gharbaar.application.domain.FacilityReview;
import com.gharbaar.application.domain.PropertyListing;
import javafx.scene.Parent;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  FacilityReviewView  ->  UC-14 Submit Facility Review
 *                                              (highly ranked use case)
 * Method names = messages of SSD / SD UC-14:
 *   1: selectSubmitFacilityReview(propertyId)
 *        alt 1a no verified tenancy -> showError("You must have a verified tenancy to leave a review")
 *        alt 1b already reviewed    -> showError("Duplicate review blocked ...")
 *        else -> displayAdvertisedFacilities(facilityList)
 *   8: submitReview(facilityConfirmations, comments) -> confirmReviewSaved()
 * =====================================================================
 */
public class FacilityReviewView extends View {

    private final PropertyListing listing;
    private final GridPane facilityGrid = new GridPane();
    private final TextArea commentsArea = new TextArea();
    private final Map<Facility, ToggleGroup> answers = new LinkedHashMap<>();
    private int propertyId;
    private Stage dialog;

    public FacilityReviewView(GharBaarSystem system, MainWindow window, PropertyListing listing) {
        super(system, window);
        this.listing = listing;
    }

    @Override public String getTitle() { return "Submit Facility Review"; }

    @Override
    protected Parent buildLayout() {
        facilityGrid.setHgap(26);
        facilityGrid.setVgap(10);
        commentsArea.setPromptText("How was living here? (optional)");
        commentsArea.setPrefRowCount(4);
        commentsArea.setWrapText(true);
        VBox box = new VBox(16,
                UiKit.label("Review the facilities", "h2"),
                UiKit.wrap("For each facility the agent advertised for \"" + listing.getTitle()
                        + "\", tell future tenants whether it was really provided. Reviews cannot be edited later.", "muted"),
                UiKit.panel(facilityGrid),
                UiKit.field("Comments", commentsArea),
                new HBox(10, UiKit.button("Submit review", "primary", this::send),
                        UiKit.button("Cancel", null, () -> dialog.close())));
        box.getStyleClass().add("page");
        return box;
    }

    // SSD UC-14  1: selectSubmitFacilityReview(propertyId)
    public void selectSubmitFacilityReview(int propertyId) {
        this.propertyId = propertyId;
        List<Facility> facilityList = attempt(() -> system.selectSubmitFacilityReview(propertyId));   // SD step 2
        if (facilityList == null) return;                                                         // alt 1a / 1b shown
        displayAdvertisedFacilities(facilityList);
    }

    public void displayAdvertisedFacilities(List<Facility> facilityList) {
        getRoot();
        answers.clear();
        facilityGrid.getChildren().clear();
        facilityGrid.add(UiKit.label("Facility", "field-label"), 0, 0);
        facilityGrid.add(UiKit.label("Provided?", "field-label"), 1, 0);
        int row = 1;
        for (Facility f : facilityList) {
            ToggleGroup g = new ToggleGroup();
            RadioButton yes = new RadioButton("Provided");
            RadioButton no = new RadioButton("Not provided");
            yes.setToggleGroup(g);
            no.setToggleGroup(g);
            yes.setUserData(Boolean.TRUE);
            no.setUserData(Boolean.FALSE);
            answers.put(f, g);
            facilityGrid.add(UiKit.label(f.getName(), "h3"), 0, row);
            facilityGrid.add(new HBox(18, yes, no), 1, row++);
        }
        dialog = window.openDialog(this, 600, 640);
        dialog.show();
    }

    private void send() {
        Map<Facility, Boolean> facilityConfirmations = new LinkedHashMap<>();
        for (Map.Entry<Facility, ToggleGroup> e : answers.entrySet()) {
            if (e.getValue().getSelectedToggle() == null) {
                showError("Please answer Provided or Not provided for " + e.getKey().getName() + ".");
                return;
            }
            facilityConfirmations.put(e.getKey(), (Boolean) e.getValue().getSelectedToggle().getUserData());
        }
        submitReview(facilityConfirmations, commentsArea.getText());
    }

    // SSD UC-14  8: submitReview(facilityConfirmations, comments)
    public void submitReview(Map<Facility, Boolean> facilityConfirmations, String comments) {
        FacilityReview r = attempt(() -> system.submitReview(propertyId, facilityConfirmations, comments));   // SD step 9
        if (r != null) confirmReviewSaved(r);
    }

    public void confirmReviewSaved(FacilityReview r) {
        confirm("Review saved", "Thank you. Your review is saved (" + r.confirmedCount() + " of "
                + r.getConfirmations().size() + " facilities confirmed) and now appears in the tenant history.");
        dialog.close();
    }
}
