package com.arunkumarsingh.fusionchat;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.arunkumarsingh.fusionchat.Services.AksPhoneAuthErrors;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Explicit opt-in self-account audit; never prints profile contents or credentials. */
@RunWith(AndroidJUnit4.class)
public class AksFirebaseAccountAuditTest {
    @Test public void aksVerifyServerAccountAndProfile() {
        assumeTrue("Requires explicit account audit opt-in", "true".equals(
                InstrumentationRegistry.getArguments().getString("aks_run_audit")));
        HttpURLConnection aksConnection = null;
        try {
            FirebaseAuth aksAuth = FirebaseAuth.getInstance();
            FirebaseUser aksUser = aksAuth.getCurrentUser();
            assertNotNull("No authenticated Firebase session", aksUser);
            Tasks.await(aksUser.reload(), 20, TimeUnit.SECONDS);
            aksUser = aksAuth.getCurrentUser();
            assertNotNull("Server did not confirm the account", aksUser);
            System.out.println("AKS_AUDIT project=" + FirebaseApp.getInstance().getOptions().getProjectId());
            System.out.println("AKS_AUDIT auth_record=SERVER_CONFIRMED");
            String aksToken = Tasks.await(aksUser.getIdToken(false), 20, TimeUnit.SECONDS).getToken();
            String aksDatabase = FirebaseApp.getInstance().getOptions().getDatabaseUrl();
            assertNotNull("Database endpoint is not configured", aksDatabase);
            URL aksUrl = new URL(aksDatabase.replaceAll("/$", "") + "/Users/"
                    + android.net.Uri.encode(aksUser.getUid()) + ".json?auth=" + android.net.Uri.encode(aksToken));
            aksConnection = (HttpURLConnection) aksUrl.openConnection();
            aksConnection.setInstanceFollowRedirects(false);
            aksConnection.setConnectTimeout(10000);
            aksConnection.setReadTimeout(10000);
            int aksStatus = aksConnection.getResponseCode();
            System.out.println("AKS_AUDIT profile_http=" + aksStatus);
            if (aksStatus == 200) {
                String aksBody;
                try (java.io.InputStream aksInput = aksConnection.getInputStream();
                        java.io.ByteArrayOutputStream aksBytes = new java.io.ByteArrayOutputStream()) {
                    byte[] aksBuffer = new byte[2048]; int aksRead;
                    while ((aksRead = aksInput.read(aksBuffer)) != -1) {
                        aksBytes.write(aksBuffer, 0, aksRead);
                        if (aksBytes.size() > 65536) throw new IllegalStateException("Profile exceeds audit bound");
                    }
                    aksBody = new String(aksBytes.toByteArray(), StandardCharsets.UTF_8);
                }
                boolean aksExists = !"null".equals(aksBody.trim());
                System.out.println("AKS_AUDIT profile_exists=" + aksExists);
                if (aksExists) {
                    JSONObject aksProfile = new JSONObject(aksBody);
                    System.out.println("AKS_AUDIT profile_has_name=" + !aksProfile.optString("username").trim().isEmpty());
                }
            }
        } catch (Exception aksError) {
            Throwable aksCause = aksError;
            while (aksCause.getCause() != null) aksCause = aksCause.getCause();
            fail("Account audit failed: " + (aksCause instanceof Exception
                    ? AksPhoneAuthErrors.aksErrorCode((Exception) aksCause) : "UNKNOWN"));
        } finally {
            if (aksConnection != null) aksConnection.disconnect();
        }
    }
}
