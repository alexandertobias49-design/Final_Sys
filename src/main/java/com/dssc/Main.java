package com.dssc;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import com.dssc.util.WindowDragHelper;

public class Main extends Application {

    private double dragX, dragY;
    private boolean dragging;

    @Override
    public void start(Stage stage) throws Exception {
        Parent root = new FXMLLoader(
//                getClass().getResource("/com.dssc/view/auth/student/StudentDashboard.fxml")).load();
                getClass().getResource("/com.dssc/view/auth/Login.fxml")).load();
//               getClass().getResource("/com.dssc/view/auth/registration.fxml")).load();

       //Windows Minimize
        Button btnMin = (Button) root.lookup(".btn-minimize");
        Button btnFull = (Button) root.lookup(".btn-fullscreen");
        Button btnClose = (Button) root.lookup(".btn-close");

        btnMin.setOnAction(e -> stage.setIconified(true));
        btnFull.setOnAction(e -> WindowDragHelper.toggleMaximize(stage));
        btnClose.setOnAction(e -> stage.close());


        Scene scene = new Scene(root, 1190, 650);
        WindowDragHelper dragHelper = new WindowDragHelper();
        dragHelper.makeDraggable(scene, stage);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.F11) WindowDragHelper.toggleFullScreen(stage);
        });
        stage.initStyle(StageStyle.UNDECORATED);

        //end of Windows Close





        stage.setScene(scene);
        stage.setFullScreenExitHint("");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}