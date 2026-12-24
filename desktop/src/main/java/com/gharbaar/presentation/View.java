package com.gharbaar.presentation;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.GharBaarSystem;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  View   {abstract}
 * Base class of every screen. There is one View subclass per use case
 * (names taken from the sequence diagrams of Deliverable 5):
 *   RegisterView UC-01, LoginView UC-02, CreateListingView UC-03,
 *   MyListingsView UC-04, ReportView UC-05, VerifyListingsView UC-06,
 *   VerifyTenantsView UC-07, ReportsView UC-08, SearchView UC-09,
 *   PropertyDetailsView UC-10 + UC-11, VisitRequestView UC-12,
 *   TenancyClaimView UC-13, FacilityReviewView UC-14
 *
 * [GoF: Template Method]  getRoot() is the fixed algorithm ("build once,
 *     then reuse"); buildLayout() is the step each screen fills in.
 * [OOP: Abstraction + Inheritance]  abstract class, 13 subclasses.
 * [GRASP: Low Coupling]  every view talks to ONE object: the facade
 *     GharBaarSystem. No view imports a controller, repository or SQL.
 * [EXCEPTION HANDLING]  attempt(...) turns every exception into the
 *     showError(...) message of the SSD alternative flows.
 * =====================================================================
 */
public abstract class View {

    protected final GharBaarSystem system;      // [GoF: Facade] the only door into the application layer
    protected final MainWindow window;
    private Parent root;

    protected View(GharBaarSystem system, MainWindow window) {
        this.system = system;
        this.window = window;
    }

    // [GoF: Template Method] fixed part
    public final Parent getRoot() {
        if (root == null) root = buildLayout();
        return root;
    }

    // [GoF: Template Method] step implemented by every subclass
    protected abstract Parent buildLayout();

    /** Title shown in the menu / window. */
    public abstract String getTitle();

    // ---------------------------------------------------------------
    // Replies of the system to the actor (dashed arrows in the SSDs)
    // ---------------------------------------------------------------
    public void showError(String message) {
        alert(Alert.AlertType.ERROR, "Please check", message);
    }

    public void showMessage(String message) {
        alert(Alert.AlertType.INFORMATION, "GharBaar", message);
    }

    protected void confirm(String title, String message) {
        alert(Alert.AlertType.INFORMATION, title, message);
    }

    protected boolean askYesNo(String title, String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setTitle(title);
        a.setHeaderText(title);
        UiKit.style(a);
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == ButtonType.YES;
    }

    private void alert(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(title);
        UiKit.style(a);
        a.showAndWait();
    }

    // ---------------------------------------------------------------
    // [EXCEPTION HANDLING]  run a call to the system and catch errors
    // ---------------------------------------------------------------
    protected <T> T attempt(Supplier<T> call) {
        try {
            return call.get();
        } catch (BusinessException e) {
            showError(String.join("\n", e.getErrors()));
        } catch (RuntimeException e) {          // database / connection problems
            showError("Connection error, retry.\n\n" + e.getMessage());
        }
        return null;
    }

    protected boolean attempt(Runnable call) {
        return attempt(() -> { call.run(); return Boolean.TRUE; }) != null;
    }
}
