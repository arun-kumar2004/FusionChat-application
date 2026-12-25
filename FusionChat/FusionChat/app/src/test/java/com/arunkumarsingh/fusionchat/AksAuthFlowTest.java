package com.arunkumarsingh.fusionchat;

import com.arunkumarsingh.fusionchat.Services.AksAuthFlow;
import com.arunkumarsingh.fusionchat.Services.AksPhoneAuthErrors;
import org.junit.Test;
import static org.junit.Assert.*;

public class AksAuthFlowTest {
    @Test public void aksExistingProfileSkipsRegistration() { assertTrue(AksAuthFlow.aksHasProfile("Saved User")); }
    @Test public void aksMissingOrIncompleteProfileNeedsRegistration() {
        assertFalse(AksAuthFlow.aksHasProfile(null));
        assertFalse(AksAuthFlow.aksHasProfile("  "));
    }
    @Test public void aksConfigurationAndWrongCodeHaveDifferentMessages() {
        assertNotEquals(AksPhoneAuthErrors.aksMessageResource("ERROR_APP_NOT_AUTHORIZED"),
                AksPhoneAuthErrors.aksMessageResource("ERROR_INVALID_VERIFICATION_CODE"));
    }
    @Test public void aksUnknownFailureUsesSafeFallback() {
        assertEquals(AksPhoneAuthErrors.aksMessageResource(null), AksPhoneAuthErrors.aksMessageResource("UNRECOGNIZED"));
    }
}
