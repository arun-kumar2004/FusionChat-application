package com.arunkumarsingh.fusionchat.Activities;

import android.content.Intent;
import android.graphics.drawable.AnimationDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.arunkumarsingh.fusionchat.Models.Users;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.ActivityUserDataBinding;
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
import com.shashank.sony.fancytoastlib.FancyToast;
import com.squareup.picasso.Picasso;
public class UserDataActivity extends AppCompatActivity {
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();

    private ActivityUserDataBinding binding;
    private com.arunkumarsingh.fusionchat.Services.AksImageUploadController aksPhotoUpload;
    private boolean aksHasEditedProfile;
    private boolean aksIsApplyingProfile;
    private boolean aksHasSelectedPhoto;
    private int aksSaveAttempt;
    private final android.os.Handler aksProfileHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private FirebaseDatabase database;
    private FirebaseStorage storage;
    private ActivityResultLauncher<String> mTakePic;
    private String photoUrl = "https://firebasestorage.googleapis.com/v0/b/fusion-chat-official.appspot.com/o/profile_pictures%2Fdefault_profile_pic.png?alt=media&token=9a165c85-4792-48ad-8752-2d8f750d10d7&_gl=1*rkcn4s*_ga*MTEwMzY4MDE3MC4xNjc5OTE1MTc5*_ga_CW55HF8NVT*MTY5NjUxODIyNS43MC4xLjE2OTY1MjI2OTQuNjAuMC4w";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUserDataBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, SignUpActivity.class));
            finish();
            return;
        }
        database = FirebaseDatabase.getInstance();
        storage = FirebaseStorage.getInstance();

        aksPhotoUpload = new com.arunkumarsingh.fusionchat.Services.AksImageUploadController(
                new com.arunkumarsingh.fusionchat.Services.AksImageUploadController.AksCallbacks() {
                    @Override public void aksBusy(boolean aksUploading) {
                        binding.goBtn.setVisibility(View.VISIBLE);
                        binding.goBtn.setEnabled(!aksUploading);
                        binding.firstProfilePic.setEnabled(!aksUploading);
                        binding.plusImg.setEnabled(!aksUploading);
                        binding.loading.setVisibility(aksUploading ? View.VISIBLE : View.INVISIBLE);
                    }
                    @Override public void aksUploaded(Uri aksUri) {
                        photoUrl = aksUri.toString();
                        aksHasSelectedPhoto = true;
                        Picasso.get().invalidate(photoUrl);
                        Picasso.get().load(photoUrl).placeholder(R.drawable.default_profile_pic).into(binding.firstProfilePic);
                    }
                    @Override public void aksFailed(int aksMessage) {
                        Picasso.get().load(photoUrl).placeholder(R.drawable.default_profile_pic).into(binding.firstProfilePic);
                        com.google.android.material.snackbar.Snackbar.make(binding.getRoot(), aksMessage,
                                com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
                    }
                });
        aksTrackEdits(binding.firstUserName);
        aksTrackEdits(binding.firstAbout);
        startDynamicBG();
        setOldDetails(); //If user have already setup profile before

        String number = getIntent().getStringExtra("number");


        binding.firstProfilePic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mTakePic.launch("image/*");
            }
        });
        binding.plusImg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mTakePic.launch("image/*");
            }
        });

        mTakePic = registerForActivityResult(new ActivityResultContracts.GetContent(), aksUri -> {
            if (aksUri == null || FirebaseAuth.getInstance().getUid() == null) return;
            binding.firstProfilePic.setImageURI(aksUri);
            aksPhotoUpload.aksUploadUri(storage.getReference().child("profile_pictures")
                    .child(FirebaseAuth.getInstance().getUid()), aksUri);
        });

        binding.goBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String username = binding.firstUserName.getText().toString();
                String about = binding.firstAbout.getText().toString();
                uploadUsersData(username, number, photoUrl, about);
            }
        });

    }

    private void aksTrackEdits(android.widget.EditText aksField) {
        aksField.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence aksText, int aksStart, int aksCount, int aksAfter) { }
            @Override public void onTextChanged(CharSequence aksText, int aksStart, int aksBefore, int aksCount) {
                if (!aksIsApplyingProfile) aksHasEditedProfile = true;
            }
            @Override public void afterTextChanged(android.text.Editable aksText) { }
        });
    }

    private void startDynamicBG() {
        AnimationDrawable drawable = (AnimationDrawable) binding.userDataActivityLayout.getBackground();
        drawable.setEnterFadeDuration(1000);
        drawable.setExitFadeDuration(1000);
        drawable.start();
    }

    private void uploadUsersData(String username, String number, String profilePicUrl, String about) {
        if (username.trim().isEmpty())
            binding.firstUserName.setError("Enter Username");
        else {
            String aksUid = FirebaseAuth.getInstance().getUid();
            if (aksUid == null) { finish(); return; }
            java.util.Map<String, Object> aksFields = new java.util.HashMap<>();
            aksFields.put("username", username.trim());
            if (number != null) aksFields.put("number", number);
            if (aksHasSelectedPhoto) aksFields.put("profilePicResId", profilePicUrl);
            if (!about.isEmpty()) aksFields.put("about", about);
            if (!binding.goBtn.isEnabled()) return;
            binding.goBtn.setEnabled(false);
            int aksRequest = ++aksSaveAttempt;
            Runnable aksTimeout = () -> {
                if (aksRequest != aksSaveAttempt || isDestroyed() || isFinishing()) return;
                ++aksSaveAttempt;
                binding.goBtn.setEnabled(true);
                android.widget.Toast.makeText(this, R.string.aks_profile_save_unconfirmed,
                        android.widget.Toast.LENGTH_LONG).show();
            };
            aksProfileHandler.postDelayed(aksTimeout, 20000);
            database.getReference().child("Users").child(aksUid).updateChildren(aksFields)
                    .addOnCompleteListener(this, aksTask -> {
                        if (aksRequest != aksSaveAttempt) return;
                        aksProfileHandler.removeCallbacks(aksTimeout);
                        binding.goBtn.setEnabled(true);
                        if (aksTask.isSuccessful()) {
                            startActivity(new Intent(this, MainActivity.class));
                            finish();
                        } else {
                            android.widget.Toast.makeText(this, R.string.aks_profile_save_failed,
                                    android.widget.Toast.LENGTH_LONG).show();
                        }
                    });
        }
    }


    private void setOldDetails() {

        binding.goBtn.setVisibility(View.VISIBLE);
        binding.nameLoading.setVisibility(View.INVISIBLE);
        binding.aboutLoading.setVisibility(View.INVISIBLE);
        aksSubscriptions.aksListenOnce(database.getReference().child("Users").child(FirebaseAuth.getInstance().getCurrentUser().getUid()), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (aksHasEditedProfile || aksHasSelectedPhoto) return;
                if (snapshot.exists()) {
                    aksIsApplyingProfile = true;
                    Users user = snapshot.getValue(Users.class);
                            if (user == null) { aksIsApplyingProfile = false; return; }

                    String previousName = user.getUsername();
                    binding.firstUserName.setText(previousName);

                    String about = user.getAbout();
                    binding.firstAbout.setText(about);

                    String profilePicUrl = user.getProfilePicResId();

                    Picasso.get().load(profilePicUrl).placeholder(R.drawable.default_profile_pic).into(binding.firstProfilePic);
                    photoUrl = profilePicUrl;

                    binding.firstUserName.setHint("Name");
                    binding.firstAbout.setHint("About Section");
                    aksIsApplyingProfile = false;
                }
                    binding.nameLoading.setVisibility(View.INVISIBLE);
                    binding.aboutLoading.setVisibility(View.INVISIBLE);
                     binding.goBtn.setVisibility(View.VISIBLE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.nameLoading.setVisibility(View.INVISIBLE);
                binding.aboutLoading.setVisibility(View.INVISIBLE);
                binding.goBtn.setVisibility(View.VISIBLE);
                FancyToast.makeText(getApplicationContext(), "Error!", FancyToast.LENGTH_LONG, FancyToast.ERROR, true).show();
            }
        });

    }


    @Override
    public void onDestroy() {
        ++aksSaveAttempt;
        if (aksPhotoUpload != null) aksPhotoUpload.aksDispose();
        aksProfileHandler.removeCallbacksAndMessages(null);
        aksSubscriptions.aksClear();
        super.onDestroy();
    }
}
