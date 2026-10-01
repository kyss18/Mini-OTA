package com.Mini_OTA.rebuild.util.constant;

// Which flow issued a password reset/change session: a logged-in change request, forgot password,
// or an admin forcing the user to change their password.
public enum PasswordResetPurpose {
    FORGOT_PASSWORD,
    CHANGE_PASSWORD,
    ADMIN_FORCED_CHANGE
}
