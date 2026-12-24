package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.ListingDetails;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.SearchCriteria;
import com.gharbaar.application.service.RelevanceSort;
import com.gharbaar.application.service.RentHighToLowSort;
import com.gharbaar.application.service.RentLowToHighSort;
import com.gharbaar.application.service.SortStrategy;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  SearchView         ->  UC-09 Search Properties
 *                                              (highly ranked use case)
 * Method names = messages of SSD / SD UC-09:
 *   1: selectSearchProperties()  -> displayFilterOptions()
 *   2: submitFilters(propertyType, cdaSector, rentRange, furnishing,
 *                    occupancy, facilities)
 *        3: create SearchCriteria c   (done here, as in the SD)
 *        4: search(c)                 (through the facade)
 *        alt 4b connection error -> showError("Connection error, retry")
 *        alt 3a all filters blank -> displayResults(allVerifiedListings)
 *        alt 4a no match          -> showMessage("No results found, broaden the filters")
 *        else                     -> displayResults(sortedByRelevance)
 * "Sort by" box = [GoF: Strategy] (RelevanceSort / RentLowToHighSort / RentHighToLowSort)
 * =====================================================================
 */
public class SearchView extends View {

    // ---- filter inputs ----
    private final ToggleGroup typeGroup = new ToggleGroup();
    private final ComboBox<String> sectorBox = new ComboBox<>();
    private final TextField minRentField = new TextField();
    private final TextField maxRentField = new TextField();
    private final ToggleGroup furnishGroup = new ToggleGroup();
    private final ToggleGroup occupancyGroup = new ToggleGroup();
    private final List<CheckBox> facilityBoxes = new ArrayList<>();
    private final ComboBox<SortStrategy> sortBox = new ComboBox<>();

    // ---- results ----
    private final FlowPane results = new FlowPane(18, 18);
    private final Label resultCount = new Label();

    public SearchView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Search Properties"; }

