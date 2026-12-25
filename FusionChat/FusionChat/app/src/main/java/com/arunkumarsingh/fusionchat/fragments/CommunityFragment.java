package com.arunkumarsingh.fusionchat.fragments;

import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.airbnb.lottie.LottieAnimationView;
import com.arunkumarsingh.fusionchat.Adapters.CommunityAdapter;
import com.arunkumarsingh.fusionchat.Models.Community;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.FragmentCommunityBinding;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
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

import java.util.ArrayList;


public class CommunityFragment extends Fragment {
    private final com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions aksSubscriptions =
            new com.arunkumarsingh.fusionchat.Services.AksFirebaseSubscriptions();


    private FirebaseDatabase database;
    private com.arunkumarsingh.fusionchat.Services.AksDataLoadController aksLoadState;
    private int aksViewGeneration;
    private AlertDialog aksCommunityDialog;
    private UploadTask aksCommunityUpload;
    private FragmentCommunityBinding binding;
    private CommunityAdapter adapter;
    private ActivityResultLauncher<String> mTakePic;
    private FirebaseStorage storage;
    private ArrayList<Community> list = new ArrayList<>();
    private String communityPicRedId="https://firebasestorage.googleapis.com/v0/b/fusion-chat-official.appspot.com/o/profile_pictures%2Fdefault_profile_pic.png?alt=media&token=9a165c85-4792-48ad-8752-2d8f750d10d7&_gl=1*rkcn4s*_ga*MTEwMzY4MDE3MC4xNjc5OTE1MTc5*_ga_CW55HF8NVT*MTY5NjUxODIyNS43MC4xLjE2OTY1MjI2OTQuNjAuMC4w";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        final int aksGeneration = ++aksViewGeneration;
        binding = FragmentCommunityBinding.inflate(getLayoutInflater());
        database = FirebaseDatabase.getInstance();
        storage = FirebaseStorage.getInstance();
        adapter = new CommunityAdapter(getActivity(),list);
        binding.communityRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        LinearLayoutManager layoutManager = new LinearLayoutManager(getActivity());
        layoutManager.setOrientation(RecyclerView.VERTICAL);
        binding.communityRecyclerView.setLayoutManager(layoutManager);
        binding.communityRecyclerView.setAdapter(adapter);

