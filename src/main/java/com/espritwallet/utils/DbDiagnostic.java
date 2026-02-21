package com.espritwallet.utils;

import com.espritwallet.dao.ChequeDAO;
import com.espritwallet.model.Cheque;
import java.time.LocalDate;

public class DbDiagnostic {
    public static void main(String[] args) {
        try {
            System.out.println("Starting Database Diagnostics...");
            DatabaseConnection db = DatabaseConnection.getInstance();
            if (db.getConnection() == null) {
                System.err.println("Database Connection FAILED!");
                return;
            }
            System.out.println("Connected to: " + db.getConnection().getMetaData().getURL());

            ChequeDAO dao = new ChequeDAO();
            Cheque c = new Cheque();
            c.setChequeNumber("DIAG-" + System.currentTimeMillis());
            c.setSenderId(1); // Assuming admin or test user 1 exists
            c.setReceiverIban("TN5900112233445566778899");
            c.setReceiverBankId(1);
            c.setAmount(100.0);
            c.setIssueDate(LocalDate.now());
            c.setExpiryDate(LocalDate.now().plusMonths(1));
            c.setStatus(Cheque.Status.PENDING);
            c.setClearingStatus(Cheque.ClearingStatus.INTERNAL);
            c.setDescription("Diagnostic Test");

            System.out.println("Attempting to insert test cheque...");
            boolean success = dao.create(c);
            System.out.println("Insert result: " + success);

            if (!success) {
                // If it failed, let's check why manually if it didn't print
                System.err.println("Test insert failed. Check terminal for SQL error log.");
            } else {
                System.out.println("Test insert SUCCESSFUL! ID: " + c.getId());
                dao.delete(c.getId());
                System.out.println("Diagnostic cleanup done.");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
