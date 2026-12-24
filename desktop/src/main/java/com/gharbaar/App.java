package com.gharbaar;

import com.gharbaar.application.GharBaarSystem;
import com.gharbaar.application.service.LocalFileStorage;
import com.gharbaar.persistence.MySQLPersistenceHandler;
import com.gharbaar.presentation.MainWindow;
import com.gharbaar.presentation.UiKit;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * =====================================================================
 * GharBaar: Real Estate (Rental) Management System  -  JavaFX entry point
 *
 * [3-TIER ARCHITECTURE]  one package (folder) per layer:
 *   com.gharbaar.presentation  -> PRESENTATION layer (JavaFX views, 1 per use case)
 *   com.gharbaar.application   -> APPLICATION / business layer
 *        .controller  7 GRASP controllers   .domain  domain classes of the DCD
 *        .service     Session, PasswordHasher, Notifier, FileStorage, SortStrategy
 *        GharBaarSystem  = GoF Facade used by every view
 *   com.gharbaar.persistence   -> PERSISTENCE / data layer (JDBC + MySQL)
 *
 * Calls only go DOWN:  presentation -> application -> persistence -> MySQL
 * =====================================================================
 */
public class App extends Application {

    @Override
    public void start(Stage stage) {
        UiKit.setHostServices(getHostServices());

        // [GoF: Facade] built with its PARAMETERIZED constructor:
        //   which database  -> MySQLPersistenceHandler  (persistence layer)
        //   which storage   -> LocalFileStorage("uploads")
        GharBaarSystem system = new GharBaarSystem(new MySQLPersistenceHandler(), new LocalFileStorage("uploads"));

        MainWindow window = new MainWindow(stage, system);
        window.showLogin();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
