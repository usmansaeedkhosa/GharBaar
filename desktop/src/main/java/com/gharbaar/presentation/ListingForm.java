package com.gharbaar.presentation;

import com.gharbaar.application.domain.ListingDetails;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.PropertyStatus;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  ListingForm
 * The listing input form used by CreateListingView (UC-03, add) and by
 * MyListingsView (UC-04, update). Written once and reused.
 * [GRASP: High Cohesion]  only builds and reads the form fields.
 * readDetails() is SD step "create ListingDetails" (UC-03 step 3, UC-04 step 10).
 * =====================================================================
 */
public class ListingForm {

    private final TextField title = new TextField();
    private final TextField address = new TextField();
    private final ComboBox<String> type = new ComboBox<>();
    private final ComboBox<String> sector = new ComboBox<>();
    private final TextField rent = new TextField();
    private final TextArea description = new TextArea();
    private final ToggleGroup furnishing = new ToggleGroup();
    private final ComboBox<String> occupancy = new ComboBox<>();
    private final ComboBox<PropertyStatus> propertyStatus = new ComboBox<>();
    private final List<CheckBox> facilities = new ArrayList<>();
    private final TextField otherFacility = new TextField();
    private final List<File> photos = new ArrayList<>();
    private final Label photoLabel = UiKit.label("No photos chosen", "muted");
    private final boolean editing;

    public ListingForm(boolean editing) { this.editing = editing; }

    public VBox build() {
        type.getItems().addAll(ListingDetails.PROPERTY_TYPES);
        sector.getItems().addAll(ListingDetails.CDA_SECTORS);
        occupancy.getItems().addAll(ListingDetails.OCCUPANCY_TYPES);
        propertyStatus.getItems().addAll(PropertyStatus.values());
        propertyStatus.setValue(PropertyStatus.AVAILABLE);
        propertyStatus.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(PropertyStatus s) { return s == null ? "" : s.label(); }
            @Override public PropertyStatus fromString(String s) { return null; }
        });
        title.setPromptText("e.g. Furnished 2-bed flat near F-10 Markaz");
        address.setPromptText("House / street / block");
        rent.setPromptText("e.g. 65000");
        description.setPrefRowCount(4);
        description.setWrapText(true);
        otherFacility.setPromptText("Other facility (optional)");

        RadioButton yes = new RadioButton("Furnished");
        RadioButton no = new RadioButton("Unfurnished");
        yes.setToggleGroup(furnishing);
        no.setToggleGroup(furnishing);
        yes.setUserData(Boolean.TRUE);
        no.setUserData(Boolean.FALSE);
        no.setSelected(true);

        GridPane fac = new GridPane();
        fac.setHgap(18);
        fac.setVgap(8);
        int i = 0;
        for (String f : ListingDetails.COMMON_FACILITIES) {
            CheckBox cb = new CheckBox(f);
            cb.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            facilities.add(cb);
            fac.add(cb, i % 4, i / 4);
            i++;
        }

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(14);
        grid.add(UiKit.field("Title", title), 0, 0, 2, 1);
        grid.add(UiKit.field("Address", address), 0, 1, 2, 1);
        grid.add(UiKit.field("Property type", type), 0, 2);
        grid.add(UiKit.field("CDA sector", sector), 1, 2);
        grid.add(UiKit.field("Monthly rent (Rs)", rent), 0, 3);
        grid.add(UiKit.field("Occupancy", occupancy), 1, 3);
        grid.add(UiKit.field("Furnishing", new HBox(18, yes, no)), 0, 4);
        if (editing) grid.add(UiKit.field("Property status", propertyStatus), 1, 4);
        grid.add(UiKit.field("Description", description), 0, 5, 2, 1);
        for (javafx.scene.Node n : grid.getChildren()) GridPane.setHgrow(n, Priority.ALWAYS);

        VBox box = new VBox(16, grid,
                UiKit.field("Facilities", new VBox(10, fac, otherFacility)),
                UiKit.field(editing ? "Replace photos (optional, JPG/PNG)" : "Photos (JPG/PNG, up to 4 MB each)",
                        new HBox(12, UiKit.button("Choose photos...", null, this::choosePhotos), photoLabel)));
        box.setMaxWidth(820);
        return box;
    }

    private void choosePhotos() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Choose property photos");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png"));
        Window w = title.getScene() == null ? null : title.getScene().getWindow();
        List<File> chosen = fc.showOpenMultipleDialog(w);
        if (chosen != null && !chosen.isEmpty()) {
            photos.clear();
            photos.addAll(chosen);
            photoLabel.setText(chosen.size() + " photo(s): " + chosen.get(0).getName() + (chosen.size() > 1 ? " ..." : ""));
        }
    }

    /** Fills the form with an existing listing (UC-04 displayEditableListing). */
    public void fill(PropertyListing l) {
        title.setText(l.getTitle());
        address.setText(l.getAddress());
        type.setValue(l.getPropertyType());
        sector.setValue(l.getCdaSector());
        rent.setText(String.valueOf(Math.round(l.getRent())));
        description.setText(l.getDescription());
        occupancy.setValue(l.getOccupancyType());
        propertyStatus.setValue(l.getPropertyStatus());
        furnishing.getToggles().forEach(t -> t.setSelected(t.getUserData().equals(l.isFurnishing())));
        List<String> names = l.getFacilityNames();
        for (CheckBox cb : facilities) cb.setSelected(names.stream().anyMatch(n -> n.equalsIgnoreCase(cb.getText())));
        names.stream().filter(n -> facilities.stream().noneMatch(cb -> cb.getText().equalsIgnoreCase(n)))
                .findFirst().ifPresent(otherFacility::setText);
        photoLabel.setText(l.getPhotos().size() + " photo(s) already uploaded");
    }

    /** SD "create(ListingDetails)": builds the data object from the inputs. */
    public ListingDetails readDetails() {
        double r;
        try { r = Double.parseDouble(rent.getText().replace(",", "").trim()); } catch (NumberFormatException e) { r = 0; }
        List<String> names = new ArrayList<>(facilities.stream().filter(CheckBox::isSelected).map(CheckBox::getText).toList());
        if (!otherFacility.getText().isBlank()) names.add(otherFacility.getText().trim());
        return new ListingDetails(title.getText(), address.getText(), type.getValue(), sector.getValue(), r,
                description.getText(), (Boolean) furnishing.getSelectedToggle().getUserData(), occupancy.getValue(),
                photos, names, propertyStatus.getValue());
    }

    public void clear() {
        title.clear(); address.clear(); rent.clear(); description.clear(); otherFacility.clear();
        type.setValue(null); sector.setValue(null); occupancy.setValue(null);
        facilities.forEach(cb -> cb.setSelected(false));
        photos.clear();
        photoLabel.setText("No photos chosen");
    }
}
