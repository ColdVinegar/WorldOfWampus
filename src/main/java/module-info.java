module com.example.worldofwampus {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.example.worldofwampus to javafx.fxml;
    exports com.example.worldofwampus;
}