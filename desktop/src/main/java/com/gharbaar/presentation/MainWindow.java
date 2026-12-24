package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.Notification;
import com.gharbaar.application.domain.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  MainWindow
 * The application window: top bar + side menu + the current View.
 * The side menu depends on the role of the logged-in user:
 *   Customer : Search Properties, Report Issue
 *   Tenant   : Search Properties, Report Issue   (claim + review are on the
 *              property details page)
 *   Agent    : My Listings, Create Listing, Report Issue
 *   Admin    : Verify Listings, Verify Tenants, Reported Issues
 * =====================================================================
 */
public class MainWindow {

    private final Stage stage;
    private final GharBaarSystem system;
    private final BorderPane frame = new BorderPane();
    private final VBox menu = new VBox();
    private final Map<String, Supplier<View>> menuItems = new LinkedHashMap<>();
    private final List<Button> menuButtons = new ArrayList<>();
    private Scene scene;

    public MainWindow(Stage stage, GharBaarSystem system) {
        this.stage = stage;
        this.system = system;
    }

    // ---------------------------------------------------------------
    // start: show the login page
    // ---------------------------------------------------------------
    public void showLogin() {
        LoginView view = new LoginView(system, this);
        setScene(view.getRoot());
        view.selectLogin();
    }

    public void showRegister() {
        RegisterView view = new RegisterView(system, this);
        setScene(view.getRoot());
        view.selectRegister();
    }

    /** SD UC-02 last step: openHomePage(role) - build the menu for this role. */
    public void openHomePage(String homeView) {
        User u = system.getCurrentUser();
        menuItems.clear();
        switch (u.getRole()) {
            case "AGENT" -> {
                menuItems.put("My Listings", () -> new MyListingsView(system, this));
                menuItems.put("Create Listing", () -> new CreateListingView(system, this));
                menuItems.put("Report Issue", () -> new ReportView(system, this));
            }
            case "ADMIN" -> {
                menuItems.put("Verify Listings", () -> new VerifyListingsView(system, this));
                menuItems.put("Verify Tenants", () -> new VerifyTenantsView(system, this));
                menuItems.put("Reported Issues", () -> new ReportsView(system, this));
            }
            default -> {   // CUSTOMER and TENANT
                menuItems.put("Search Properties", () -> new SearchView(system, this));
                menuItems.put("Report Issue", () -> new ReportView(system, this));
            }
        }
        buildFrame(u);
        setScene(frame);
        openMenuItem(menuItems.keySet().iterator().next());
    }

    private void buildFrame(User u) {
        // ---- top bar ----
        Label who = UiKit.label(u.getName() + "  ·  " + roleName(u.getRole()), "muted");
        Button notifications = UiKit.button("Notifications", null, this::showNotifications);
        Button logout = UiKit.button("Log out", null, () -> { system.logout(); showLogin(); });
        HBox top = new HBox(14, UiKit.label("GharBaar", "wordmark"), UiKit.grow(), who, notifications, logout);
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("top-bar");

        // ---- side menu ----
        menu.getChildren().clear();
        menuButtons.clear();
        menu.getStyleClass().setAll("side-menu");
        menu.getChildren().add(UiKit.label("MENU", "menu-heading"));
        for (String name : menuItems.keySet()) {
            Button b = new Button(name);
            b.getStyleClass().setAll("menu-item");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> openMenuItem(name));
            menuButtons.add(b);
            menu.getChildren().add(b);
        }
        frame.setTop(top);
        frame.setLeft(menu);
    }

    private void openMenuItem(String name) {
        for (Button b : menuButtons) {
            b.getStyleClass().remove("selected");
            if (b.getText().equals(name)) b.getStyleClass().add("selected");
        }
        show(menuItems.get(name).get());
    }

    /** Shows a view in the centre of the window. */
    public void show(View view) {
        ScrollPane scroll = new ScrollPane(view.getRoot());
        scroll.setFitToWidth(true);
        frame.setCenter(scroll);
        stage.setTitle("GharBaar  -  " + view.getTitle());
    }

    /** Opens a view in its own small window (dialog) on top of the main window. */
    public Stage openDialog(View view, double width, double height) {
        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(view.getTitle());
        ScrollPane scroll = new ScrollPane(view.getRoot());
        scroll.setFitToWidth(true);
        Scene s = new Scene(scroll, width, height);
        s.getStylesheets().add(UiKit.stylesheet());
        dialog.setScene(s);
        return dialog;
    }

    private void showNotifications() {
        List<Notification> list = system.getMyNotifications();
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        box.getChildren().add(UiKit.label("Notifications", "h2"));
        if (list.isEmpty()) box.getChildren().add(UiKit.label("No notifications yet.", "muted"));
        for (Notification n : list) {
            VBox item = UiKit.panel(UiKit.wrap(n.getMessage()),
                    UiKit.label(n.getCreatedAt() == null ? "" : n.getCreatedAt().format(UiKit.DATE_TIME), "muted", "small"));
            if (!n.isRead()) item.setStyle("-fx-border-color: #b4532a;");
            box.getChildren().add(item);
        }
        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle("Notifications");
        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        Scene s = new Scene(sp, 520, 560);
        s.getStylesheets().add(UiKit.stylesheet());
        dialog.setScene(s);
        dialog.show();
    }

    private void setScene(Parent root) {
        if (scene == null) {
            scene = new Scene(root, 1280, 800);
            scene.getStylesheets().add(UiKit.stylesheet());
            stage.setScene(scene);
            stage.setMinWidth(1100);
            stage.setMinHeight(700);
        } else {
            scene.setRoot(root);
        }
        stage.setTitle("GharBaar");
    }

    public Stage getStage() { return stage; }

    private static String roleName(String role) {
        return role.charAt(0) + role.substring(1).toLowerCase();
    }
}
