package com.arunkumarsingh.fusionchat.Services;

import android.content.Context;
import android.widget.Toast;
import com.arunkumarsingh.fusionchat.R;
import com.google.firebase.auth.FirebaseAuthException;

public final class AksPhoneAuthErrors {
    private AksPhoneAuthErrors() { }

    public static int aksMessageResource(String aksCode) {
        if (aksCode == null) return R.string.aks_auth_failed;
        switch (aksCode) {
            case "ERROR_INVALID_PHONE_NUMBER": return R.string.aks_auth_number_invalid;
            case "ERROR_INVALID_VERIFICATION_CODE": return R.string.aks_auth_code_invalid;
            case "ERROR_SESSION_EXPIRED": return R.string.aks_auth_code_expired;
            case "ERROR_TOO_MANY_REQUESTS": case "ERROR_QUOTA_EXCEEDED": return R.string.aks_auth_rate_limited;
            case "ERROR_NETWORK_REQUEST_FAILED": return R.string.aks_auth_network;
            case "ERROR_APP_NOT_AUTHORIZED": case "ERROR_INVALID_APP_CREDENTIAL":
            case "ERROR_CAPTCHA_CHECK_FAILED": case "ERROR_OPERATION_NOT_ALLOWED":
            case "BILLING_NOT_ENABLED": return R.string.aks_auth_configuration;
            default: return R.string.aks_auth_failed;
        }
    }

    public static String aksErrorCode(Exception aksException) {
        String aksCode = aksException instanceof FirebaseAuthException
                ? ((FirebaseAuthException) aksException).getErrorCode() : "UNKNOWN";
        if (aksException instanceof com.google.firebase.FirebaseNetworkException) aksCode = "ERROR_NETWORK_REQUEST_FAILED";
        if (aksException instanceof com.google.firebase.FirebaseTooManyRequestsException) aksCode = "ERROR_TOO_MANY_REQUESTS";
        if (aksException != null && aksException.getMessage() != null
                && aksException.getMessage().contains("BILLING_NOT_ENABLED")) aksCode = "BILLING_NOT_ENABLED";
        return aksCode;
    }

    public static void aksShow(Context aksContext, Exception aksException) {
        String aksCode = aksErrorCode(aksException);
        // Only the SDK error identifier is logged, never exception text/phone/OTP/credential.
        android.util.Log.w("AksPhoneAuth", aksCode.matches("[A-Z_]+") ? aksCode : "UNKNOWN");
        Toast.makeText(aksContext, aksMessageResource(aksCode), Toast.LENGTH_LONG).show();
    }
}
