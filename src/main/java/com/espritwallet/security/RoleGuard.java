package com.espritwallet.security;

import com.espritwallet.model.User;

public class RoleGuard {

    public static boolean canValidateCheque(User user) {
        return user != null && user.isAdmin();
    }

    public static boolean canCancelCheque(User user, int chequeSenderId) {
        return user != null && user.getId() == chequeSenderId;
    }

    public static boolean canRejectCheque(User user) {
        return user != null && user.isAdmin();
    }
    
    public static boolean canViewAdminDashboard(User user) {
        return user != null && user.isAdmin();
    }
}
