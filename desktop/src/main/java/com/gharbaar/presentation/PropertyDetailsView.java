package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.Facility;
import com.gharbaar.application.domain.FacilityConfirmation;
import com.gharbaar.application.domain.FacilityReview;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.User;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  PropertyDetailsView
 *     ->  UC-10 View Property Details  +  UC-11 View Tenant History
 * Method names = messages of the SDs:
 *   UC-10  1: selectProperty(propertyId)
 *            alt 1a -> showMessage("This listing is no longer available")
 *            else   -> displayPropertyDetails(photos, rent, facilities, ...)
 *          <<extend>> selectViewTenantHistory / selectRequestVisit
 *   UC-11  1: selectViewTenantHistory(propertyId)
 *            reviews     -> displayTenantHistory(facilityReviews, comments)
 *            alt 2a none -> showMessage("No tenant history available yet")
 * From here a Tenant also starts UC-13 (selectSubmitTenancyClaim) and
 * UC-14 (selectSubmitFacilityReview).
 * =====================================================================
 */
public class PropertyDetailsView extends View {

    private final int propertyId;
    private final VBox content = new VBox(22);
    private final VBox historyBox = new VBox(12);
    private final StackPane mainPhoto = new StackPane();
    private PropertyListing listing;

    public PropertyDetailsView(GharBaarSystem system, MainWindow window, int propertyId) {
        super(system, window);
        this.propertyId = propertyId;
    }

    @Override public String getTitle() { return "Property Details"; }

    @Override
    protected Parent buildLayout() {
        content.getStyleClass().add("page");
        selectProperty(propertyId);
        return content;
    }

    // ---------------------------------------------------------------
    // SD UC-10  1: selectProperty(propertyId)
    // ---------------------------------------------------------------
    public void selectProperty(int propertyId) {
        listing = attempt(() -> system.selectProperty(propertyId));        // SD step 2: getPropertyDetails
        Button back = UiKit.button("<  Back to search", "plain", () -> window.show(new SearchView(system, window)));
        content.getChildren().setAll(back);
        if (listing == null) {                                              // alt 1a (message already shown)
            content.getChildren().add(UiKit.label("This listing is no longer available", "h2"));
            return;
        }
        displayPropertyDetails(listing);
    }

    public void displayPropertyDetails(PropertyListing l) {
        // ---- photos ----
        List<String> photos = l.getPhotos();
        showPhoto(photos.isEmpty() ? null : photos.get(0));
        HBox thumbs = new HBox(8);
        for (String p : photos) {
            Node t = UiKit.image(system.fileUrl(p), 92, 62);
            t.setOnMouseClicked(e -> showPhoto(p));
            t.setStyle("-fx-cursor: hand;");
            thumbs.getChildren().add(t);
        }

        // ---- facts ----
        GridPane facts = new GridPane();
        facts.setHgap(30);
        facts.setVgap(10);
        addFact(facts, 0, "Property type", UiKit.label(l.getPropertyType()));
        addFact(facts, 1, "CDA sector", UiKit.label(l.getCdaSector()));
        addFact(facts, 2, "Furnishing", UiKit.label(l.isFurnishing() ? "Furnished" : "Unfurnished"));
        addFact(facts, 3, "Occupancy", UiKit.label(l.getOccupancyType()));
        addFact(facts, 4, "Status", UiKit.status(l.getPropertyStatus()));

        FlowPane facilities = new FlowPane(10, 8);
        for (Facility f : l.getAdvertisedFacilities()) {
            Label chip = UiKit.label(f.getName());
            chip.setStyle("-fx-border-color: #e0d9d1; -fx-border-radius: 12; -fx-padding: 5 12 5 12;");
            facilities.getChildren().add(chip);
        }

        VBox left = new VBox(14, mainPhoto, thumbs,
                UiKit.panel(UiKit.label("About this place", "h3"), UiKit.wrap(l.getDescription())),
                UiKit.panel(UiKit.label("Advertised facilities", "h3"), facilities),
                historyBox);
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox side = new VBox(16,
                UiKit.panel(UiKit.label(UiKit.pkr(l.getRent()) + " / month", "price"),
                        UiKit.wrap(l.getTitle(), "h2"), UiKit.wrap(l.getAddress(), "muted"), facts),
                UiKit.panel(UiKit.label("Listed by", "field-label"), UiKit.label(l.getOwner().getName(), "h3"),
                        UiKit.label("Phone: " + l.getOwner().getPhone())),
                actionsPanel());
        side.setPrefWidth(340);
        side.setMinWidth(340);

        content.getChildren().add(new HBox(24, left, side));
    }

