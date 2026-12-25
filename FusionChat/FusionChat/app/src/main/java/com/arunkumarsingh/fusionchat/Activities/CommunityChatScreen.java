package com.arunkumarsingh.fusionchat.Activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.arunkumarsingh.fusionchat.Adapters.CommunityMessageAdapter;
import com.arunkumarsingh.fusionchat.Models.MessageModel;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.ActivityCommunityChatScreenBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;


public class CommunityChatScreen extends AppCompatActivity {
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();

    private ActivityCommunityChatScreenBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCommunityChatScreenBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.backArrow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });


        String communityPicResId = getIntent().getStringExtra("communityPicResId");
        String communityName = getIntent().getStringExtra("communityName");
        String creatorUid = getIntent().getStringExtra("creatorUid");
        String communityId = getIntent().getStringExtra("communityId");



        if (creatorUid == null || communityId == null || FirebaseAuth.getInstance().getUid() == null) {
            finish();
            return;
        }
        binding.communityName.setText(communityName);
        Picasso.get().load(communityPicResId).placeholder(R.drawable.default_profile_pic).into(binding.communityPic);

      FirebaseDatabase database = FirebaseDatabase.getInstance();
      ArrayList<MessageModel> list = new ArrayList<>();
      String  senderUid = FirebaseAuth.getInstance().getUid();
      CommunityMessageAdapter adapter = new CommunityMessageAdapter(list,this,creatorUid,communityId);
     binding.chatRecyclerview.setLayoutManager(new LinearLayoutManager(this));
     binding.chatRecyclerview.setAdapter(adapter);


     binding.communityTop.setOnClickListener(new View.OnClickListener() {
         @Override
         public void onClick(View v) {
             Intent intent = new Intent(CommunityChatScreen.this, CommunityDetailsActivity.class);
             intent.putExtra("creatorUid",creatorUid);
             intent.putExtra("communityId",communityId);
             intent.putExtra("communityName",communityName);
             intent.putExtra("communityPicResId",communityPicResId);
             startActivity(intent);
             overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);
         }
     });

        aksSubscriptions.aksListen(database.getReference()
                .child("Community")
                .child(creatorUid)
                .child(communityId)
                .child("messages")
                , new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        list.clear();
                        for(DataSnapshot dataSnapshot : snapshot.getChildren()){
                            MessageModel messageModel = dataSnapshot.getValue(MessageModel.class);
                            if (messageModel != null && messageModel.getUid() != null && messageModel.getMessage() != null) list.add(messageModel);
                        }
                        adapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(CommunityChatScreen.this, error.getMessage().toString(), Toast.LENGTH_SHORT).show();
                    }
                });

     binding.send.setOnClickListener(new View.OnClickListener() {
         @Override
         public void onClick(View v) {

            String message =  binding.messagebox.getText().toString();

            if (!message.trim().isEmpty() && binding.send.isEnabled()){

            MessageModel model = new MessageModel(senderUid,message,System.currentTimeMillis());
             String randomKey = database.getReference().push().getKey();
             if (randomKey == null) return;
             model.setMessageId(randomKey);
             binding.send.setEnabled(false);
            database.getReference().child("Community")
                    .child(creatorUid)
                    .child(communityId)
                    .child("messages")
                    .child(randomKey)
                    .setValue(model).addOnCompleteListener(aksTask -> {
                        if (isDestroyed() || isFinishing()) return;
                        binding.send.setEnabled(true);
                        if (aksTask.isSuccessful()) {
                            if (message.equals(binding.messagebox.getText().toString())) binding.messagebox.setText("");
                        } else Toast.makeText(CommunityChatScreen.this, R.string.aks_message_send_failed, Toast.LENGTH_LONG).show();
                    });
            }

         }
     });

    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        Intent intent = new Intent(CommunityChatScreen.this, MainActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);
    }
    @Override
    public void onDestroy() {
        aksSubscriptions.aksClear();
        super.onDestroy();
    }
}