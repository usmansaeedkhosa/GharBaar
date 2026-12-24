package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.PropertyListing;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  VerifyListingsView ->  UC-06 Verify Listing  (Admin)
 * Method names = messages of SSD / SD UC-06:
 *   1: openPendingListings()          -> displayPendingListings()
 *   4: selectListing(listingId)       -> displayListingDetails()
 *   alt approve:  7: approveListing(listingId)          -> confirmListingVerified("Verified")
 *   alt 5a:      13: rejectListing(listingId, reason)   -> confirmListingRejected("Rejected")
 * =====================================================================
 */
public class VerifyListingsView extends View {

    private final TableView<PropertyListing> table = new TableView<>();
    private final VBox detail = new VBox(14);

    public VerifyListingsView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Verify Listings"; }

    @Override
    protected Parent buildLayout() {
        TableColumn<PropertyListing, String> title = new TableColumn<>("Title");
        title.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        TableColumn<PropertyListing, String> agent = new TableColumn<>("Agent");
        agent.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOwner().getName()));
        TableColumn<PropertyListing, String> sector = new TableColumn<>("Sector");
        sector.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCdaSector()));
        table.getColumns().setAll(List.of(title, agent, sector));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No listings are waiting for verification."));
        table.setPrefWidth(460);
        table.setPrefHeight(520);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, l) -> { if (l != null) selectListing(l.getListingID()); });

        detail.setPrefWidth(560);
        HBox.setHgrow(detail, Priority.ALWAYS);
        detail.getChildren().setAll(UiKit.panel(UiKit.label("Select a listing on the left to review it.", "muted")));

        VBox page = new VBox(16, UiKit.label("Verify listings", "h1"),
                UiKit.label("Check each new listing before customers can see it.", "muted"),
                new HBox(20, table, detail));
        page.getStyleClass().add("page");
        openPendingListings();
        return page;
    }

    // SD UC-06  1: openPendingListings()
    public void openPendingListings() {
        List<PropertyListing> listings = attempt(() -> system.openPendingListings());        // SD step 2
        if (listings != null) displayPendingListings(listings);
    }

    public void displayPendingListings(List<PropertyListing> listings) {
        table.getItems().setAll(listings);
        detail.getChildren().setAll(UiKit.panel(UiKit.label(listings.isEmpty()
                ? "All caught up - no pending listings." : "Select a listing on the left to review it.", "muted")));
    }

    // SD UC-06  4: selectListing(listingId)
    public void selectListing(int listingId) {
        PropertyListing l = attempt(() -> system.selectPendingListing(listingId));           // SD step 5
        if (l != null) displayListingDetails(l);
    }

    public void displayListingDetails(PropertyListing l) {
        HBox photos = new HBox(8);
        for (String p : l.getPhotos()) photos.getChildren().add(UiKit.image(system.fileUrl(p), 170, 110));
        FlowPane fac = new FlowPane(8, 6);
        l.getFacilityNames().forEach(f -> fac.getChildren().add(UiKit.label("• " + f)));
        VBox panel = UiKit.panel(
                UiKit.wrap(l.getTitle(), "h2"),
                UiKit.label(UiKit.pkr(l.getRent()) + " / month", "price"),
                UiKit.wrap(l.getAddress() + "  ·  " + l.getCdaSector() + "  ·  " + l.getPropertyType()
                        + "  ·  " + l.getOccupancyType() + "  ·  " + (l.isFurnishing() ? "Furnished" : "Unfurnished"), "muted"),
                photos,
                UiKit.wrap(l.getDescription()),
                UiKit.label("Facilities", "field-label"), fac,
                UiKit.label("Agent: " + l.getOwner().getName() + "  (" + l.getOwner().getPhone() + ")"),
                new HBox(10,
                        UiKit.button("Approve listing", "primary", () -> approveListing(l.getListingID())),
                        UiKit.button("Reject...", "danger", () -> UiKit.askReason("Reject listing",
                                "Reason (the agent will see this):").ifPresent(r -> rejectListing(l.getListingID(), r)))));
        detail.getChildren().setAll(panel);
    }

    // SD UC-06  7: approveListing(listingId)
    public void approveListing(int listingId) {
        if (attempt(() -> system.approveListing(listingId))) confirmListingVerified("Verified");
    }

    // SD UC-06  13: rejectListing(listingId, reason)
    public void rejectListing(int listingId, String reason) {
        if (attempt(() -> system.rejectListing(listingId, reason))) confirmListingRejected("Rejected");
    }

    public void confirmListingVerified(String status) {
        confirm("Listing verified", "Status: " + status + ". The agent has been notified and customers can now see it.");
        openPendingListings();
    }

    public void confirmListingRejected(String status) {
        confirm("Listing rejected", "Status: " + status + ". The agent has been notified with your reason.");
        openPendingListings();
    }
}