    private void showPhoto(String path) {
        mainPhoto.getChildren().setAll(UiKit.image(system.fileUrl(path), 600, 360));
        mainPhoto.setAlignment(Pos.CENTER_LEFT);
    }

    private static void addFact(GridPane g, int row, String name, Node value) {
        g.add(UiKit.label(name, "muted"), 0, row);
        g.add(value, 1, row);
    }

    /** Buttons depend on the role of the logged-in user. */
    private VBox actionsPanel() {
        User u = system.getCurrentUser();
        VBox box = UiKit.panel(UiKit.label("What would you like to do?", "h3"));
        Button history = UiKit.button("View tenant history", null, () -> selectViewTenantHistory(propertyId));
        history.setMaxWidth(Double.MAX_VALUE);
        if (u != null && "CUSTOMER".equals(u.getRole())) {
            Button visit = UiKit.button("Request a visit", "primary", () -> selectRequestVisit(propertyId));
            visit.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(visit);
        }
        if (u != null && "TENANT".equals(u.getRole())) {
            Button claim = UiKit.button("I lived here: submit tenancy claim", "primary", () -> selectSubmitTenancyClaim(propertyId));
            Button review = UiKit.button("Review the facilities", null, () -> selectSubmitFacilityReview(propertyId));
            claim.setMaxWidth(Double.MAX_VALUE);
            review.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().addAll(claim, review);
        }
        box.getChildren().add(history);
        return box;
    }

    // ---------------------------------------------------------------
    // SD UC-11  1: selectViewTenantHistory(propertyId)
    // ---------------------------------------------------------------
    public void selectViewTenantHistory(int propertyId) {
        List<FacilityReview> reviews = attempt(() -> system.selectViewTenantHistory(propertyId));   // SD step 2
        if (reviews == null) return;
        if (reviews.isEmpty()) {
            historyBox.getChildren().setAll(UiKit.panel(UiKit.label("Tenant history", "h3"),
                    UiKit.label("No tenant history available yet", "muted")));
            showMessage("No tenant history available yet");                                        // alt 2a
        } else {
            displayTenantHistory(reviews);
        }
    }

    public void displayTenantHistory(List<FacilityReview> facilityReviews) {
        VBox panel = UiKit.panel(UiKit.label("Tenant history (" + facilityReviews.size() + ")", "h3"),
                UiKit.label("What verified past tenants said about the advertised facilities.", "muted"));
        for (FacilityReview r : facilityReviews) {
            String who = r.getClaim().getTenant().getName() + "  ·  lived here "
                    + r.getClaim().getStartDate().format(UiKit.DATE) + " to " + r.getClaim().getEndDate().format(UiKit.DATE);
            GridPane grid = new GridPane();
            grid.setHgap(24);
            grid.setVgap(6);
            int row = 0;
            for (FacilityConfirmation fc : r.getConfirmations()) {
                grid.add(UiKit.label(fc.getFacility().getName()), 0, row);
                grid.add(UiKit.label(fc.isConfirmed() ? "Provided" : "Not provided",
                        fc.isConfirmed() ? "status-good" : "status-bad"), 1, row++);
            }
            VBox item = new VBox(8, UiKit.label(who, "h3"),
                    UiKit.label(r.confirmedCount() + " of " + r.getConfirmations().size() + " facilities confirmed", "muted"),
                    grid,
                    UiKit.wrap("“" + r.getComments() + "”"));
            item.setStyle("-fx-border-color: #e0d9d1 transparent transparent transparent; -fx-padding: 12 0 0 0;");
            panel.getChildren().add(item);
        }
        historyBox.getChildren().setAll(panel);
    }

    // ---------------------------------------------------------------
    // <<extend>> UC-12 / UC-13 / UC-14: open the dialog views
    // ---------------------------------------------------------------
    public void selectRequestVisit(int propertyId) {
        new VisitRequestView(system, window, listing).selectRequestVisit(propertyId);
    }

    public void selectSubmitTenancyClaim(int propertyId) {
        new TenancyClaimView(system, window, listing).selectSubmitTenancyClaim(propertyId);
    }

    public void selectSubmitFacilityReview(int propertyId) {
        new FacilityReviewView(system, window, listing).selectSubmitFacilityReview(propertyId);
    }
}
