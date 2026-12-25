package com.arunkumarsingh.fusionchat.Services;

import com.arunkumarsingh.fusionchat.R;
import com.google.firebase.storage.StorageException;

public final class AksStorageErrors {
    private AksStorageErrors() { }
    public static int aksMessageForCode(int aksCode) {
        switch (aksCode) {
            case StorageException.ERROR_BUCKET_NOT_FOUND:
            case StorageException.ERROR_PROJECT_NOT_FOUND:
            case StorageException.ERROR_OBJECT_NOT_FOUND: return R.string.aks_photo_storage_unavailable;
            case StorageException.ERROR_NOT_AUTHENTICATED:
            case StorageException.ERROR_NOT_AUTHORIZED: return R.string.aks_photo_denied;
            case StorageException.ERROR_QUOTA_EXCEEDED: return R.string.aks_photo_quota;
            case StorageException.ERROR_RETRY_LIMIT_EXCEEDED: return R.string.aks_photo_timeout;
            default: return R.string.aks_media_send_failed;
        }
    }
    public static int aksMessage(Exception aksError) {
        if (aksError instanceof StorageException) {
            StorageException aksStorage = (StorageException) aksError;
            android.util.Log.w("AksStorage", "CODE_" + aksStorage.getErrorCode() + "_HTTP_" + aksStorage.getHttpResultCode());
            return aksMessageForCode(aksStorage.getErrorCode());
        }
        android.util.Log.w("AksStorage", "PHOTO_OPERATION_FAILED");
        return R.string.aks_media_send_failed;
    }
}
