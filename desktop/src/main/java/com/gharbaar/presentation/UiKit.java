package com.gharbaar.presentation;

import com.gharbaar.application.domain.ClaimStatus;
import com.gharbaar.application.domain.ListingStatus;
import com.gharbaar.application.domain.PropertyStatus;
import com.gharbaar.application.domain.ReportStatus;
import com.gharbaar.application.domain.VerificationStatus;
import javafx.application.HostServices;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * =====================================================================
 * [LAYER: PRESENTATION]  UiKit
 * Small helpers shared by all views (labels, buttons, images, formats).
 * [GRASP: Pure Fabrication + High Cohesion]  only UI helpers, no logic.
 * =====================================================================
 */
public final class UiKit {

    private UiKit() { }

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
    private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();
    private static HostServices hostServices;

    public static void setHostServices(HostServices hs) { hostServices = hs; }

    /** Opens a file or web page in the default Windows program (proof documents). */
    public static void open(String url) { if (hostServices != null && url != null) hostServices.showDocument(url); }

    public static String stylesheet() {
        return UiKit.class.getResource("/com/gharbaar/presentation/gharbaar.css").toExternalForm();
    }

    public static void style(Alert a) {
        a.getDialogPane().getStylesheets().add(stylesheet());
        a.getDialogPane().setMinWidth(440);
    }

    // ---- text ----
    public static Label label(String text, String... styles) {
        Label l = new Label(text);
        l.getStyleClass().addAll(styles);
        return l;
    }

    public static Label wrap(String text, String... styles) {
        Label l = label(text, styles);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }

    public static Button button(String text, String style, Runnable onClick) {
        Button b = new Button(text);
        if (style != null) b.getStyleClass().add(style);
        b.setOnAction(e -> onClick.run());
        return b;
    }

    /** "Label" over an input. */
    public static VBox field(String label, Node input) {
        VBox box = new VBox(5, label(label, "field-label"), input);
        if (input instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    public static Region grow() {
        Region r = new Region();
        javafx.scene.layout.HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public static VBox panel(Node... children) {
        VBox v = new VBox(12, children);
        v.getStyleClass().add("panel");
        return v;
    }

    public static Optional<String> askReason(String title, String prompt) {
        TextInputDialog d = new TextInputDialog();
        d.setTitle(title);
        d.setHeaderText(title);
        d.setContentText(prompt);
        d.getDialogPane().getStylesheets().add(stylesheet());
        d.getDialogPane().setMinWidth(480);
        return d.showAndWait().map(String::trim);
    }

    // ---- formats ----
    public static String pkr(double amount) {
        return "Rs " + NumberFormat.getIntegerInstance(Locale.US).format(Math.round(amount));
    }

    /** Status text coloured green / amber / red (no pills, just coloured text). */
    public static Label status(Enum<?> s) {
        String text = switch (s) {
            case ListingStatus ls -> ls.label();
            case PropertyStatus ps -> ps.label();
            case VerificationStatus vs -> vs.label();
            case ClaimStatus cs -> cs.label();
            case ReportStatus rs -> rs.label();
            default -> s.name();
        };
        String n = s.name();
        String css = n.equals("VERIFIED") || n.equals("AVAILABLE") || n.equals("RESOLVED") ? "status-good"
                : n.equals("REJECTED") || n.equals("OCCUPIED") ? "status-bad" : "status-wait";
        return label(text, css);
    }

    // ---- images (loaded in the background so the screen does not freeze) ----
    public static Node image(String url, double w, double h) {
        StackPane box = new StackPane();
        box.setPrefSize(w, h);
        box.setMinSize(w, h);
        box.setMaxSize(w, h);
        box.getStyleClass().add("photo-placeholder");
        Rectangle clip = new Rectangle(w, h);
        clip.setArcWidth(6);
        clip.setArcHeight(6);
        box.setClip(clip);
        if (url == null) {
            box.getChildren().add(label("No photo", "muted", "small"));
            return box;
        }
        Image img = IMAGE_CACHE.computeIfAbsent(url, u -> new Image(u, 1000, 0, true, true, true));
        ImageView iv = new ImageView(img);
        iv.setPreserveRatio(true);
        // cover the box: scale by the shorter side
        Runnable fit = () -> {
            if (img.getWidth() <= 0) return;
            double scale = Math.max(w / img.getWidth(), h / img.getHeight());
            iv.setFitWidth(img.getWidth() * scale);
            iv.setFitHeight(img.getHeight() * scale);
        };
        img.progressProperty().addListener((o, a, b) -> { if (b.doubleValue() >= 1) fit.run(); });
        fit.run();
        box.setAlignment(Pos.CENTER);
        box.getChildren().add(iv);
        return box;
    }
}
