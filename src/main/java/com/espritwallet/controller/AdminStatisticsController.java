package com.espritwallet.controller;

import com.espritwallet.service.StatisticsService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.*;
import javafx.scene.control.Label;

import java.net.URL;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * AdminStatisticsController – Populates the Statistics & Analytics dashboard
 * with data from StatisticsService. Uses JavaFX built-in charts only.
 */
public class AdminStatisticsController implements Initializable {

    // ── Summary Labels ──────────────────────────────────────────
    @FXML private Label totalUsersLabel;
    @FXML private Label activeUsersLabel;
    @FXML private Label suspendedUsersLabel;

    // ── Charts ──────────────────────────────────────────────────
    @FXML private PieChart statusPieChart;
    @FXML private PieChart accountTypePieChart;
    @FXML private LineChart<String, Number> newUsersLineChart;
    @FXML private BarChart<String, Number> topBalancesBarChart;
    @FXML private LineChart<String, Number> transactionsLineChart;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        System.out.println("[AdminStatisticsController] Initializing charts...");
        loadAllStatistics();
    }

    /**
     * Refresh button handler – reloads all chart data from the database.
     */
    @FXML
    private void handleRefresh() {
        System.out.println("[AdminStatisticsController] Refreshing statistics...");
        loadAllStatistics();
    }

    /**
     * Master method that calls all individual loaders.
     */
    private void loadAllStatistics() {
        loadSummaryCards();
        loadStatusPieChart();
        loadAccountTypePieChart();
        loadNewUsersLineChart();
        loadTopBalancesBarChart();
        loadTransactionsLineChart();
        System.out.println("[AdminStatisticsController] All charts loaded.");
    }

    // ── 1. Summary Cards ────────────────────────────────────────
    private void loadSummaryCards() {
        int total = StatisticsService.getTotalUsers();
        int active = StatisticsService.getActiveUsersCount();
        int suspended = total - active;

        totalUsersLabel.setText(String.valueOf(total));
        activeUsersLabel.setText(String.valueOf(active));
        suspendedUsersLabel.setText(String.valueOf(suspended));
    }

    // ── 2. Active vs Suspended PieChart ─────────────────────────
    private void loadStatusPieChart() {
        Map<String, Number> data = StatisticsService.getUserStatusCounts();
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();

        for (Map.Entry<String, Number> entry : data.entrySet()) {
            String label = entry.getKey() + " (" + entry.getValue() + ")";
            pieData.add(new PieChart.Data(label, entry.getValue().doubleValue()));
        }

        // If no data, add a placeholder
        if (pieData.isEmpty()) {
            pieData.add(new PieChart.Data("Aucune donnée", 1));
        }

        statusPieChart.setData(pieData);
        statusPieChart.setTitle(null); // Title is in the label above
    }

    // ── 3. Account Type Distribution PieChart ───────────────────
    private void loadAccountTypePieChart() {
        Map<String, Number> data = StatisticsService.getAccountTypeDistribution();
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();

        for (Map.Entry<String, Number> entry : data.entrySet()) {
            String label = entry.getKey() + " (" + entry.getValue() + ")";
            pieData.add(new PieChart.Data(label, entry.getValue().doubleValue()));
        }

        if (pieData.isEmpty()) {
            pieData.add(new PieChart.Data("Aucune donnée", 1));
        }

        accountTypePieChart.setData(pieData);
        accountTypePieChart.setTitle(null);
    }

    // ── 4. New Users Per Month LineChart ─────────────────────────
    private void loadNewUsersLineChart() {
        newUsersLineChart.getData().clear();

        Map<String, Number> data = StatisticsService.getNewUsersPerMonth();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Nouveaux utilisateurs");

        for (Map.Entry<String, Number> entry : data.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }

        // If no data, show at least an empty series
        if (series.getData().isEmpty()) {
            series.getData().add(new XYChart.Data<>("N/A", 0));
        }

        newUsersLineChart.getData().add(series);
        newUsersLineChart.setLegendVisible(false);
    }

    // ── 5. Top 5 Users by Balance BarChart ──────────────────────
    private void loadTopBalancesBarChart() {
        topBalancesBarChart.getData().clear();

        Map<String, Number> data = StatisticsService.getTop5UsersByBalance();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Solde (TND)");

        for (Map.Entry<String, Number> entry : data.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }

        if (series.getData().isEmpty()) {
            series.getData().add(new XYChart.Data<>("N/A", 0));
        }

        topBalancesBarChart.getData().add(series);
        topBalancesBarChart.setLegendVisible(false);
    }

    // ── 6. Transactions Per Month LineChart ──────────────────────
    private void loadTransactionsLineChart() {
        transactionsLineChart.getData().clear();

        Map<String, Number> data = StatisticsService.getTransactionsPerMonth();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Transactions");

        for (Map.Entry<String, Number> entry : data.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }

        if (series.getData().isEmpty()) {
            series.getData().add(new XYChart.Data<>("N/A", 0));
        }

        transactionsLineChart.getData().add(series);
        transactionsLineChart.setLegendVisible(false);
    }
}
