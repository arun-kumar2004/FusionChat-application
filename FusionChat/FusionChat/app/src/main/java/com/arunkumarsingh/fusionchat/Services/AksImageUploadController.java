package com.arunkumarsingh.fusionchat.Services;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import com.arunkumarsingh.fusionchat.R;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

/** Owns an upload and its download-URL lookup for one screen lifetime. */
public final class AksImageUploadController {
    public interface AksCallbacks {
        void aksBusy(boolean aksUploading);
        void aksUploaded(Uri aksUri);
        void aksFailed(int aksMessage);
    }
    private final Handler aksHandler = new Handler(Looper.getMainLooper());
    private AksCallbacks aksCallbacks;
    private UploadTask aksUpload;
    private int aksGeneration;
    private boolean aksDisposed;
    private Runnable aksTimeout;

    public AksImageUploadController(AksCallbacks aksCallbacks) { this.aksCallbacks = aksCallbacks; }
    public void aksUploadUri(StorageReference aksReference, Uri aksUri) {
        aksStart(aksReference, () -> aksReference.putFile(aksUri));
    }
    public void aksUploadJpeg(StorageReference aksReference, byte[] aksBytes) {
        aksStart(aksReference, () -> aksReference.putBytes(aksBytes,
                new StorageMetadata.Builder().setContentType("image/jpeg").build()));
    }
    private interface AksStartUpload { UploadTask aksStart(); }
    private void aksStart(StorageReference aksReference, AksStartUpload aksStart) {
        if (aksDisposed) return;
        String aksOwnerUid = com.google.firebase.auth.FirebaseAuth.getInstance().getUid();
        if (aksOwnerUid == null) { aksCallbacks.aksFailed(R.string.aks_photo_denied); return; }
        ++aksGeneration;
        if (aksUpload != null) aksUpload.cancel();
        if (aksTimeout != null) aksHandler.removeCallbacks(aksTimeout);
        int aksRequest = aksGeneration;
        aksCallbacks.aksBusy(true);
        aksTimeout = () -> {
            if (aksDisposed || aksRequest != aksGeneration) return;
            ++aksGeneration;
            if (aksUpload != null) aksUpload.cancel();
            aksCallbacks.aksBusy(false);
            aksCallbacks.aksFailed(R.string.aks_photo_timeout);
        };
        aksHandler.postDelayed(aksTimeout, 30000);
        try {
            aksUpload = aksStart.aksStart();
            aksUpload.continueWithTask(aksTask -> {
                if (!aksTask.isSuccessful()) throw aksTask.getException() != null ? aksTask.getException()
                        : new IllegalStateException("Image upload failed");
                return aksReference.getDownloadUrl();
            }).addOnCompleteListener(aksTask -> {
                if (aksDisposed || aksRequest != aksGeneration) return;
                aksHandler.removeCallbacks(aksTimeout);
                aksCallbacks.aksBusy(false);
                if (!java.util.Objects.equals(aksOwnerUid, com.google.firebase.auth.FirebaseAuth.getInstance().getUid())) {
                    aksCallbacks.aksFailed(R.string.aks_photo_denied);
                } else if (aksTask.isSuccessful()) aksCallbacks.aksUploaded(aksTask.getResult());
                else aksCallbacks.aksFailed(AksStorageErrors.aksMessage(aksTask.getException()));
            });
        } catch (SecurityException | IllegalArgumentException aksError) {
            aksHandler.removeCallbacks(aksTimeout);
            aksCallbacks.aksBusy(false);
            aksCallbacks.aksFailed(R.string.aks_photo_read_failed);
        }
    }
    public void aksDispose() {
        aksDisposed = true;
        ++aksGeneration;
        aksHandler.removeCallbacksAndMessages(null);
        if (aksUpload != null) aksUpload.cancel();
        aksCallbacks = null;
    }
}
