package com.arunkumarsingh.fusionchat.Services;

import android.app.Activity;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import com.arunkumarsingh.fusionchat.Activities.MainActivity;
import com.arunkumarsingh.fusionchat.Activities.UserDataActivity;
import com.arunkumarsingh.fusionchat.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AksAuthFlow {
    private AksAuthFlow() { }
    public interface AksFailureListener { void aksOnFailure(int aksMessage); }
    public static void aksOpenRegistration(Activity aksActivity) {
        FirebaseUser aksUser = FirebaseAuth.getInstance().getCurrentUser();
        if (aksUser == null) return;
        Intent aksIntent = new Intent(aksActivity, UserDataActivity.class);
        aksIntent.putExtra("number", aksUser.getPhoneNumber());
        aksActivity.startActivity(aksIntent);
        aksActivity.finish();
    }
    public static boolean aksHasProfile(String aksName) {
        return aksName != null && !aksName.trim().isEmpty();
    }
    public static void aksOpenAccount(Activity aksActivity, Runnable aksOnFailure) {
        aksOpenAccount(aksActivity, (AksFailureListener) aksMessage -> {
            android.widget.Toast.makeText(aksActivity, aksMessage, android.widget.Toast.LENGTH_LONG).show();
            aksOnFailure.run();
        });
    }
    public static void aksOpenAccount(Activity aksActivity, AksFailureListener aksFailure) {
        FirebaseUser aksUser = FirebaseAuth.getInstance().getCurrentUser();
        if (aksUser == null) { aksFailure.aksOnFailure(R.string.aks_auth_code_expired); return; }
        Handler aksHandler = new Handler(Looper.getMainLooper());
        AtomicBoolean aksCompleted = new AtomicBoolean();
        Runnable aksTimeout = () -> {
            if (aksCompleted.compareAndSet(false, true) && !aksActivity.isFinishing() && !aksActivity.isDestroyed()) {
                aksFailure.aksOnFailure(R.string.aks_account_timeout);
            }
        };
        aksHandler.postDelayed(aksTimeout, 20000);
        FirebaseDatabase.getInstance().getReference().child("Users").child(aksUser.getUid())
                .child("username").get().addOnCompleteListener(aksTask -> {
                    if (!aksCompleted.compareAndSet(false, true)) return;
                    aksHandler.removeCallbacks(aksTimeout);
                    if (aksActivity.isFinishing() || aksActivity.isDestroyed()) return;
                    FirebaseUser aksCurrent = FirebaseAuth.getInstance().getCurrentUser();
                    if (aksCurrent == null || !aksCurrent.getUid().equals(aksUser.getUid())) {
                        aksFailure.aksOnFailure(R.string.aks_auth_code_expired);
                        return;
                    }
                    if (!aksTask.isSuccessful()) {
                        boolean aksDenied = aksTask.getException() != null && aksTask.getException().getMessage() != null
                                && aksTask.getException().getMessage().contains("Permission denied");
                        android.util.Log.w("AksAccountFlow", aksDenied ? "PERMISSION_DENIED" : "PROFILE_READ_FAILED");
                        aksFailure.aksOnFailure(aksDenied ? R.string.aks_account_denied : R.string.aks_account_load_failed);
                        return;
                    }
                    Object aksName = aksTask.getResult().getValue();
                    Intent aksIntent = new Intent(aksActivity, aksHasProfile(aksName instanceof String ? (String) aksName : null)
                            ? MainActivity.class : UserDataActivity.class);
                    aksIntent.putExtra("number", aksUser.getPhoneNumber());
                    aksIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    aksActivity.startActivity(aksIntent);
                    aksActivity.finish();
                });
    }
}
