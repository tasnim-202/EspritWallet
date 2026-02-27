module com.espritwallet {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.sql;
    requires java.desktop;
    requires com.github.librepdf.openpdf;
    requires opencv;
    requires jbcrypt;
    requires java.net.http;

    opens com.espritwallet to javafx.fxml;
    opens com.espritwallet.controller to javafx.fxml;
    opens com.espritwallet.model to javafx.fxml, javafx.base;

    exports com.espritwallet;
    exports com.espritwallet.controller;
    exports com.espritwallet.model;
    exports com.espritwallet.dao;
    exports com.espritwallet.service;
    exports com.espritwallet.services;
    exports com.espritwallet.utils;
    exports com.espritwallet.security;
}
