package com.arunkumarsingh.fusionchat.Activities;


import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.daimajia.androidanimations.library.Techniques;
import com.daimajia.androidanimations.library.YoYo;
import com.arunkumarsingh.fusionchat.databinding.ActivitySignUpBinding;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.shashank.sony.fancytoastlib.FancyToast;

import java.util.concurrent.TimeUnit;

public class SignUpActivity extends AppCompatActivity {

    private ActivitySignUpBinding binding;
    private boolean aksIsBusy;
    private boolean aksIsCompletingCredential;
    private boolean aksHasOpenedCodeScreen;
    private PhoneAuthProvider.OnVerificationStateChangedCallbacks mCallbacks;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignUpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());



        binding.cpicker.registerCarrierNumberEditText(binding.number);

        binding.aksCompleteProfile.setOnClickListener(aksView ->
                com.arunkumarsingh.fusionchat.Services.AksAuthFlow.aksOpenRegistration(this));
        numberTextWatcher();
        if (FirebaseAuth.getInstance().getCurrentUser() != null) aksOpenAccount();

        binding.goBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                    aksOpenAccount();
                } else if (!binding.cpicker.isValidFullNumber()) {
                    binding.number.setError(getString(com.arunkumarsingh.fusionchat.R.string.aks_auth_number_invalid));
                } else {
                    sendOTP();
                }
            }
        });
    }

    private void numberTextWatcher() {
        binding.number.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (binding.number.getText().toString().length()==10)
                    hideKeyboard(binding.number);
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });
    }

    private void hideKeyboard(EditText editText) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
    }

    public void sendOTP() {
        if (aksIsBusy) return;
        aksIsBusy = true;
        aksHasOpenedCodeScreen = false;
        binding.goBtn.setVisibility(View.INVISIBLE);
        binding.loading.setVisibility(View.VISIBLE);

        mCallbacks = new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            @Override
            public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                if (aksHasOpenedCodeScreen || aksIsCompletingCredential) return;
                aksIsCompletingCredential = true;
                FirebaseAuth.getInstance().signInWithCredential(credential).addOnCompleteListener(aksTask -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (aksTask.isSuccessful()) aksOpenAccount();
                    else { aksRestoreControls(); com.arunkumarsingh.fusionchat.Services.AksPhoneAuthErrors.aksShow(SignUpActivity.this, aksTask.getException()); }
                });
            }

            @Override
            public void onVerificationFailed(@NonNull FirebaseException e) {
                aksRestoreControls();
                com.arunkumarsingh.fusionchat.Services.AksPhoneAuthErrors.aksShow(SignUpActivity.this, e);
            }

            @Override
            public void onCodeSent(@NonNull String verificationId,
                                   @NonNull PhoneAuthProvider.ForceResendingToken token) {
                if (aksIsCompletingCredential || aksHasOpenedCodeScreen) return;
                aksHasOpenedCodeScreen = true;
                aksRestoreControls();
                FancyToast.makeText(getApplicationContext(), "Code Sent!", FancyToast.LENGTH_LONG, FancyToast.SUCCESS, true).show();
                Intent intent = new Intent(getApplicationContext(), SignInActivity.class);
                intent.putExtra("number", binding.cpicker.getFullNumberWithPlus());
                intent.putExtra("formattedNumber", binding.cpicker.getFullNumberWithPlus());
                intent.putExtra("verificationId", verificationId);
                startActivity(intent);
                overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
            }
        };



        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                        .setPhoneNumber(binding.cpicker.getFullNumberWithPlus())       // Phone number to verify
                        .setTimeout(60L, TimeUnit.SECONDS) // Timeout and unit
                        .setActivity(this)                 // (optional) Activity for callback binding
                        // If no activity is passed, reCAPTCHA verification can not be used.
                        .setCallbacks(mCallbacks)          // OnVerificationStateChangedCallbacks
                        .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void aksRestoreControls() {
        aksIsBusy = false;
        aksIsCompletingCredential = false;
        binding.goBtn.setVisibility(View.VISIBLE);
        binding.loading.setVisibility(View.INVISIBLE);
    }

    private void aksOpenAccount() {
        aksIsBusy = true;
        binding.goBtn.setVisibility(View.INVISIBLE);
        binding.loading.setVisibility(View.VISIBLE);
        binding.aksCompleteProfile.setVisibility(View.GONE);
        com.arunkumarsingh.fusionchat.Services.AksAuthFlow.aksOpenAccount(this, () -> {
            aksRestoreControls();
            if (FirebaseAuth.getInstance().getCurrentUser() != null) binding.aksCompleteProfile.setVisibility(View.VISIBLE);
        });
    }
}
