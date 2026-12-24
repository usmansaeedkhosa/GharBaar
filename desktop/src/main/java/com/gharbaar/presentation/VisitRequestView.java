package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.VisitRequest;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  VisitRequestView    ->  UC-12 Request Property Visit
 * Method names = messages of SSD / SD UC-12:
 *   1: selectRequestVisit(propertyId)  -> displayVisitForm()
 *   2: submitVisitRequest(proposedDateTime, notes)
 *        alt 3a past date   -> showError("Please enter a valid date")
 *        alt 4a unavailable -> showMessage("Property is no longer available")
 *        ok                 -> confirmVisitRequested("Pending")
 * =====================================================================
 */
public class VisitRequestView extends View {

    private final PropertyListing listing;
    private final DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(1));
    private final ComboBox<String> timeBox = new ComboBox<>();
    private final TextArea notesArea = new TextArea();
    private int propertyId;
    private Stage dialog;

    public VisitRequestView(GharBaarSystem system, MainWindow window, PropertyListing listing) {
        super(system, window);
        this.listing = listing;
    }

    @Override public String getTitle() { return "Request a Visit"; }

    @Override
    protected Parent buildLayout() {
        for (int h = 9; h <= 20; h++) {
            timeBox.getItems().add(String.format("%02d:00", h));
            timeBox.getItems().add(String.format("%02d:30", h));
        }
        timeBox.getSelectionModel().select("17:00");
        notesArea.setPromptText("Anything the agent should know (optional)");
        notesArea.setPrefRowCount(4);
        notesArea.setWrapText(true);

        VBox box = new VBox(16,
                UiKit.label("Request a visit", "h2"),
                UiKit.wrap(listing.getTitle() + "  ·  " + listing.getAddress(), "muted"),
                new HBox(14, UiKit.field("Date", datePicker), UiKit.field("Time", timeBox)),
                UiKit.field("Notes", notesArea),
                new HBox(10, UiKit.button("Send request", "primary", this::send),
                        UiKit.button("Cancel", null, () -> dialog.close())));
        box.getStyleClass().add("page");
        return box;
    }

    // SSD UC-12  1: selectRequestVisit(propertyId)
    public void selectRequestVisit(int propertyId) {
        this.propertyId = propertyId;
        displayVisitForm();
    }

    public void displayVisitForm() {
        dialog = window.openDialog(this, 520, 470);
        dialog.show();
    }

    private void send() {
        LocalDate d = datePicker.getValue();
        LocalDateTime when = d == null ? null : LocalDateTime.of(d, LocalTime.parse(timeBox.getValue()));
        submitVisitRequest(when, notesArea.getText());
    }

    // SSD UC-12  2: submitVisitRequest(proposedDateTime, notes)
    public void submitVisitRequest(LocalDateTime proposedDateTime, String notes) {
        VisitRequest v = attempt(() -> system.submitVisitRequest(propertyId, proposedDateTime, notes));   // SD step 3
        if (v != null) confirmVisitRequested(v.getStatus().label());
    }

    public void confirmVisitRequested(String status) {
        confirm("Visit requested", "Your visit request has been sent to the agent.\nStatus: " + status);
        dialog.close();
    }
}
