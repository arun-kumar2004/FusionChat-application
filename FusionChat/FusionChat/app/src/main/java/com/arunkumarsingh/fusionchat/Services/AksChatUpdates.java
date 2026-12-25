package com.arunkumarsingh.fusionchat.Services;

import java.util.LinkedHashMap;
import java.util.Map;

/** Produces one atomic update while preserving the existing directional room IDs. */
public final class AksChatUpdates {
    private AksChatUpdates() { }

    public static Map<String, Object> aksMirror(String aksSenderUid, String aksReceiverUid,
            String aksMessageId, Map<String, Object> aksFields) {
        Map<String, Object> aksUpdates = new LinkedHashMap<>();
        for (Map.Entry<String, Object> aksField : aksFields.entrySet()) {
            aksUpdates.put("chats/" + aksSenderUid + aksReceiverUid + "/" + aksMessageId + "/" + aksField.getKey(), aksField.getValue());
            aksUpdates.put("chats/" + aksReceiverUid + aksSenderUid + "/" + aksMessageId + "/" + aksField.getKey(), aksField.getValue());
        }
        return aksUpdates;
    }
}
