package com.arunkumarsingh.fusionchat.fragments;


import android.app.AlertDialog;
import android.content.DialogInterface;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arunkumarsingh.fusionchat.Adapters.StatusAdapter;
import com.arunkumarsingh.fusionchat.Models.Status;
import com.arunkumarsingh.fusionchat.Models.UserStatus;
import com.arunkumarsingh.fusionchat.Models.Users;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.FragmentStatusBinding;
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

import java.util.ArrayList;
import java.util.HashMap;


public class StatusFragment extends Fragment {
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();


    private FragmentStatusBinding binding;
    private ActivityResultLauncher<String> mTakePic;
    private FirebaseStorage storage;
    private com.arunkumarsingh.fusionchat.Services.AksDataLoadController aksLoadState;
    private int aksViewGeneration;
    private UploadTask aksStatusUpload;
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksStorySubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();
    private FirebaseDatabase database;
    private ArrayList<UserStatus> userStatuses = new ArrayList<>();
    private Users user;
    private StatusAdapter statusAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        final int aksGeneration = ++aksViewGeneration;
        binding = FragmentStatusBinding.inflate(getLayoutInflater());

        storage = FirebaseStorage.getInstance();
        database = FirebaseDatabase.getInstance();

        statusAdapter = new StatusAdapter(getActivity(), userStatuses);
        LinearLayoutManager layoutManager = new LinearLayoutManager(getActivity());
        layoutManager.setOrientation(RecyclerView.HORIZONTAL);
        binding.statusList.setLayoutManager(layoutManager);
        binding.statusList.setAdapter(statusAdapter);

        aksLoadState = new com.arunkumarsingh.fusionchat.Services.AksDataLoadController(
                binding.getRoot().findViewById(R.id.aks_data_state), () -> { });
        binding.myStatus.setEnabled(false);
        setUserValue();
        setStatuses();

