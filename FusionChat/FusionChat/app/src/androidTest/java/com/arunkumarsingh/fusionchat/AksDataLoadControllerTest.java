package com.arunkumarsingh.fusionchat;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.arunkumarsingh.fusionchat.Services.AksDataLoadController;
import com.google.firebase.database.DatabaseError;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AksDataLoadControllerTest {
    private static final class AksScheduler implements AksDataLoadController.AksScheduler {
        Runnable aksPending;
        @Override public void aksPost(Runnable aksWork, long aksDelay) { aksPending = aksWork; }
        @Override public void aksRemove(Runnable aksWork) { if (aksPending == aksWork) aksPending = null; }
    }
    @Test public void aksNoResponseStopsLoadingAndOffersRetry() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            View aksRoot = LayoutInflater.from(InstrumentationRegistry.getInstrumentation().getTargetContext())
                    .inflate(R.layout.aks_data_state, null, false);
            AksScheduler aksScheduler = new AksScheduler();
            int[] aksStops = {0}; int[] aksRetries = {0};
            AksDataLoadController aksState = new AksDataLoadController(aksRoot, () -> aksStops[0]++, aksScheduler);
            aksState.aksStart(() -> aksRetries[0]++);
            assertEquals(View.VISIBLE, aksRoot.findViewById(R.id.aks_data_progress).getVisibility());
            aksScheduler.aksPending.run();
            assertEquals(View.GONE, aksRoot.findViewById(R.id.aks_data_progress).getVisibility());
            assertEquals(1, aksStops[0]);
            assertEquals(aksRoot.getContext().getString(R.string.aks_data_unavailable),
                    ((TextView) aksRoot.findViewById(R.id.aks_data_message)).getText().toString());
            aksRoot.findViewById(R.id.aks_data_retry).performClick();
            assertEquals(1, aksRetries[0]);
            aksState.aksDispose();
        });
    }
    @Test public void aksEmptyResultIsNotAnErrorAndCancelsTimeout() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            View aksRoot = LayoutInflater.from(InstrumentationRegistry.getInstrumentation().getTargetContext())
                    .inflate(R.layout.aks_data_state, null, false);
            AksScheduler aksScheduler = new AksScheduler();
            AksDataLoadController aksState = new AksDataLoadController(aksRoot, () -> { }, aksScheduler);
            aksState.aksStart(() -> { });
            Runnable aksOldTimeout = aksScheduler.aksPending;
            aksState.aksResult(true, R.string.aks_status_empty);
            aksOldTimeout.run();
            assertEquals(aksRoot.getContext().getString(R.string.aks_status_empty),
                    ((TextView) aksRoot.findViewById(R.id.aks_data_message)).getText().toString());
            assertEquals(View.GONE, aksRoot.findViewById(R.id.aks_data_retry).getVisibility());
            assertNull(aksScheduler.aksPending);
            aksState.aksDispose();
        });
    }
    @Test public void aksDeniedAccessHasPersistentError() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            View aksRoot = LayoutInflater.from(InstrumentationRegistry.getInstrumentation().getTargetContext())
                    .inflate(R.layout.aks_data_state, null, false);
            AksScheduler aksScheduler = new AksScheduler();
            AksDataLoadController aksState = new AksDataLoadController(aksRoot, () -> { }, aksScheduler);
            aksState.aksStart(() -> { });
            aksState.aksError(DatabaseError.fromCode(DatabaseError.PERMISSION_DENIED));
            assertEquals(aksRoot.getContext().getString(R.string.aks_data_denied),
                    ((TextView) aksRoot.findViewById(R.id.aks_data_message)).getText().toString());
            aksState.aksDispose();
        });
    }
}
