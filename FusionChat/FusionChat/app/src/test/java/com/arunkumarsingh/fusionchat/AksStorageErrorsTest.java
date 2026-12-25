package com.arunkumarsingh.fusionchat;

import com.arunkumarsingh.fusionchat.Services.AksStorageErrors;
import com.google.firebase.storage.StorageException;
import org.junit.Test;
import static org.junit.Assert.*;

public class AksStorageErrorsTest {
    @Test public void aksMissingBucketIsConfigurationFailure() {
        assertEquals(R.string.aks_photo_storage_unavailable,
                AksStorageErrors.aksMessageForCode(StorageException.ERROR_BUCKET_NOT_FOUND));
    }
    @Test public void aksDeniedAndQuotaHaveSpecificMessages() {
        assertEquals(R.string.aks_photo_denied,
                AksStorageErrors.aksMessageForCode(StorageException.ERROR_NOT_AUTHORIZED));
        assertEquals(R.string.aks_photo_quota,
                AksStorageErrors.aksMessageForCode(StorageException.ERROR_QUOTA_EXCEEDED));
    }
    @Test public void aksRetryExhaustionIsRecoverableTimeout() {
        assertEquals(R.string.aks_photo_timeout,
                AksStorageErrors.aksMessageForCode(StorageException.ERROR_RETRY_LIMIT_EXCEEDED));
    }
    @Test public void aksUnknownFailureDoesNotReportSuccess() {
        assertEquals(R.string.aks_media_send_failed, AksStorageErrors.aksMessageForCode(123));
    }
}
