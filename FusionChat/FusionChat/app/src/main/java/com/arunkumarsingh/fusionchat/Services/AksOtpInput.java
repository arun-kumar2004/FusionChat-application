package com.arunkumarsingh.fusionchat.Services;

public final class AksOtpInput {
    private AksOtpInput() { }
    public static boolean aksIsComplete(String aksCode) {
        return aksCode != null && aksCode.matches("[0-9]{6}");
    }
}