        aksLoadState = new com.arunkumarsingh.fusionchat.Services.AksDataLoadController(
                binding.getRoot().findViewById(R.id.aks_data_state), () -> {
                    binding.shimmerCommunity.stopShimmerAnimation();
                    binding.shimmerCommunity.setVisibility(View.GONE);
                });
        loadCommunities();

        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity(),R.style.CustomAlertDialogTheme);
        View dialogView = LayoutInflater.from(getActivity()).inflate(R.layout.create_community_dialog, null);

        ImageView communityPic = dialogView.findViewById(R.id.community_pic);
        ImageView backBtn = dialogView.findViewById(R.id.back_arrow);
        LottieAnimationView loading = dialogView.findViewById(R.id.loading);
        TextView communityName = dialogView.findViewById(R.id.community_name);
        Button createBtn = dialogView.findViewById(R.id.create_btn);
        builder.setView(dialogView);

        AlertDialog alertDialog = builder.create();
        aksCommunityDialog = alertDialog;
        alertDialog.setCancelable(false);

        mTakePic = registerForActivityResult(new ActivityResultContracts.GetContent(), aksUri -> {
            if (aksUri == null || binding == null || aksGeneration != aksViewGeneration) return;
            communityPic.setImageURI(aksUri);
            loading.setVisibility(View.VISIBLE);
            createBtn.setEnabled(false);
            StorageReference aksReference = storage.getReference().child("community_pics")
                    .child(java.util.UUID.randomUUID().toString());
            aksCommunityUpload = aksReference.putFile(aksUri);
            aksCommunityUpload.continueWithTask(aksTask -> {
                if (!aksTask.isSuccessful()) throw aksTask.getException() != null ? aksTask.getException()
                        : new IllegalStateException("Community photo upload failed");
                return aksReference.getDownloadUrl();
            }).addOnCompleteListener(aksTask -> {
                if (binding == null || aksGeneration != aksViewGeneration || !alertDialog.isShowing()) return;
                createBtn.setEnabled(true);
                loading.setVisibility(View.INVISIBLE);
                if (aksTask.isSuccessful()) communityPicRedId = aksTask.getResult().toString();
                else android.widget.Toast.makeText(requireContext(), R.string.aks_media_send_failed,
                        android.widget.Toast.LENGTH_LONG).show();
            });
        });

        binding.communityFlaotingBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                alertDialog.show();

                backBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (aksCommunityUpload != null) aksCommunityUpload.cancel();
                        communityPicRedId = null;
                        communityName.setText("");
                        communityPic.setImageResource(R.drawable.default_profile_pic);
                        alertDialog.dismiss();
                    }
                });

                    communityPic.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        mTakePic.launch("image/*");

                    }
                });

                createBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (communityName.getText().toString().trim().isEmpty())
                            communityName.setError("Enter the Community Name");
                        else {
                          createBtn.setEnabled(false);
                          createCommunity(communityName.getText().toString().trim()).addOnCompleteListener(aksTask -> {
                              if (binding == null || aksGeneration != aksViewGeneration) return;
                              createBtn.setEnabled(true);
                              if (aksTask.isSuccessful()) {
                                  communityName.setText("");
                                  communityPic.setImageResource(R.drawable.default_profile_pic);
                                  alertDialog.dismiss();
                              } else android.widget.Toast.makeText(requireContext(), R.string.aks_community_update_failed,
                                      android.widget.Toast.LENGTH_LONG).show();
                          });
                        }
                    }
                });

            }
        });


        return binding.getRoot();
    }
    private void loadCommunities() {
        aksSubscriptions.aksClear();
        aksLoadState.aksStart(this::loadCommunities);
        aksSubscriptions.aksListen(FirebaseDatabase.getInstance().getReference()
                .child("Community")
                , new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.shimmerCommunity.stopShimmerAnimation();
                        binding.shimmerCommunity.setVisibility(View.INVISIBLE);
                        list.clear();
                        if (snapshot.exists()) {
                            for (DataSnapshot datasnapshot :
                                    snapshot.getChildren()) {
                                for (DataSnapshot snap: datasnapshot.getChildren()) {
                                    Community community = snap.getValue(Community.class);
                                    binding.shimmerCommunity.stopShimmerAnimation();
                                    binding.shimmerCommunity.setVisibility(View.INVISIBLE);
                                    if (community != null && community.getCreatorUid() != null && community.getCommunityId() != null
                                            && community.getCommunityName() != null) list.add(community);
                                }
                            }
                        }
                        adapter.notifyDataSetChanged();
                        aksLoadState.aksResult(list.isEmpty(), R.string.aks_communities_empty);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        aksLoadState.aksError(error);
                    }
                });
    }

    private com.google.android.gms.tasks.Task<Void> createCommunity(String communityName) {

        String randomKey = database.getReference().push().getKey();
        if (randomKey == null || FirebaseAuth.getInstance().getUid() == null) {
            return com.google.android.gms.tasks.Tasks.forException(new IllegalStateException("No authenticated community creator"));
        }
        Community community = new Community(communityName, communityPicRedId);
        community.setCommunityId(randomKey);
        community.setCreatorUid(FirebaseAuth.getInstance().getUid());
        ArrayList<String> list1 = new ArrayList<>();
        list1.add(FirebaseAuth.getInstance().getUid());
        community.setMembers(list1);
        return database.getReference().child("Community")
                .child(FirebaseAuth.getInstance().getUid())
                .child(randomKey)
                .setValue(community);

    }


    @Override
    public void onDestroyView() {
        aksLoadState.aksDispose();
        aksSubscriptions.aksClear();
        ++aksViewGeneration;
        if (aksCommunityUpload != null) aksCommunityUpload.cancel();
        if (aksCommunityDialog != null) aksCommunityDialog.dismiss();
        binding.shimmerCommunity.stopShimmerAnimation();
        binding.communityRecyclerView.setAdapter(null);
        binding = null;
        super.onDestroyView();
    }
}
