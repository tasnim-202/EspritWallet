package com.espritwallet.service;

import com.espritwallet.model.Cheque;
import java.util.UUID;

public class ClearingService {

    /**
     * Simulates the interbank clearing process.
     */
    public void processClearing(Cheque cheque) {
        // Generate Clearing Reference
        cheque.setClearingReference("CLR-" + UUID.randomUUID().toString().toUpperCase());

        // Simulation: 90% success rate
        boolean success = Math.random() > 0.1;

        if (success) {
            cheque.setClearingStatus(Cheque.ClearingStatus.CLEARED);
            cheque.setStatus(Cheque.Status.VALIDATED);
        } else {
            cheque.setClearingStatus(Cheque.ClearingStatus.FAILED);
            cheque.setStatus(Cheque.Status.REJECTED);
            // Internal logic would refund the sender in ChequeService if this was real-time
            // But since this is a simulation, we'll assume the caller handles the failure state.
        }
    }
}
