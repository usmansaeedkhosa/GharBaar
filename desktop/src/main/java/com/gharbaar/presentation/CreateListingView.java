package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.ListingDetails;
import com.gharbaar.application.domain.PropertyListing;
import javafx.scene.Parent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  CreateListingView  ->  UC-03 Create Property Listing
 *                                             (highly ranked use case - "Add")
 * Method names = messages of SSD / SD UC-03:
 *   1: selectCreatePropertyListing()  -> displayListingForm()
 *   2: submitListing(title, address, type, rent, description, photos ...)
 *        3: create ListingDetails d      (ListingForm.readDetails())
 *        4: createListing(d)              (through the facade)
 *        alt 4a -> showError("Please correct the details")
 *        ok     -> confirmListingSubmitted("Pending Verification")
 * =====================================================================
 */
public class CreateListingView extends View {

    private final ListingForm form = new ListingForm(false);

    public CreateListingView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Create Listing"; }

    @Override
    protected Parent buildLayout() {
        VBox page = new VBox(18,
                UiKit.label("Create a property listing", "h1"),
                UiKit.label("Your listing is checked by the Admin before customers can see it.", "muted"),
                UiKit.panel(form.build()),
                new HBox(10, UiKit.button("Submit for verification", "primary", () -> submitListing(form.readDetails())),
                        UiKit.button("Clear form", null, form::clear)));
        page.getStyleClass().add("page");
        selectCreatePropertyListing();
        return page;
    }

    // SSD UC-03  1: selectCreatePropertyListing()
    public void selectCreatePropertyListing() {
        displayListingForm();
    }

    public void displayListingForm() {
        form.clear();
    }

    // SSD UC-03  2: submitListing(...)  -> d = ListingDetails (step 3) -> createListing(d) (step 4)
    public void submitListing(ListingDetails d) {
        PropertyListing l = attempt(() -> system.submitListing(d));
        if (l != null) confirmListingSubmitted(l.getListingStatus().label());
    }

    public void confirmListingSubmitted(String status) {
        confirm("Listing submitted", "Your listing was saved.\nStatus: " + status
                + "\nIt will be visible to customers after the Admin verifies it.");
        window.show(new MyListingsView(system, window));
    }
}
