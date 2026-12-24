package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.ListingDetails;
import com.gharbaar.application.domain.PropertyListing;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  MyListingsView     ->  UC-04 Edit Property Listing
 *                                             (highly ranked use case)
 * "Manage listings": ADD (opens CreateListingView), UPDATE, DELETE.
 * Method names = messages of SSD / SD UC-04:
 *   1: openMyListings()               -> displayAgentListings()
 *   5: selectListing(listingId)       -> displayEditableListing(currentDetails)
 *   alt edit:   9: saveChanges(updatedDetails)
 *                  -> confirmListingUpdated()  | alt 4a showError("Please correct the details")
 *   alt delete: 15: deleteListing(listingId, reason) -> confirmListingDeleted()
 * =====================================================================
 */
public class MyListingsView extends View {

    private final VBox page = new VBox(18);
    private final TableView<PropertyListing> table = new TableView<>();
    private int selectedListingId;
    private ListingForm editForm;

    public MyListingsView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "My Listings"; }

    @Override
    protected Parent buildLayout() {
        page.getStyleClass().add("page");
        buildTable();
        openMyListings();
        return page;
    }

    private void buildTable() {
        TableColumn<PropertyListing, String> title = new TableColumn<>("Title");
        title.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        title.setPrefWidth(300);
        TableColumn<PropertyListing, String> sector = new TableColumn<>("Sector");
        sector.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCdaSector()));
        TableColumn<PropertyListing, String> type = new TableColumn<>("Type");
        type.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPropertyType()));
        TableColumn<PropertyListing, String> rent = new TableColumn<>("Rent");
        rent.setCellValueFactory(c -> new SimpleStringProperty(UiKit.pkr(c.getValue().getRent())));
        rent.setPrefWidth(120);
        TableColumn<PropertyListing, PropertyListing> status = new TableColumn<>("Verification");
        status.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        status.setPrefWidth(190);
        status.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(PropertyListing l, boolean empty) {
                super.updateItem(l, empty);
                if (empty || l == null) { setGraphic(null); return; }
                Label s = UiKit.status(l.getListingStatus());
                setGraphic(l.getRejectionReason() == null ? s : new VBox(2, s, UiKit.label(l.getRejectionReason(), "muted", "small")));
            }
        });
        TableColumn<PropertyListing, String> pstatus = new TableColumn<>("Property");
        pstatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPropertyStatus().label()));
        pstatus.setPrefWidth(140);
        table.getColumns().setAll(List.of(title, sector, type, rent, status, pstatus));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(440);
        table.setPlaceholder(new Label("You have no listings yet. Click \"Add listing\"."));
        table.setRowFactory(tv -> {
            javafx.scene.control.TableRow<PropertyListing> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) selectListing(row.getItem().getListingID()); });
            return row;
        });
    }

    // ---------------------------------------------------------------
    // SD UC-04  1: openMyListings()
    // ---------------------------------------------------------------
    public void openMyListings() {
        List<PropertyListing> listings = attempt(() -> system.openMyListings());             // SD step 2
        if (listings != null) displayAgentListings(listings);
    }

    public void displayAgentListings(List<PropertyListing> listings) {
        table.getItems().setAll(listings);
        Button add = UiKit.button("Add listing", "primary", () -> window.show(new CreateListingView(system, window)));
        Button edit = UiKit.button("Edit selected", null, () -> {
            PropertyListing l = table.getSelectionModel().getSelectedItem();
            if (l == null) showError("Select a listing in the table first.");
            else selectListing(l.getListingID());
        });
        Button delete = UiKit.button("Delete selected", "danger", () -> {
            PropertyListing l = table.getSelectionModel().getSelectedItem();
            if (l == null) showError("Select a listing in the table first.");
            else askAndDelete(l.getListingID(), l.getTitle());
        });
        HBox header = new HBox(10, UiKit.label("My listings", "h1"), UiKit.grow(), add, edit, delete);
        header.setAlignment(Pos.CENTER_LEFT);
        page.getChildren().setAll(header,
                UiKit.label("Double-click a row to edit it. New and edited listings wait for the Admin.", "muted"),
                table);
    }

    // ---------------------------------------------------------------
    // SD UC-04  5: selectListing(listingId)
    // ---------------------------------------------------------------
    public void selectListing(int listingId) {
        PropertyListing l = attempt(() -> system.selectListing(listingId));                  // SD step 6
        if (l == null) return;
        selectedListingId = listingId;
        displayEditableListing(l);
    }

    public void displayEditableListing(PropertyListing currentDetails) {
        editForm = new ListingForm(true);
        VBox formBox = editForm.build();
        editForm.fill(currentDetails);
        HBox buttons = new HBox(10,
                UiKit.button("Save changes", "primary", () -> saveChanges(editForm.readDetails())),
                UiKit.button("Delete listing", "danger", () -> askAndDelete(selectedListingId, currentDetails.getTitle())),
                UiKit.button("Back to my listings", null, this::openMyListings));
        page.getChildren().setAll(
                UiKit.label("Edit listing", "h1"),
                new HBox(10, UiKit.label("Current status:", "muted"), UiKit.status(currentDetails.getListingStatus())),
                UiKit.panel(formBox), buttons);
    }

    // ---------------------------------------------------------------
    // SD UC-04  9: saveChanges(updatedDetails)          (UPDATE)
    // ---------------------------------------------------------------
    public void saveChanges(ListingDetails updatedDetails) {                                // SD step 10: d created by the form
        if (attempt(() -> system.saveChanges(selectedListingId, updatedDetails))) confirmListingUpdated();   // SD step 11
    }

    public void confirmListingUpdated() {
        confirm("Listing updated", "Your changes were saved.");
        openMyListings();
    }

    private void askAndDelete(int listingId, String title) {
        Optional<String> reason = UiKit.askReason("Delete \"" + title + "\"?",
                "Why are you deleting this listing? (at least 5 characters)");
        reason.ifPresent(r -> deleteListing(listingId, r));
    }

    // ---------------------------------------------------------------
    // SD UC-04  15: deleteListing(listingId, reason)    (DELETE)
    // ---------------------------------------------------------------
    public void deleteListing(int listingId, String reason) {
        if (attempt(() -> system.deleteListing(listingId, reason))) confirmListingDeleted(); // SD step 16
    }

    public void confirmListingDeleted() {
        confirm("Listing deleted", "The listing was removed from GharBaar.");
        openMyListings();
    }
}
