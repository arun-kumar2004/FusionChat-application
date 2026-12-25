package com.arunkumarsingh.fusionchat.Activities;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.CompoundButton;
import android.widget.Toast;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.camera.core.internal.utils.ImageUtil;

import com.arunkumarsingh.fusionchat.Models.Users;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.ActivitySettingsBinding;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.OnProgressListener;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.squareup.picasso.Picasso;
import java.util.HashMap;
import java.util.Map;

public class SettingsActivity extends AppCompatActivity {
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();


    private ActivitySettingsBinding binding;
    private com.arunkumarsingh.fusionchat.Services.AksImageUploadController aksPhotoUpload;
    private final android.os.Handler aksSaveHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private int aksSaveGeneration;
    private boolean aksHasChosenPhoto;
    private String aksSavedPhotoUrl;
    private String profilePicUrl ="https://firebasestorage.googleapis.com/v0/b/fusion-chat-official.appspot.com/o/profile_pictures%2Fdefault_profile_pic.png?alt=media&token=9a165c85-4792-48ad-8752-2d8f750d10d7&_gl=1*rkcn4s*_ga*MTEwMzY4MDE3MC4xNjc5OTE1MTc5*_ga_CW55HF8NVT*MTY5NjUxODIyNS43MC4xLjE2OTY1MjI2OTQuNjAuMC4w";
    private FirebaseDatabase database;
    private FirebaseStorage storage;
    private ActivityResultLauncher<String> mTakePic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_ACTION_BAR);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, SignUpActivity.class));
            finish();
            return;
        }
        database = FirebaseDatabase.getInstance();
        storage = FirebaseStorage.getInstance();

        binding.backArrow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        aksPhotoUpload = new com.arunkumarsingh.fusionchat.Services.AksImageUploadController(
                new com.arunkumarsingh.fusionchat.Services.AksImageUploadController.AksCallbacks() {
                    @Override public void aksBusy(boolean aksUploading) {
                        binding.submitBtn.setVisibility(View.VISIBLE);
                        binding.submitBtn.setEnabled(!aksUploading);
                        binding.updatedPic.setEnabled(!aksUploading);
                        binding.loading.setVisibility(aksUploading ? View.VISIBLE : View.INVISIBLE);
                    }
                    @Override public void aksUploaded(Uri aksUri) {
                        profilePicUrl = aksUri.toString();
                        updateNewDetails();
                    }
                    @Override public void aksFailed(int aksMessage) {
                        aksHasChosenPhoto = false;
                        profilePicUrl = aksSavedPhotoUrl;
                        Picasso.get().load(profilePicUrl).placeholder(R.drawable.default_profile_pic).into(binding.updatedPic);
                        com.google.android.material.snackbar.Snackbar.make(binding.getRoot(), aksMessage,
                                com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
                    }
                });

        // Setting the old details of user before update
        setOldDetails();

        binding.updatedPic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mTakePic.launch("image/*");
            }
        });


        mTakePic = registerForActivityResult(new ActivityResultContracts.GetContent(), aksUri -> {
            if (aksUri == null || FirebaseAuth.getInstance().getUid() == null) return;
            aksHasChosenPhoto = true;
            binding.updatedPic.setImageURI(aksUri);
            aksPhotoUpload.aksUploadUri(storage.getReference().child("profile_pictures")
                    .child(FirebaseAuth.getInstance().getUid()), aksUri);
        });

        // Now updating on btn click
        binding.submitBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateNewDetails();
            }
        });

    }

    private void setOldDetails() {
        aksSubscriptions.aksListenOnce(database.getReference().child("Users").child(FirebaseAuth.getInstance().getCurrentUser().getUid())
                , new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Users user = snapshot.getValue(Users.class);
                            if (user == null) return;

                            String previousName = user.getUsername();
                            binding.updatedName.setText(previousName);

                            String about = user.getAbout();
                            binding.about.setText(about);


                            aksSavedPhotoUrl = user.getProfilePicResId();
                            if (!aksHasChosenPhoto) {
                                profilePicUrl = aksSavedPhotoUrl;
                                Picasso.get().load(profilePicUrl).placeholder(R.drawable.default_profile_pic).into(binding.updatedPic);
                            }
                        }

                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });

    }

    private void updateNewDetails() {
        String updatedName = binding.updatedName.getText().toString();
        String about = binding.about.getText().toString();
        if (updatedName.trim().isEmpty())
            binding.updatedName.setError("Enter Username");
        else {
            Map<String, Object> obj = new HashMap<>();
            obj.put("username", updatedName);
            obj.put("about", about);
            obj.put("profilePicResId", profilePicUrl);
            String aksUid = FirebaseAuth.getInstance().getUid();
            if (aksUid == null) { finish(); return; }
            binding.submitBtn.setEnabled(false);
            binding.loading.setVisibility(View.VISIBLE);
            int aksRequest = ++aksSaveGeneration;
            Runnable aksTimeout = () -> {
                if (aksRequest != aksSaveGeneration || isDestroyed() || isFinishing()) return;
                ++aksSaveGeneration;
                binding.submitBtn.setEnabled(true);
                binding.loading.setVisibility(View.INVISIBLE);
                Toast.makeText(this, R.string.aks_profile_save_unconfirmed, Toast.LENGTH_LONG).show();
            };
            aksSaveHandler.postDelayed(aksTimeout, 20000);
            database.getReference().child("Users").child(aksUid).updateChildren(obj)
                    .addOnCompleteListener(aksTask -> {
                        if (aksRequest != aksSaveGeneration || isDestroyed() || isFinishing()) return;
                        aksSaveHandler.removeCallbacks(aksTimeout);
                        binding.submitBtn.setEnabled(true);
                        binding.loading.setVisibility(View.INVISIBLE);
                        if (aksTask.isSuccessful() && profilePicUrl != null) {
                            aksSavedPhotoUrl = profilePicUrl;
                            aksHasChosenPhoto = false;
                            Picasso.get().invalidate(profilePicUrl);
                            Picasso.get().load(profilePicUrl).placeholder(R.drawable.default_profile_pic).into(binding.updatedPic);
                        }
                        Toast.makeText(this, aksTask.isSuccessful() ? R.string.aks_profile_saved
                                : R.string.aks_profile_save_failed, Toast.LENGTH_LONG).show();
                    });
        }

    }

    private void switchThemeMode() {
        try {
            int nightMode = AppCompatDelegate.getDefaultNightMode();
            if (nightMode == AppCompatDelegate.MODE_NIGHT_YES) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        startActivity(new Intent(SettingsActivity.this, MainActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    public void onDestroy() {
        ++aksSaveGeneration;
        aksSaveHandler.removeCallbacksAndMessages(null);
        if (aksPhotoUpload != null) aksPhotoUpload.aksDispose();
        aksSubscriptions.aksClear();
        super.onDestroy();
    }
}