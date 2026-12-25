package com.arunkumarsingh.fusionchat;

import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.arunkumarsingh.fusionchat.Services.AksPhoneAuthErrors;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Opt-in integration check; credentials are provided at runtime, never embedded. */
@RunWith(AndroidJUnit4.class)
public class AksConfiguredPhoneAuthTest {
    @Test public void aksConfiguredTestAccountSignsIn() throws Exception {
        Bundle aksArgs = InstrumentationRegistry.getArguments();
        String aksPhone = aksArgs.getString("aks_test_phone");
        String aksCode = aksArgs.getString("aks_test_code");
        assumeTrue("Requires owner-configured fictional Firebase test credentials", aksPhone != null && aksCode != null);
        assertTrue("Test invocation requires a debug application", (InstrumentationRegistry.getInstrumentation()
                .getTargetContext().getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0);
        CountDownLatch aksComplete = new CountDownLatch(1);
        AtomicReference<Exception> aksFailure = new AtomicReference<>();
        AtomicBoolean aksIsSigningIn = new AtomicBoolean();
        FirebaseAuth aksAuth = FirebaseAuth.getInstance();
        try {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                // Firebase rejects real numbers with this testing setting enabled.
                aksAuth.getFirebaseAuthSettings().setAppVerificationDisabledForTesting(true);
                aksAuth.getFirebaseAuthSettings().setAutoRetrievedSmsCodeForPhoneNumber(aksPhone, aksCode);
                PhoneAuthProvider.verifyPhoneNumber(PhoneAuthOptions.newBuilder(aksAuth)
                        .setPhoneNumber(aksPhone).setTimeout(30L, TimeUnit.SECONDS)
                        .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                            private void aksSignIn(PhoneAuthCredential aksCredential) {
                                if (!aksIsSigningIn.compareAndSet(false, true)) return;
                                aksAuth.signInWithCredential(aksCredential).addOnCompleteListener(aksTask -> {
                                    if (!aksTask.isSuccessful()) aksFailure.set(aksTask.getException());
                                    aksComplete.countDown();
                                });
                            }
                            @Override public void onVerificationCompleted(@NonNull PhoneAuthCredential aksCredential) {
                                aksSignIn(aksCredential);
                            }
                            @Override public void onCodeSent(@NonNull String aksId,
                                    @NonNull PhoneAuthProvider.ForceResendingToken aksToken) {
                                aksSignIn(PhoneAuthProvider.getCredential(aksId, aksCode));
                            }
                            @Override public void onVerificationFailed(@NonNull FirebaseException aksError) {
                                aksFailure.set(aksError);
                                aksComplete.countDown();
                            }
                        }).build());
            });
            assertTrue("Firebase configured-test sign-in timed out", aksComplete.await(45, TimeUnit.SECONDS));
            if (aksFailure.get() != null) fail("Firebase configured-test sign-in failed: "
                    + AksPhoneAuthErrors.aksErrorCode(aksFailure.get()));
            assertNotNull("Firebase did not establish a session", aksAuth.getCurrentUser());
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                    aksAuth.getFirebaseAuthSettings().setAppVerificationDisabledForTesting(false));
        }
    }
}
