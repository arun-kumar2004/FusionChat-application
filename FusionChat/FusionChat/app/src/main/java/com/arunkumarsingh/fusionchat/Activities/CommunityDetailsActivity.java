package com.arunkumarsingh.fusionchat.Activities;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.os.Bundle;

import com.arunkumarsingh.fusionchat.Adapters.UsersAdapter;
import com.arunkumarsingh.fusionchat.Models.Users;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.ActivityCommunityDetailsBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;

public class CommunityDetailsActivity extends AppCompatActivity {
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();


    ActivityCommunityDetailsBinding binding;
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksMemberSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();
    private final java.util.Map<String, Users> aksMemberProfiles = new java.util.LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCommunityDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        String creatorUid = getIntent().getStringExtra("creatorUid");
        String communityId = getIntent().getStringExtra("communityId");
        String communityName = getIntent().getStringExtra("communityName");
        String communityPic = getIntent().getStringExtra("communityPicResId");

        if (creatorUid == null || communityId == null || com.google.firebase.auth.FirebaseAuth.getInstance().getUid() == null) {
            finish();
            return;
        }
        aksSubscriptions.aksListen(FirebaseDatabase.getInstance().getReference()
                .child("Users")
                .child(creatorUid)
                , new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Users users = snapshot.getValue(Users.class);
                        if (users == null) return;
                        binding.creatorName.setText(users.getUsername());
                        Picasso.get().load(users.getProfilePicResId()).placeholder(R.drawable.default_profile_pic).into(binding.creatorPic);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {

                    }
                });

        ArrayList<Users> list = new ArrayList<>();
        UsersAdapter adapter = new UsersAdapter(this, list, creatorUid, communityId);
        binding.membersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.membersRecyclerView.setAdapter(adapter);

        binding.cmntyName.setText(communityName);
        Picasso.get().load(communityPic).placeholder(R.drawable.default_profile_pic).into(binding.cmntyPic);

        binding.backArrow.setOnClickListener(click -> {
            onBackPressed();
        });

        aksSubscriptions.aksListen(FirebaseDatabase.getInstance().getReference()
                .child("Community")
                .child(creatorUid)
                .child(communityId)
                .child("members")
                , new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        aksMemberSubscriptions.aksClear();
                        aksMemberProfiles.clear();
                        list.clear();
                        adapter.notifyDataSetChanged();
                        for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                            String uid = dataSnapshot.getValue(String.class);
                            if (uid == null) continue;

                            aksMemberSubscriptions.aksListen(FirebaseDatabase.getInstance().getReference()
                                    .child("Users")
                                    .child(uid)
                                    , new ValueEventListener() {
                                        @Override
                                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                                            Users users = snapshot.getValue(Users.class);
                                            if (users != null && !uid.equals(creatorUid)) {
                                                users.setUsersID(uid);
                                                aksMemberProfiles.put(uid, users);
                                            } else aksMemberProfiles.remove(uid);
                                            list.clear();
                                            list.addAll(aksMemberProfiles.values());
                                            adapter.notifyDataSetChanged();

                                        }

                                        @Override
                                        public void onCancelled(@NonNull DatabaseError error) {

                                        }
                                    });

                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {

                    }
                });
    }
    @Override
    public void onDestroy() {
        aksMemberSubscriptions.aksClear();
        aksSubscriptions.aksClear();
        super.onDestroy();
    }
}