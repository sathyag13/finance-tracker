package com.example;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.sql.*;

public class PersonalFinanceTracker extends Application {

    private TableView<Transaction> table;
    private ObservableList<Transaction> data;
    private Label summaryLabel;
    private Connection conn;
    private PieChart pieChart;

    @Override
    public void start(Stage stage) {
        connectDatabase();
        createTableIfNotExists();

        data = FXCollections.observableArrayList();
        loadTransactions();

        table = new TableView<>();
        table.setItems(data);

        TableColumn<Transaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(cell -> cell.getValue().typeProperty());

        TableColumn<Transaction, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(cell -> cell.getValue().categoryProperty());

        TableColumn<Transaction, Double> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(cell -> cell.getValue().amountProperty().asObject());

        table.getColumns().addAll(typeCol, categoryCol, amountCol);

        // Input fields
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("Income", "Expense");

        TextField categoryField = new TextField();
        categoryField.setPromptText("Category");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount");

        Button addBtn = new Button("Add");
        addBtn.setOnAction(e -> {
            String type = typeBox.getValue();
            String category = categoryField.getText();
            double amount;

            try {
                amount = Double.parseDouble(amountField.getText());
            } catch (NumberFormatException ex) {
                showAlert("Invalid amount!");
                return;
            }

            if (type == null || category.isEmpty()) {
                showAlert("Please enter all fields!");
                return;
            }

            Transaction t = new Transaction(type, category, amount);
            data.add(t);
            saveTransaction(t);

            categoryField.clear();
            amountField.clear();
            updateSummary();
            updatePieChart();
        });

        HBox inputBox = new HBox(10, typeBox, categoryField, amountField, addBtn);
        inputBox.setPadding(new Insets(10));

        summaryLabel = new Label();
        updateSummary();

        pieChart = new PieChart();
        pieChart.setTitle("Finance Summary");
        updatePieChart();

        BorderPane root = new BorderPane();
        root.setTop(inputBox);
        root.setCenter(table);
        root.setBottom(summaryLabel);
        root.setRight(pieChart);

        Scene scene = new Scene(root, 750, 500);
        stage.setTitle("Personal Finance Tracker");
        stage.setScene(scene);
        stage.show();
    }

    private void connectDatabase() {
        try {
            // This will create 'finance.db' file in your project root if it doesn't exist
            conn = DriverManager.getConnection("jdbc:sqlite:finance.db");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createTableIfNotExists() {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS transactions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "type TEXT, " +
                    "category TEXT, " +
                    "amount REAL)");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void saveTransaction(Transaction t) {
        String sql = "INSERT INTO transactions(type, category, amount) VALUES(?,?,?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, t.getType());
            pstmt.setString(2, t.getCategory());
            pstmt.setDouble(3, t.getAmount());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadTransactions() {
        data.clear();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM transactions")) {
            while (rs.next()) {
                data.add(new Transaction(
                        rs.getString("type"),
                        rs.getString("category"),
                        rs.getDouble("amount")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void updateSummary() {
        double income = data.stream().filter(t -> t.getType().equals("Income"))
                .mapToDouble(Transaction::getAmount).sum();
        double expense = data.stream().filter(t -> t.getType().equals("Expense"))
                .mapToDouble(Transaction::getAmount).sum();

        summaryLabel.setText("Total Income: " + income + " | Total Expense: " + expense +
                " | Balance: " + (income - expense));
    }

    private void updatePieChart() {
        double income = data.stream().filter(t -> t.getType().equals("Income"))
                .mapToDouble(Transaction::getAmount).sum();
        double expense = data.stream().filter(t -> t.getType().equals("Expense"))
                .mapToDouble(Transaction::getAmount).sum();

        pieChart.setData(FXCollections.observableArrayList(
                new PieChart.Data("Income", income),
                new PieChart.Data("Expense", expense)
        ));
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}