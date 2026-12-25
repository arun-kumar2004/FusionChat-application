package com.arunkumarsingh.fusionchat;

import com.arunkumarsingh.fusionchat.Services.AksOtpInput;
import org.junit.Test;
import static org.junit.Assert.*;

public class AksOtpInputTest {
    @Test public void aksAcceptsSixDigitsIncludingLeadingZero() {
        assertTrue(AksOtpInput.aksIsComplete("012345"));
    }
    @Test public void aksRejectsMissingAndWrongLength() {
        assertFalse(AksOtpInput.aksIsComplete(null));
        assertFalse(AksOtpInput.aksIsComplete(""));
        assertFalse(AksOtpInput.aksIsComplete("12345"));
        assertFalse(AksOtpInput.aksIsComplete("1234567"));
    }
    @Test public void aksRejectsNonDigits() {
        assertFalse(AksOtpInput.aksIsComplete("12a456"));
        assertFalse(AksOtpInput.aksIsComplete(" 12345"));
    }
}
