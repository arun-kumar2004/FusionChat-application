package com.arunkumarsingh.fusionchat.Activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.Services.AksAuthFlow;
import com.arunkumarsingh.fusionchat.Services.AksOtpInput;
import com.arunkumarsingh.fusionchat.Services.AksPhoneAuthErrors;
import com.arunkumarsingh.fusionchat.databinding.ActivitySignInBinding;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import java.util.concurrent.TimeUnit;

public class SignInActivity extends AppCompatActivity {
    private ActivitySignInBinding aksBinding;
    private String aksVerificationId;
    private String aksNumber;
    private PhoneAuthProvider.ForceResendingToken aksResendToken;
    private final Handler aksHandler = new Handler(Looper.getMainLooper());
    private int aksAttempt;
    private int aksResendAttempt;
    private boolean aksIsBusy;
    private boolean aksIsEditing;
    private boolean aksIsResending;
    private EditText[] aksBoxes;

    @Override protected void onCreate(Bundle aksState) {
        super.onCreate(aksState);
        aksBinding = ActivitySignInBinding.inflate(getLayoutInflater());
        setContentView(aksBinding.getRoot());
        aksNumber = getIntent().getStringExtra("formattedNumber");
        aksVerificationId = aksState == null ? getIntent().getStringExtra("verificationId")
                : aksState.getString("verificationId");
        if (aksState != null) aksResendToken = aksState.getParcelable("aks_resend_token");
        if (aksNumber == null || aksVerificationId == null) {
            startActivity(new Intent(this, SignUpActivity.class));
            finish();
            return;
        }
        aksBinding.number.setText(aksNumber);
        aksBoxes = new EditText[]{aksBinding.box1, aksBinding.box2, aksBinding.box3,
                aksBinding.box4, aksBinding.box5, aksBinding.box6};
        for (int aksIndex = 0; aksIndex < aksBoxes.length; aksIndex++) aksWatchBox(aksIndex);
        aksBinding.aksCompleteProfile.setOnClickListener(aksView -> AksAuthFlow.aksOpenRegistration(this));
        aksBinding.verifyBtn.setOnClickListener(aksView -> aksVerify());
        aksBinding.resendCodeBtn.setOnClickListener(aksView -> aksResend());
        aksBinding.aksChangeNumber.setOnClickListener(aksView -> {
            ++aksAttempt;
            ++aksResendAttempt;
            finish();
        });
    }