        binding.myStatus.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                Toast.makeText(getContext(), "LOng", Toast.LENGTH_SHORT).show();
                return false;
            }
        });

        binding.myStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mTakePic.launch("image/*");
            }
        });



        mTakePic = registerForActivityResult(new ActivityResultContracts.GetContent(), new ActivityResultCallback<Uri>() {
            @Override
            public void onActivityResult(Uri result) {
                if (result == null || binding == null || aksGeneration != aksViewGeneration || user == null) return;

                if (result!=null){
                    binding.myStatus.setVisibility(View.INVISIBLE);
                    binding.loading.setVisibility(View.VISIBLE);
                }

                final StorageReference reference = storage.getReference()
                        .child("status")
                        .child(System.currentTimeMillis() + "");
                aksStatusUpload = reference.putFile(result);
                aksStatusUpload
                        .addOnProgressListener(new OnProgressListener<UploadTask.TaskSnapshot>() {
                            @Override
                            public void onProgress(@NonNull UploadTask.TaskSnapshot snapshot) {

                            }
                        })
                        .addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
                            @Override
                            public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                                if (binding == null || aksGeneration != aksViewGeneration) return;
                                reference.getDownloadUrl().addOnSuccessListener(new OnSuccessListener<Uri>() {
                                    @Override
                                    public void onSuccess(Uri uri) {
                                        if (binding == null || aksGeneration != aksViewGeneration) return;
                                        UserStatus userStatus = new UserStatus();
                                        userStatus.setName(user.getUsername());
                                        userStatus.setProfileImage(user.getProfilePicResId());
                                        userStatus.setLastUpdated(System.currentTimeMillis());

                                        HashMap<String, Object> obj = new HashMap<>();
                                        obj.put("name", userStatus.getName());
                                        obj.put("profileImage", userStatus.getProfileImage());
                                        obj.put("lastUpdated", userStatus.getLastUpdated());

                                        String imageUrl = uri.toString();
                                        Status status = new Status(imageUrl, userStatus.getLastUpdated());

                                        database.getReference()
                                                .child("stories")
                                                .child(FirebaseAuth.getInstance().getUid())
                                                .updateChildren(obj);

                                        database.getReference().child("stories")
                                                .child(FirebaseAuth.getInstance().getUid())
                                                .child("statuses")
                                                .push()
                                                .setValue(status);

                                        //  setUserValue();
                                        setStatuses();
                                        binding.loading.setVisibility(View.INVISIBLE);
                                        binding.myStatus.setVisibility(View.VISIBLE);
                                    }
                                });
                            }
                        })
                        .addOnFailureListener(exception -> {
                            if (binding == null || aksGeneration != aksViewGeneration) return;
                            binding.myStatus.setVisibility(View.VISIBLE);
                            binding.loading.setVisibility(View.INVISIBLE);

                        });

            }
        });

       /* binding.deleteStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
                builder.setTitle("Delete Status");
                builder.setMessage("Are you sure you want to delete previous status ?");
                builder.setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {

                        aksSubscriptions.aksListen(database.getReference().child("stories")
                                .child(FirebaseAuth.getInstance().getUid())
                                .child("statuses")
                                , new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                                        for (DataSnapshot datasnapshot :
                                                snapshot.getChildren()) {
                                            database.getReference().child("stories")
                                                    .child(FirebaseAuth.getInstance().getUid())
                                                    .setValue(null);
                                            statusAdapter.notifyDataSetChanged();
                                        }

                                    }

                                    @Override
                                    public void onCancelled(@NonNull DatabaseError error) {

                                    }
                                });

                    }
                });
                builder.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // User canceled the deletion
                        dialog.dismiss();
                    }
                });
                builder.show();
            }
        });*/

        return binding.getRoot();

    }

    private void setUserValue() {
        aksSubscriptions.aksClear();
        if (FirebaseAuth.getInstance().getUid() == null) { aksLoadState.aksError(null); return; }
        aksSubscriptions.aksListen(database.getReference().child("Users").child(FirebaseAuth.getInstance().getUid())
                , new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        user = snapshot.getValue(Users.class);
                        binding.myStatus.setEnabled(user != null && user.getUsername() != null && !user.getUsername().trim().isEmpty());
                        if (user == null) return;
                        Picasso.get().load(user.getProfilePicResId()).placeholder(R.drawable.default_profile_pic).into(binding.myStatus);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.myStatus.setEnabled(false);
                        aksLoadState.aksError(error);
                    }
                });
    }

    private void setStatuses() {
        aksStorySubscriptions.aksClear();
        aksLoadState.aksStart(() -> { setUserValue(); setStatuses(); });

        aksStorySubscriptions.aksListen(database.getReference().child("stories"), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userStatuses.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot storySnapshot : snapshot.getChildren()) {
                        UserStatus status = new UserStatus();
                        status.setName(storySnapshot.child("name").getValue(String.class));
                        status.setProfileImage(storySnapshot.child("profileImage").getValue(String.class));
                        Long aksUpdated = storySnapshot.child("lastUpdated").getValue(Long.class);
                        if (aksUpdated == null) continue;
                        status.setLastUpdated(aksUpdated);

                        ArrayList<Status> statuses = new ArrayList<>();

                        for (DataSnapshot statusSnapshot : storySnapshot.child("statuses").getChildren()) {
                            Status sampleStatus = statusSnapshot.getValue(Status.class);
                            if (sampleStatus != null) statuses.add(sampleStatus);
                        }

                        if (statuses.isEmpty()) continue;
                        status.setStatuses(statuses);
                        userStatuses.add(status);
                    }
                }
                statusAdapter.notifyDataSetChanged();
                aksLoadState.aksResult(userStatuses.isEmpty(), R.string.aks_status_empty);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                aksLoadState.aksError(error);
            }
        });

    }


    @Override
    public void onDestroyView() {
        aksLoadState.aksDispose();
        aksStorySubscriptions.aksClear();
        aksSubscriptions.aksClear();
        ++aksViewGeneration;
        if (aksStatusUpload != null) aksStatusUpload.cancel();
        binding.statusList.setAdapter(null);
        binding = null;
        super.onDestroyView();
    }
}