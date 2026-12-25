package com.arunkumarsingh.fusionchat;

import com.arunkumarsingh.fusionchat.Services.AksChatUpdates;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class AksChatUpdatesTest {
    @Test public void aksReactionChangesBothCopiesWithoutOverwritingContent() {
        Map<String, Object> aksFields = new HashMap<>();
        aksFields.put("feeling", 2);
        Map<String, Object> aksUpdates = AksChatUpdates.aksMirror("sender", "receiver", "message", aksFields);
        assertEquals(2, aksUpdates.size());
        assertEquals(2, aksUpdates.get("chats/senderreceiver/message/feeling"));
        assertEquals(2, aksUpdates.get("chats/receiversender/message/feeling"));
        assertFalse(aksUpdates.containsKey("chats/senderreceiver/message"));
    }
    @Test public void aksDeletionClearsPhotoInBothCopies() {
        Map<String, Object> aksFields = new HashMap<>();
        aksFields.put("photo", null);
        Map<String, Object> aksUpdates = AksChatUpdates.aksMirror("a", "b", "id", aksFields);
        assertTrue(aksUpdates.containsKey("chats/ab/id/photo"));
        assertTrue(aksUpdates.containsKey("chats/ba/id/photo"));
        assertNull(aksUpdates.get("chats/ab/id/photo"));
        assertNull(aksUpdates.get("chats/ba/id/photo"));
    }
    @Test public void aksSelfChatUsesOnePath() {
        Map<String, Object> aksFields = new HashMap<>();
        aksFields.put("feeling", 1);
        assertEquals(1, AksChatUpdates.aksMirror("a", "a", "id", aksFields).size());
    }
}
