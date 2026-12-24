package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  LoginView          ->  UC-02 Login
 * Method names = messages of SSD / SD UC-02:
 *   1: selectLogin()              -> displayLoginPage()
 *   2: submitCredentials(username, password)
 *        alt invalid   -> showError("Invalid credentials, please re-enter details")
 *        alt verified  -> openHomePage(role)
 * =====================================================================
 */
public class LoginView extends View {

    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();

    public LoginView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Login"; }

    @Override
    protected Parent buildLayout() {
        usernameField.setPromptText("e.g. customer_sara");
        passwordField.setPromptText("Password");
        passwordField.setOnAction(e -> submitCredentials(usernameField.getText(), passwordField.getText()));

        Button login = UiKit.button("Log in", "primary",
                () -> submitCredentials(usernameField.getText(), passwordField.getText()));
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);

        Hyperlink register = new Hyperlink("New to GharBaar? Create an account");
        register.setOnAction(e -> window.showRegister());

        VBox form = new VBox(16,
                UiKit.label("Log in", "h1"),
                UiKit.label("Customers, agents, tenants and the admin all log in here.", "muted"),
                UiKit.field("Username", usernameField),
                UiKit.field("Password", passwordField),
                login, register,
                UiKit.wrap("Demo accounts (password Demo@1234): customer_sara, tenant_bilal, agent_mahmud.  "
                        + "Admin: admin / Admin@1234", "muted", "small"));
        form.setMaxWidth(400);
        form.setAlignment(Pos.CENTER_LEFT);

        return LoginView.splitScreen(form);
    }

    /** Left: brand block, right: the form. Also used by RegisterView. */
    static Parent splitScreen(VBox form) {
        VBox left = new VBox(14,
                UiKit.label("GharBaar", "wordmark"),
                UiKit.wrap("Verified rental homes in Islamabad's CDA sectors.", "h2"),
                UiKit.wrap("Every listing is checked by our admin, and past tenants tell you whether the "
                        + "promised facilities were really there.", ""));
        left.getStyleClass().add("login-left");
        left.setPrefWidth(440);
        left.setAlignment(Pos.CENTER_LEFT);
        left.lookupAll(".wordmark").forEach(n -> n.setStyle("-fx-text-fill: white; -fx-font-size: 40px;"));

        VBox right = new VBox(form);
        right.setAlignment(Pos.CENTER);
        right.setStyle("-fx-background-color: white; -fx-padding: 40;");
        HBox.setHgrow(right, Priority.ALWAYS);
        return new HBox(left, right);
    }

    // ---------------------------------------------------------------
    // SSD UC-02  1: selectLogin()
    // ---------------------------------------------------------------
    public void selectLogin() {
        displayLoginPage();
    }

    public void displayLoginPage() {
        usernameField.clear();
        passwordField.clear();
        usernameField.requestFocus();
    }

    // ---------------------------------------------------------------
    // SSD UC-02  2: submitCredentials(username, password)
    // ---------------------------------------------------------------
    public void submitCredentials(String username, String password) {
        String homeView = attempt(() -> system.submitCredentials(username, password));   // [GoF: Facade]
        if (homeView != null) openHomePage(homeView);
        else passwordField.clear();
    }

    public void openHomePage(String role) {
        window.openHomePage(role);
    }
}
