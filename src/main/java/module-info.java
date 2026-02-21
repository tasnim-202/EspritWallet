module com.espritwallet {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.sql;
    requires com.github.librepdf.openpdf;

    opens com.espritwallet to javafx.fxml;
    opens com.espritwallet.controller to javafx.fxml;
    opens com.espritwallet.model to javafx.fxml, javafx.base;

    exports com.espritwallet;
    exports com.espritwallet.controller;
    exports com.espritwallet.model;
    exports com.espritwallet.dao;
    exports com.espritwallet.service;
    exports com.espritwallet.utils;
    exports com.espritwallet.security;
}
