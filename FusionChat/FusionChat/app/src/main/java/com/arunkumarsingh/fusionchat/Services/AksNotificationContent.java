package com.arunkumarsingh.fusionchat.Services;

/** Validated display content shared by notification and data-only FCM payloads. */
public final class AksNotificationContent {
    public final String aksTitle;
    public final String aksBody;

    private AksNotificationContent(String aksTitle, String aksBody) {
        this.aksTitle = aksTitle;
        this.aksBody = aksBody;
    }

    public static AksNotificationContent aksCreate(String aksTitle, String aksBody, String aksFallbackTitle) {
        if (aksBody == null || aksBody.trim().isEmpty()) return null;
        return new AksNotificationContent(aksTitle == null || aksTitle.trim().isEmpty()
                ? aksFallbackTitle : aksTitle, aksBody);
    }
}
