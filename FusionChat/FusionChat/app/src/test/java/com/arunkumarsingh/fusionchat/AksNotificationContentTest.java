package com.arunkumarsingh.fusionchat;

import com.arunkumarsingh.fusionchat.Services.AksNotificationContent;
import org.junit.Test;
import static org.junit.Assert.*;

public class AksNotificationContentTest {
    @Test public void aksRejectsAbsentAndBlankBody() {
        assertNull(AksNotificationContent.aksCreate("Chat", null, "Fusion Chat"));
        assertNull(AksNotificationContent.aksCreate("Chat", "  ", "Fusion Chat"));
    }
    @Test public void aksDataOnlyBodyUsesFallbackTitle() {
        AksNotificationContent aksContent = AksNotificationContent.aksCreate(null, "Hello", "Fusion Chat");
        assertNotNull(aksContent);
        assertEquals("Fusion Chat", aksContent.aksTitle);
        assertEquals("Hello", aksContent.aksBody);
    }
    @Test public void aksPreservesProvidedContent() {
        AksNotificationContent aksContent = AksNotificationContent.aksCreate("Sender", "Message", "Fusion Chat");
        assertEquals("Sender", aksContent.aksTitle);
        assertEquals("Message", aksContent.aksBody);
    }
}
