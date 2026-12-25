package com.arunkumarsingh.fusionchat.Activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.arunkumarsingh.fusionchat.Adapters.MessageAdapter;
import com.arunkumarsingh.fusionchat.Models.MessageModel;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.ActivityChatScreenBinding;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.squareup.picasso.Picasso;


import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class ChatScreenActivity extends AppCompatActivity {
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();

    private ActivityChatScreenBinding binding;
    private com.arunkumarsingh.fusionchat.Services.AksImageUploadController aksPhotoUpload;
    private com.google.android.material.snackbar.Snackbar aksMediaProgress;
    private final Handler aksMediaHandler = new Handler(android.os.Looper.getMainLooper());
    private int aksMediaGeneration;
    private final Handler aksTypingHandler = new Handler(android.os.Looper.getMainLooper());
    private ActivityResultLauncher<Void> aksTakePhoto;
    private FirebaseAuth firebaseAuth;
    private FirebaseStorage storage;
        String senderUid;

    String profilePicResId;
    String token;
    String username;
    String receiverUid;
        private Calendar calendar;
    private ActivityResultLauncher<String> mTakePic;
    private FirebaseDatabase database;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatScreenBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar2);

        firebaseAuth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        storage = FirebaseStorage.getInstance();
        calendar = Calendar.getInstance();

        senderUid = firebaseAuth.getUid();
        receiverUid = getIntent().getStringExtra("userID");

        if (senderUid == null || receiverUid == null || receiverUid.trim().isEmpty()) {
            finish();
            return;
        }

        //Getting the information of receiver from UserAdapter to toolbar

        profilePicResId = getIntent().getStringExtra("profilePicResId");
        username = getIntent().getStringExtra("username");
        token = getIntent().getStringExtra("token");

        //Set the profilePic and username of user on profile
        binding.usernameOnChatScreen.setText(username);
        Picasso.get().load(profilePicResId).placeholder(R.drawable.default_profile_pic).into(binding.profilePic);


        aksPhotoUpload = new com.arunkumarsingh.fusionchat.Services.AksImageUploadController(
                new com.arunkumarsingh.fusionchat.Services.AksImageUploadController.AksCallbacks() {
                    @Override public void aksBusy(boolean aksUploading) { aksSetMediaBusy(aksUploading, R.string.aks_photo_uploading); }
                    @Override public void aksUploaded(Uri aksUri) { aksPublishPhoto(aksUri); }
                    @Override public void aksFailed(int aksMessage) {
                        com.google.android.material.snackbar.Snackbar.make(binding.getRoot(), aksMessage,
                                com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
                    }
                });

        aksTakePhoto = registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), aksBitmap -> {
            if (aksBitmap == null) return;
            java.io.ByteArrayOutputStream aksBytes = new java.io.ByteArrayOutputStream();
            aksBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, aksBytes);
            StorageReference aksReference = storage.getReference().child("chats").child(java.util.UUID.randomUUID().toString());
            aksPhotoUpload.aksUploadJpeg(aksReference, aksBytes.toByteArray());
        });
        binding.camera.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    aksTakePhoto.launch(null);
                } catch (android.content.ActivityNotFoundException aksError) {
                    Toast.makeText(ChatScreenActivity.this, R.string.aks_camera_unavailable, Toast.LENGTH_LONG).show();
                }

            }
        });


        final Handler handler = aksTypingHandler;
        binding.messagebox.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                database.getReference().child("presence").child(senderUid).setValue("typing...");
                handler.removeCallbacksAndMessages(null);
                handler.postDelayed(userStoppedTyping,1000);
            }

            Runnable userStoppedTyping = new Runnable() {
                @Override
                public void run() {
                    database.getReference().child("presence").child(senderUid).setValue("Online");
                }
            };
        });

        aksSubscriptions.aksListen(database.getReference().child("presence").child(receiverUid), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if(snapshot.exists()) {
                    String status = snapshot.getValue(String.class);
                    if(status != null && !status.isEmpty()) {
                        if(status.equals("Offline")) {
                            binding.presence.setVisibility(View.GONE);
                        } else {
                            binding.presence.setText(status);
                            binding.presence.setVisibility(View.VISIBLE);
                        }
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });


        binding.backarrow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        final ArrayList<MessageModel> messageModels = new ArrayList<>();
        final MessageAdapter messageAdapter = new MessageAdapter(messageModels,this,receiverUid);
        binding.chatRecyclerview.setAdapter(messageAdapter);
        binding.chatRecyclerview.setLayoutManager(new LinearLayoutManager(this));

        //Standard logic to know who sent message to whom
        final String senderRoom = senderUid + receiverUid;
        final String receiverRoom = receiverUid + senderUid;




        binding.attachment.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mTakePic.launch("image/*");
            }
        });

        mTakePic = registerForActivityResult(new ActivityResultContracts.GetContent(), aksUri -> {
            if (aksUri == null) return;
            StorageReference aksReference = storage.getReference().child("chats").child(java.util.UUID.randomUUID().toString());
            aksPhotoUpload.aksUploadUri(aksReference, aksUri);
        });

        aksSubscriptions.aksListen(database.getReference().child("chats")
                .child(senderRoom)
                , new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        messageModels.clear();
                        for(DataSnapshot dataSnapshot : snapshot.getChildren()){
                            MessageModel messageModel = dataSnapshot.getValue(MessageModel.class);
                            if (messageModel == null || messageModel.getUid() == null || messageModel.getMessage() == null) continue;
                            messageModel.setMessageId(dataSnapshot.getKey());
                            messageModels.add(messageModel);
                        }
                        //Changes the recyclerView items in runtime
                        messageAdapter.notifyDataSetChanged();
                        binding.chatRecyclerview.smoothScrollToPosition(messageModels.size());
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                   //     Toast.makeText(ChatScreenActivity.this, error.getMessage().toString(), Toast.LENGTH_SHORT).show();
                    }
                });

        binding.profilePic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showProfilePictureDialog(profilePicResId,username);
            }
        });

        binding.send.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendTheMessage(senderUid,senderRoom,receiverRoom);
            }
        });
    }

    private void sendTheMessage(String senderUid , String senderRoom , String receiverRoom) {
        String aksMessage = binding.messagebox.getText().toString();
        if (aksMessage.trim().isEmpty() || !binding.send.isEnabled()) return;
        String aksMessageId = database.getReference().push().getKey();
        if (aksMessageId == null) return;
        MessageModel aksModel = new MessageModel(senderUid, aksMessage, System.currentTimeMillis());
        Map<String, Object> aksUpdates = new HashMap<>();
        aksUpdates.put("chats/" + senderRoom + "/" + aksMessageId, aksModel);
        aksUpdates.put("chats/" + receiverRoom + "/" + aksMessageId, aksModel);
        binding.send.setEnabled(false);
        database.getReference().updateChildren(aksUpdates).addOnCompleteListener(aksTask -> {
            if (isFinishing() || isDestroyed()) return;
            binding.send.setEnabled(true);
            if (aksTask.isSuccessful()) {
                if (binding.messagebox.getText().toString().equals(aksMessage)) binding.messagebox.setText("");

            } else {
                Toast.makeText(this, R.string.aks_message_send_failed, Toast.LENGTH_LONG).show();
            }
        });
    }


    private void aksSetMediaBusy(boolean aksBusy, int aksMessage) {
        binding.attachment.setEnabled(!aksBusy);
        binding.camera.setEnabled(!aksBusy);
        if (aksMediaProgress != null) aksMediaProgress.dismiss();
        if (aksBusy) {
            aksMediaProgress = com.google.android.material.snackbar.Snackbar.make(binding.getRoot(), aksMessage,
                    com.google.android.material.snackbar.Snackbar.LENGTH_INDEFINITE);
            aksMediaProgress.show();
        }
    }
    private void aksPublishPhoto(Uri aksUri) {
        if (!java.util.Objects.equals(senderUid, FirebaseAuth.getInstance().getUid())) {
            aksSetMediaBusy(false, R.string.aks_media_send_failed);
            return;
        }
        String aksMessageId = database.getReference().push().getKey();
        if (aksMessageId == null) return;
        MessageModel aksModel = new MessageModel(senderUid, "photo", System.currentTimeMillis());
        aksModel.setPhoto(aksUri.toString());
        Map<String, Object> aksUpdates = new HashMap<>();
        aksUpdates.put("chats/" + senderUid + receiverUid + "/" + aksMessageId, aksModel);
        aksUpdates.put("chats/" + receiverUid + senderUid + "/" + aksMessageId, aksModel);
        aksSetMediaBusy(true, R.string.aks_photo_sending);
        int aksRequest = ++aksMediaGeneration;
        Runnable aksTimeout = () -> {
            if (aksRequest != aksMediaGeneration || isDestroyed() || isFinishing()) return;
            ++aksMediaGeneration;
            aksSetMediaBusy(false, R.string.aks_media_send_failed);
            Toast.makeText(this, R.string.aks_photo_send_unconfirmed, Toast.LENGTH_LONG).show();
        };
        aksMediaHandler.postDelayed(aksTimeout, 20000);
        database.getReference().updateChildren(aksUpdates).addOnCompleteListener(aksTask -> {
            if (aksRequest != aksMediaGeneration || isDestroyed() || isFinishing()) return;
            aksMediaHandler.removeCallbacks(aksTimeout);
            aksSetMediaBusy(false, R.string.aks_media_send_failed);
            if (!aksTask.isSuccessful()) Toast.makeText(this, R.string.aks_media_send_failed, Toast.LENGTH_LONG).show();
        });
    }

    public void showProfilePictureDialog(String profilePicResId ,String username) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.pop_profile_pic, null);

        ImageView enlargedImageView = dialogView.findViewById(R.id.popUpProfilePic);
        TextView enlargedTextView = dialogView.findViewById(R.id.popUpName);

        enlargedTextView.setText(username);
        Picasso.get().load(profilePicResId).resize(200,250).placeholder(R.drawable.default_profile_pic).into(enlargedImageView);

        builder.setView(dialogView);

        AlertDialog alertDialog = builder.create();
        alertDialog.show();

        // Changing the alert dialog box size according to me
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams();
        layoutParams.copyFrom(alertDialog.getWindow().getAttributes());
        layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT; // Set the width of the dialog
         // Set the height of the dialog
        alertDialog.getWindow().setAttributes(layoutParams);

        enlargedImageView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Remove the dialog from screen when someone tap on image again
                alertDialog.dismiss();
            }
        });
    }

   @Override
    protected void onResume() {
        super.onResume();
        String currentId = FirebaseAuth.getInstance().getUid();
        if (currentId != null && database != null) database.getReference().child("presence").child(currentId).setValue("Online");
    }

    @Override
    protected void onPause() {
        super.onPause();
        aksTypingHandler.removeCallbacksAndMessages(null);
        String currentId = FirebaseAuth.getInstance().getUid();
        if (currentId != null && database != null) database.getReference().child("presence").child(currentId).setValue("Offline");
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        Intent intent = new Intent(ChatScreenActivity.this,MainActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);
    }
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.user_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id==R.id.block){
            Toast.makeText(this, "User is getting blick....", Toast.LENGTH_SHORT).show();
        }
        else {
            showProfilePictureDialog(profilePicResId,username);
        }

        return super.onOptionsItemSelected(item);

    }
    @Override
    public void onDestroy() {
        aksTypingHandler.removeCallbacksAndMessages(null);
        ++aksMediaGeneration;
        aksMediaHandler.removeCallbacksAndMessages(null);
        if (aksPhotoUpload != null) aksPhotoUpload.aksDispose();
        if (aksMediaProgress != null) aksMediaProgress.dismiss();
        aksSubscriptions.aksClear();
        super.onDestroy();
    }
}