    @Override
    protected Parent buildLayout() {
        VBox filters = buildFilterPanel();

        sortBox.getItems().addAll(new RelevanceSort(), new RentLowToHighSort(), new RentHighToLowSort());
        sortBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(SortStrategy s) { return s == null ? "" : s.getName(); }
            @Override public SortStrategy fromString(String s) { return null; }
        });
        sortBox.getSelectionModel().selectFirst();
        sortBox.setOnAction(e -> { system.selectSortOrder(sortBox.getValue()); applyFilters(); });   // [GoF: Strategy]

        HBox header = new HBox(12, new VBox(4, UiKit.label("Find a place to rent", "h1"), resultCount),
                UiKit.grow(), UiKit.label("Sort by", "field-label"), sortBox);
        header.setAlignment(Pos.CENTER_LEFT);
        resultCount.getStyleClass().add("muted");

        VBox right = new VBox(18, header, results);
        HBox.setHgrow(right, Priority.ALWAYS);

        HBox page = new HBox(24, filters, right);
        page.getStyleClass().add("page");
        selectSearchProperties();
        return page;
    }

    private VBox buildFilterPanel() {
        // property type chips (rounded)
        FlowPane types = new FlowPane(8, 8);
        types.getChildren().add(chip("Any", null, typeGroup, true));
        for (String t : ListingDetails.PROPERTY_TYPES) types.getChildren().add(chip(t, t, typeGroup, false));

        sectorBox.getItems().add("Any sector");
        sectorBox.getItems().addAll(ListingDetails.CDA_SECTORS);
        sectorBox.getSelectionModel().selectFirst();

        minRentField.setPromptText("Min");
        maxRentField.setPromptText("Max");
        minRentField.setPrefColumnCount(7);
        maxRentField.setPrefColumnCount(7);
        Label to = UiKit.label("to");
        to.setMinWidth(Region.USE_PREF_SIZE);
        HBox rent = new HBox(8, minRentField, to, maxRentField);
        rent.setAlignment(Pos.CENTER_LEFT);

        FlowPane furnish = new FlowPane(8, 8,
                chip("Any", null, furnishGroup, true),
                chip("Furnished", Boolean.TRUE, furnishGroup, false),
                chip("Unfurnished", Boolean.FALSE, furnishGroup, false));

        FlowPane occupancy = new FlowPane(8, 8);
        occupancy.getChildren().add(chip("Any", null, occupancyGroup, true));
        for (String o : ListingDetails.OCCUPANCY_TYPES) occupancy.getChildren().add(chip(o, o, occupancyGroup, false));

        GridPane facilities = new GridPane();
        facilities.setHgap(12);
        facilities.setVgap(8);
        int i = 0;
        for (String f : ListingDetails.COMMON_FACILITIES) {
            CheckBox cb = new CheckBox(f);
            cb.setMinWidth(Region.USE_PREF_SIZE);
            facilityBoxes.add(cb);
            facilities.add(cb, i % 2, i / 2);
            i++;
        }

        HBox buttons = new HBox(10, UiKit.button("Show results", "primary", this::applyFilters),
                UiKit.button("Clear", null, this::clearFilters));

        VBox panel = UiKit.panel(UiKit.label("Filters", "h2"),
                UiKit.field("Property type", types),
                UiKit.field("CDA sector", sectorBox),
                UiKit.field("Monthly rent (Rs)", rent),
                UiKit.field("Furnishing", furnish),
                UiKit.field("Occupancy", occupancy),
                UiKit.field("Facilities", facilities),
                buttons);
        panel.setSpacing(16);
        panel.setPrefWidth(350);
        panel.setMinWidth(350);
        panel.setMaxHeight(Double.MAX_VALUE);
        return panel;
    }

    private ToggleButton chip(String text, Object value, ToggleGroup g, boolean selected) {
        ToggleButton t = new ToggleButton(text);
        t.getStyleClass().setAll("chip");
        t.setUserData(value);
        t.setToggleGroup(g);
        t.setSelected(selected);
        t.selectedProperty().addListener((o, was, is) -> { if (!is && g.getSelectedToggle() == null) t.setSelected(true); });
        return t;
    }

    private RadioButton radio(String text, Object value, ToggleGroup g, boolean selected) {
        RadioButton r = new RadioButton(text);
        r.setUserData(value);
        r.setToggleGroup(g);
        r.setSelected(selected);
        return r;
    }

    // ---------------------------------------------------------------
    // SSD UC-09  1: selectSearchProperties()
    // ---------------------------------------------------------------
    public void selectSearchProperties() {
        displayFilterOptions();
        applyFilters();                    // first visit: all verified listings (alt 3a)
    }

    public void displayFilterOptions() {
        clearFilterInputs();
    }

    /** Reads the inputs and sends message 2: submitFilters(...). */
    private void applyFilters() {
        double min = parseRent(minRentField.getText());
        double max = parseRent(maxRentField.getText());
        if (min < 0 || max < 0) { showError("Rent must be a number, e.g. 50000"); return; }
        List<String> facilities = facilityBoxes.stream().filter(CheckBox::isSelected).map(CheckBox::getText).toList();
        String sector = sectorBox.getValue() == null || sectorBox.getValue().startsWith("Any") ? null : sectorBox.getValue();
        submitFilters((String) typeGroup.getSelectedToggle().getUserData(), sector, min, max,
                (Boolean) furnishGroup.getSelectedToggle().getUserData(),
                (String) occupancyGroup.getSelectedToggle().getUserData(), facilities);
    }

    // ---------------------------------------------------------------
    // SSD UC-09  2: submitFilters(propertyType, cdaSector, rentRange, furnishing, occupancy, facilities)
    // ---------------------------------------------------------------
    public void submitFilters(String propertyType, String cdaSector, double minRent, double maxRent,
                              Boolean furnishing, String occupancy, List<String> facilities) {
        SearchCriteria c = new SearchCriteria(propertyType, cdaSector, minRent, maxRent,
                furnishing, occupancy, facilities);                                      // SD step 3: create
        List<PropertyListing> found = attempt(() -> system.submitFilters(c));             // SD step 4: search(c)
        if (found == null) return;                                                        // alt 4b (error shown)
        if (found.isEmpty()) {
            displayResults(found);
            showMessage("No results found, broaden the filters");                         // alt 4a
        } else {
            displayResults(found);
        }
    }

    public void displayResults(List<PropertyListing> listings) {
        results.getChildren().clear();
        resultCount.setText(listings.size() + (listings.size() == 1 ? " verified property" : " verified properties"));
        for (PropertyListing l : listings) results.getChildren().add(card(l));
    }

    /** One property card. Click -> UC-10 selectProperty(propertyId). */
    private VBox card(PropertyListing l) {
        String photo = l.getPhotos().isEmpty() ? null : system.fileUrl(l.getPhotos().get(0));
        Label title = UiKit.label(l.getTitle(), "h3");
        title.setWrapText(true);
        Label where = UiKit.label(l.getCdaSector() + "  ·  " + l.getPropertyType() + "  ·  " + l.getOccupancyType(), "muted", "small");
        Label rent = UiKit.label(UiKit.pkr(l.getRent()) + " / month", "price");
        Label furn = UiKit.label(l.isFurnishing() ? "Furnished" : "Unfurnished", "muted", "small");
        VBox text = new VBox(5, title, where, rent, furn);
        text.setStyle("-fx-padding: 12 14 14 14;");
        VBox card = new VBox(UiKit.image(photo, 270, 165), text);
        card.getStyleClass().add("card");
        card.setPrefWidth(272);
        card.setMaxWidth(272);
        card.setOnMouseClicked(e -> window.show(new PropertyDetailsView(system, window, l.getListingID())));
        return card;
    }

    private void clearFilters() {
        clearFilterInputs();
        applyFilters();
    }

    private void clearFilterInputs() {
        typeGroup.getToggles().get(0).setSelected(true);
        occupancyGroup.getToggles().get(0).setSelected(true);
        furnishGroup.getToggles().get(0).setSelected(true);
        sectorBox.getSelectionModel().selectFirst();
        minRentField.clear();
        maxRentField.clear();
        facilityBoxes.forEach(cb -> cb.setSelected(false));
    }

    private static double parseRent(String s) {
        if (s == null || s.isBlank()) return 0;
        try { return Double.parseDouble(s.replace(",", "").trim()); } catch (NumberFormatException e) { return -1; }
    }
}
