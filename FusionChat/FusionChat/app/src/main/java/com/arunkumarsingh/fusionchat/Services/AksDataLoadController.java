package com.arunkumarsingh.fusionchat.Services;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import com.arunkumarsingh.fusionchat.R;
import com.google.firebase.database.DatabaseError;

/** One view-lifetime owner for bounded loading, empty, failure and retry UI. */
public final class AksDataLoadController {
    public interface AksScheduler {
        void aksPost(Runnable aksWork, long aksDelay);
        void aksRemove(Runnable aksWork);
    }
    private final View aksRoot;
    private final TextView aksMessage;
    private final View aksProgress;
    private final View aksRetry;
    private final Runnable aksStopAnimation;
    private final AksScheduler aksScheduler;
    private Runnable aksTimeout;
    private boolean aksIsDisposed;
    private int aksGeneration;

    public AksDataLoadController(View aksRoot, Runnable aksStopAnimation) {
        this(aksRoot, aksStopAnimation, new AksScheduler() {
            private final Handler aksHandler = new Handler(Looper.getMainLooper());
            @Override public void aksPost(Runnable aksWork, long aksDelay) { aksHandler.postDelayed(aksWork, aksDelay); }
            @Override public void aksRemove(Runnable aksWork) { aksHandler.removeCallbacks(aksWork); }
        });
    }
    public AksDataLoadController(View aksRoot, Runnable aksStopAnimation, AksScheduler aksScheduler) {
        this.aksRoot = aksRoot;
        this.aksStopAnimation = aksStopAnimation;
        this.aksScheduler = aksScheduler;
        aksMessage = aksRoot.findViewById(R.id.aks_data_message);
        aksProgress = aksRoot.findViewById(R.id.aks_data_progress);
        aksRetry = aksRoot.findViewById(R.id.aks_data_retry);
    }
    public void aksStart(Runnable aksReload) {
        if (aksIsDisposed) return;
        aksCancelTimeout();
        aksRoot.setVisibility(View.VISIBLE);
        aksProgress.setVisibility(View.VISIBLE);
        aksRetry.setVisibility(View.GONE);
        aksMessage.setText(R.string.aks_data_loading);
        aksRetry.setOnClickListener(aksView -> aksReload.run());
        int aksRequest = ++aksGeneration;
        aksTimeout = () -> {
            if (!aksIsDisposed && aksRequest == aksGeneration) aksError(null);
        };
        aksScheduler.aksPost(aksTimeout, 15000);
    }
    public void aksResult(boolean aksIsEmpty, int aksEmptyMessage) {
        if (aksIsDisposed) return;
        aksFinish();
        aksRetry.setVisibility(View.GONE);
        aksMessage.setText(aksEmptyMessage);
        aksRoot.setVisibility(aksIsEmpty ? View.VISIBLE : View.GONE);
    }
    public void aksError(DatabaseError aksError) {
        if (aksIsDisposed) return;
        aksFinish();
        aksRoot.setVisibility(View.VISIBLE);
        aksRetry.setVisibility(View.VISIBLE);
        aksMessage.setText(aksError != null && aksError.getCode() == DatabaseError.PERMISSION_DENIED
                ? R.string.aks_data_denied : R.string.aks_data_unavailable);
    }
    private void aksFinish() {
        ++aksGeneration;
        aksCancelTimeout();
        aksProgress.setVisibility(View.GONE);
        aksStopAnimation.run();
    }
    private void aksCancelTimeout() {
        if (aksTimeout != null) aksScheduler.aksRemove(aksTimeout);
        aksTimeout = null;
    }
    public void aksDispose() {
        aksIsDisposed = true;
        ++aksGeneration;
        aksCancelTimeout();
        aksRetry.setOnClickListener(null);
    }
}
