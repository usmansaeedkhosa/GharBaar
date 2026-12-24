package com.gharbaar.presentation;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.domain.TenancyClaim;
import com.gharbaar.application.domain.Tenant;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  VerifyTenantsView  ->  UC-07 Verify Tenant  (Admin)
 * Method names = messages of SSD / SD UC-07:
 *   1: openPendingTenants()          -> displayUnverifiedTenants()
 *   4: selectTenant(tenantId)        -> displayTenantDetails()
 *   alt valid: 7: approveTenant(tenantId)          -> confirmTenantVerified("Verified")
 *   alt 5a:   12: rejectTenant(tenantId, reason)   -> confirmTenantRejected("Rejected")
 * =====================================================================
 */
public class VerifyTenantsView extends View {

    private final TableView<Tenant> table = new TableView<>();
    private final VBox detail = new VBox(14);

    public VerifyTenantsView(GharBaarSystem system, MainWindow window) { super(system, window); }

    @Override public String getTitle() { return "Verify Tenants"; }

    @Override
    protected Parent buildLayout() {
        TableColumn<Tenant, String> name = new TableColumn<>("Tenant");
        name.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        TableColumn<Tenant, String> user = new TableColumn<>("Username");
        user.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        TableColumn<Tenant, String> phone = new TableColumn<>("Phone");
        phone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        table.getColumns().setAll(List.of(name, user, phone));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No tenants are waiting for verification."));
        table.setPrefWidth(440);
        table.setPrefHeight(480);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, t) -> { if (t != null) selectTenant(t.getUserID()); });
        HBox.setHgrow(detail, Priority.ALWAYS);

        VBox page = new VBox(16, UiKit.label("Verify tenants", "h1"),
                UiKit.label("Check the proof document before a tenant can review a property.", "muted"),
                new HBox(20, table, detail));
        page.getStyleClass().add("page");
        openPendingTenants();
        return page;
    }

    // SD UC-07  1: openPendingTenants()
    public void openPendingTenants() {
        List<Tenant> tenants = attempt(() -> system.openPendingTenants());                   // SD step 2
        if (tenants != null) displayUnverifiedTenants(tenants);
    }

    public void displayUnverifiedTenants(List<Tenant> tenants) {
        table.getItems().setAll(tenants);
        detail.getChildren().setAll(UiKit.panel(UiKit.label(tenants.isEmpty()
                ? "All caught up - no tenants waiting." : "Select a tenant on the left.", "muted")));
    }

    // SD UC-07  4: selectTenant(tenantId)
    public void selectTenant(int tenantId) {
        Tenant t = attempt(() -> system.selectTenant(tenantId));                             // SD step 5
        if (t != null) displayTenantDetails(t);
    }

    public void displayTenantDetails(Tenant t) {
        VBox claims = new VBox(12);
        for (TenancyClaim c : t.getClaims()) {
            String property = c.getListing() == null ? "(deleted listing)" : c.getListing().getTitle();
            VBox item = new VBox(6,
                    UiKit.label(property, "h3"),
                    UiKit.label("Lived there: " + c.getStartDate().format(UiKit.DATE) + "  to  " + c.getEndDate().format(UiKit.DATE)),
                    new HBox(8, UiKit.label("Claim status:", "muted"), UiKit.status(c.getStatus())),
                    c.isFlagged() ? UiKit.label("FLAGGED: dates overlap another tenant's claim for this property", "status-bad")
                                  : UiKit.label("No overlapping claims", "muted"),
                    UiKit.button("Open proof document", "plain", () -> openProof(c.getProofDocument())));
            item.setStyle("-fx-border-color: #e0d9d1 transparent transparent transparent; -fx-padding: 10 0 0 0;");
            claims.getChildren().add(item);
        }
        VBox panel = UiKit.panel(
                UiKit.label(t.getName(), "h2"),
                UiKit.label("Username: " + t.getUsername() + "   ·   Phone: " + t.getPhone(), "muted"),
                new HBox(8, UiKit.label("Tenant status:", "muted"), UiKit.status(t.getVerificationStatus())),
                UiKit.label("Tenancy claims", "field-label"), claims,
                new HBox(10,
                        UiKit.button("Approve tenant", "primary", () -> approveTenant(t.getUserID())),
                        UiKit.button("Reject...", "danger", () -> UiKit.askReason("Reject tenant",
                                "Reason (the tenant will see this):").ifPresent(r -> rejectTenant(t.getUserID(), r)))));
        detail.getChildren().setAll(panel);
    }

    private void openProof(String path) {
        String url = system.fileUrl(path);
        if (url == null) showMessage("The proof file \"" + path + "\" is not on this computer (demo data).");
        else UiKit.open(url);
    }

    // SD UC-07  7: approveTenant(tenantId)
    public void approveTenant(int tenantId) {
        if (attempt(() -> system.approveTenant(tenantId))) confirmTenantVerified("Verified");
    }

    // SD UC-07  12: rejectTenant(tenantId, reason)
    public void rejectTenant(int tenantId, String reason) {
        if (attempt(() -> system.rejectTenant(tenantId, reason))) confirmTenantRejected("Rejected");
    }

    public void confirmTenantVerified(String status) {
        confirm("Tenant verified", "Status: " + status + ". The tenant can now review the property's facilities.");
        openPendingTenants();
    }

    public void confirmTenantRejected(String status) {
        confirm("Tenant rejected", "Status: " + status + ". The tenant has been notified with your reason.");
        openPendingTenants();
    }
}
