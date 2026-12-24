package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.User;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  RegisterView       ->  UC-01 Register
 * Method names = messages of SSD / SD UC-01:
 *   1: selectRegister()      -> displayRegistrationForm()
 *   2: submitRegistration(username, password, name, phone, role)
 *        alt 3a -> showError("Username already exists")
 *        alt 4b -> showError("Registration failed, please try again")
 *        ok     -> confirmAccountCreated()
 * The person picks the account type: Customer, Agent or Tenant.
 * =====================================================================
 */
public class RegisterView extends View {

    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final TextField nameField = new TextField();
    private final TextField phoneField = new TextField();
    private final ToggleGroup roleGroup = new ToggleGroup();

    public RegisterView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Register"; }

    @Override
    protected Parent buildLayout() {
        HBox roles = new HBox(10,
                roleOption("Customer", "I want to rent", "CUSTOMER"),
                roleOption("Agent", "I list properties", "AGENT"),
                roleOption("Tenant", "I lived in one", "TENANT"));
        roleGroup.getToggles().get(0).setSelected(true);

        phoneField.setPromptText("03001234567");
        passwordField.setPromptText("At least 8 characters, letters and numbers");

        Button create = UiKit.button("Create account", "primary", () -> submitRegistration(
                usernameField.getText(), passwordField.getText(), nameField.getText(), phoneField.getText(), selectedRole()));
        create.setMaxWidth(Double.MAX_VALUE);

        Hyperlink back = new Hyperlink("Already have an account? Log in");
        back.setOnAction(e -> window.showLogin());

        HBox nameRow = new HBox(12, UiKit.field("Full name", nameField), UiKit.field("Phone", phoneField));
        VBox form = new VBox(14,
                UiKit.label("Create an account", "h1"),
                UiKit.label("Account type", "field-label"), roles,
                nameRow,
                UiKit.field("Username", usernameField),
                UiKit.field("Password", passwordField),
                create, back);
        form.setMaxWidth(470);
        return LoginView.splitScreen(form);
    }

    private ToggleButton roleOption(String title, String subtitle, String role) {
        ToggleButton t = new ToggleButton();
        t.setGraphic(new VBox(2, UiKit.label(title, "h3"), UiKit.label(subtitle, "muted", "small")));
        t.getStyleClass().setAll("role-option");
        t.setUserData(role);
        t.setToggleGroup(roleGroup);
        t.setPrefWidth(150);
        t.selectedProperty().addListener((o, was, is) -> { if (!is && roleGroup.getSelectedToggle() == null) t.setSelected(true); });
        return t;
    }

    private String selectedRole() {
        return roleGroup.getSelectedToggle() == null ? "CUSTOMER" : (String) roleGroup.getSelectedToggle().getUserData();
    }

    // SSD UC-01  1: selectRegister()
    public void selectRegister() {
        displayRegistrationForm();
    }

    public void displayRegistrationForm() {
        nameField.requestFocus();
    }

    // SSD UC-01  2: submitRegistration(username, password, name, phone, role)
    public void submitRegistration(String username, String password, String name, String phone, String role) {
        User u = attempt(() -> system.submitRegistration(username, password, name, phone, role));   // [GoF: Facade]
        if (u != null) confirmAccountCreated(u);
    }

    public void confirmAccountCreated(User u) {
        confirm("Account created", "Welcome, " + u.getName() + "! Your " + u.getRole().toLowerCase()
                + " account is ready. Please log in.");
        window.showLogin();
    }
}
