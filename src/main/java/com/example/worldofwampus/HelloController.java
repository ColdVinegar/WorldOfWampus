package com.example.worldofwampus;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;

public class HelloController {
    @FXML
    private Canvas canvas;
    private GraphicsContext graphics;

    @FXML
    void initialize(){
        graphics = canvas.getGraphicsContext2D();
    }

    @FXML
    void onGenerateClicked(){

    }
}