    private void aksWatchBox(int aksIndex) {
        aksBoxes[aksIndex].addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence aksText, int aksStart, int aksCount, int aksAfter) { }
            @Override public void onTextChanged(CharSequence aksText, int aksStart, int aksBefore, int aksCount) { }
            @Override public void afterTextChanged(Editable aksText) {
                if (aksIsEditing) return;
                String aksValue = aksText.toString();
                if (aksValue.length() > 1) {
                    aksIsEditing = true;
                    int aksCount = Math.min(aksValue.length(), aksBoxes.length - aksIndex);
                    for (int aksOffset = 0; aksOffset < aksCount; aksOffset++) {
                        aksBoxes[aksIndex + aksOffset].setText(String.valueOf(aksValue.charAt(aksOffset)));
                    }
                    aksIsEditing = false;
                    aksBoxes[Math.min(aksIndex + aksCount, 5)].requestFocus();
                    if (aksIndex + aksCount == 6) aksHideKeyboard();
                } else if (aksValue.length() == 1 && aksIndex < 5) aksBoxes[aksIndex + 1].requestFocus();
                else if (aksValue.length() == 1) aksHideKeyboard();
            }
        });
        aksBoxes[aksIndex].setOnKeyListener((aksView, aksKey, aksEvent) -> {
            if (aksKey == KeyEvent.KEYCODE_DEL && aksEvent.getAction() == KeyEvent.ACTION_DOWN
                    && aksBoxes[aksIndex].length() == 0 && aksIndex > 0) {
                aksBoxes[aksIndex - 1].requestFocus();
                aksBoxes[aksIndex - 1].setSelection(aksBoxes[aksIndex - 1].length());
            }
            return false;
        });
    }

    private void aksVerify() {
        if (aksIsBusy || aksIsResending) return;
        aksHideKeyboard();
        StringBuilder aksCode = new StringBuilder();
        for (EditText aksBox : aksBoxes) aksCode.append(aksBox.getText());
        if (!AksOtpInput.aksIsComplete(aksCode.toString())) {
            aksShowError(R.string.aks_auth_code_incomplete);
            return;
        }
        aksSignIn(PhoneAuthProvider.getCredential(aksVerificationId, aksCode.toString()));
    }

    private void aksSignIn(PhoneAuthCredential aksCredential) {
        if (aksIsBusy) return;
        aksSetBusy(true);
        int aksRequest = ++aksAttempt;
        aksShowStatus(R.string.aks_verifying_code);
        Runnable aksTimeout = () -> {
            if (aksRequest != aksAttempt || isDestroyed() || isFinishing()) return;
            ++aksAttempt;
            aksSetBusy(false);
            aksShowError(R.string.aks_auth_request_timeout);
        };
        aksHandler.postDelayed(aksTimeout, 30000);
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            aksHandler.removeCallbacks(aksTimeout);
            aksLoadAccount(aksRequest);
            return;
        }
        FirebaseAuth.getInstance().signInWithCredential(aksCredential).addOnCompleteListener(aksTask -> {
            if (aksRequest != aksAttempt || isDestroyed() || isFinishing()) return;
            aksHandler.removeCallbacks(aksTimeout);
            if (aksTask.isSuccessful()) aksLoadAccount(aksRequest);
            else {
                aksSetBusy(false);
                AksPhoneAuthErrors.aksShow(this, aksTask.getException());
                aksShowError(AksPhoneAuthErrors.aksMessageResource(AksPhoneAuthErrors.aksErrorCode(aksTask.getException())));
            }
        });
    }

    private void aksLoadAccount(int aksRequest) {
        aksShowStatus(R.string.aks_loading_account);
        AksAuthFlow.aksOpenAccount(this, (AksAuthFlow.AksFailureListener) aksMessage -> {
            if (aksRequest != aksAttempt || isDestroyed() || isFinishing()) return;
            aksSetBusy(false);
            aksShowError(aksMessage);
            if (FirebaseAuth.getInstance().getCurrentUser() != null) aksBinding.aksCompleteProfile.setVisibility(View.VISIBLE);
        });
    }

    private void aksResend() {
        if (aksIsBusy || !aksBinding.resendCodeBtn.isEnabled()) return;
        int aksRequest = ++aksResendAttempt;
        aksIsResending = true;
        aksBinding.verifyBtn.setEnabled(false);
        aksBinding.resendCodeBtn.setEnabled(false);
        aksShowStatus(R.string.aks_requesting_code);
        aksHandler.postDelayed(() -> {
            if (aksRequest != aksResendAttempt || isDestroyed() || isFinishing()) return;
            ++aksResendAttempt;
            aksIsResending = false;
            aksBinding.verifyBtn.setEnabled(true);
            aksBinding.resendCodeBtn.setEnabled(true);
            aksShowError(R.string.aks_auth_request_timeout);
        }, 60000);
        PhoneAuthOptions.Builder aksOptions = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                .setPhoneNumber(aksNumber).setTimeout(60L, TimeUnit.SECONDS).setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override public void onVerificationCompleted(@NonNull PhoneAuthCredential aksCredential) {
                        if (aksRequest != aksResendAttempt) return;
                        ++aksResendAttempt;
                        aksIsResending = false;
                        aksBinding.verifyBtn.setEnabled(true);
                        aksBinding.resendCodeBtn.setEnabled(true);
                        aksSignIn(aksCredential);
                    }
                    @Override public void onVerificationFailed(@NonNull FirebaseException aksError) {
                        if (aksRequest != aksResendAttempt) return;
                        ++aksResendAttempt;
                        aksIsResending = false;
                        aksBinding.verifyBtn.setEnabled(true);
                        aksBinding.resendCodeBtn.setEnabled(true);
                        AksPhoneAuthErrors.aksShow(SignInActivity.this, aksError);
                        aksShowError(AksPhoneAuthErrors.aksMessageResource(AksPhoneAuthErrors.aksErrorCode(aksError)));
                    }
                    @Override public void onCodeSent(@NonNull String aksId, @NonNull PhoneAuthProvider.ForceResendingToken aksToken) {
                        if (aksRequest != aksResendAttempt) return;
                        ++aksResendAttempt;
                        aksIsResending = false;
                        aksBinding.verifyBtn.setEnabled(true);
                        aksVerificationId = aksId;
                        aksResendToken = aksToken;
                        aksBinding.resendCodeBtn.setEnabled(true);
                        aksShowStatus(R.string.aks_code_ready);
                    }
                });
        if (aksResendToken != null) aksOptions.setForceResendingToken(aksResendToken);
        PhoneAuthProvider.verifyPhoneNumber(aksOptions.build());
    }

    private void aksSetBusy(boolean aksBusy) {
        aksIsBusy = aksBusy;
        aksBinding.verifyBtn.setVisibility(View.VISIBLE);
        aksBinding.verifyBtn.setEnabled(!aksBusy && !aksIsResending);
        aksBinding.resendCodeBtn.setEnabled(!aksBusy && !aksIsResending);
        aksBinding.signInLoading.setVisibility(aksBusy ? View.VISIBLE : View.INVISIBLE);
    }
    private void aksShowError(int aksMessage) {
        aksShowStatus(aksMessage);
        aksBinding.aksAuthStatus.setTextColor(com.google.android.material.color.MaterialColors.getColor(
                aksBinding.aksAuthStatus, com.google.android.material.R.attr.colorError));
    }
    private void aksShowStatus(int aksMessage) {
        aksBinding.aksAuthStatus.setTextColor(aksBinding.descriptionToVerify.getCurrentTextColor());
        aksBinding.aksAuthStatus.setText(aksMessage);
        aksBinding.aksAuthStatus.setVisibility(View.VISIBLE);
    }
    private void aksHideKeyboard() {
        InputMethodManager aksKeyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (aksKeyboard != null) aksKeyboard.hideSoftInputFromWindow(aksBinding.getRoot().getWindowToken(), 0);
    }
    @Override protected void onSaveInstanceState(@NonNull Bundle aksState) {
        aksState.putString("verificationId", aksVerificationId);
        aksState.putParcelable("aks_resend_token", aksResendToken);
        super.onSaveInstanceState(aksState);
    }
    @Override protected void onDestroy() {
        ++aksAttempt;
        ++aksResendAttempt;
        aksHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
