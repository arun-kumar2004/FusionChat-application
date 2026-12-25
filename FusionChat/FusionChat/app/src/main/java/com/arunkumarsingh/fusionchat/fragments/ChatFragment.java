package com.arunkumarsingh.fusionchat.fragments;


import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.arunkumarsingh.fusionchat.Activities.ChatBotActivity;
import com.arunkumarsingh.fusionchat.Adapters.UsersAdapter;

import com.arunkumarsingh.fusionchat.Database.MyDatabaseHelper;
import com.arunkumarsingh.fusionchat.Models.Users;
import com.arunkumarsingh.fusionchat.databinding.FragmentChatBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.shashank.sony.fancytoastlib.FancyToast;

import java.util.ArrayList;

public class ChatFragment extends Fragment {
    private FragmentChatBinding binding;
    private com.arunkumarsingh.fusionchat.Services.AksDataLoadController aksLoadState;
    private int aksLoadGeneration;
    private FirebaseDatabase database;
    private com.google.firebase.database.DatabaseReference aksUsersReference;
    private ValueEventListener aksUsersListener;
    private  ArrayList<Users> list= new ArrayList<>();
    MyDatabaseHelper myDB;
    private UsersAdapter adapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentChatBinding.inflate(getLayoutInflater());

        database = FirebaseDatabase.getInstance();

        adapter = new UsersAdapter(getActivity(), list);
        binding.chatRecyclerview.setLayoutManager(new LinearLayoutManager(getActivity()));
        binding.chatRecyclerview.setAdapter(adapter);

        aksLoadState = new com.arunkumarsingh.fusionchat.Services.AksDataLoadController(
                binding.getRoot().findViewById(com.arunkumarsingh.fusionchat.R.id.aks_data_state), () -> {
                    binding.shimmer.stopShimmerAnimation();
                    binding.shimmer.setVisibility(View.GONE);
                });
        loadUsersInChats();

        binding.card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getActivity(), ChatBotActivity.class));
            }
        });

        return binding.getRoot();
    }




    private void loadUsersInChats() {
        if (aksUsersReference != null && aksUsersListener != null) aksUsersReference.removeEventListener(aksUsersListener);
        final int aksRequest = ++aksLoadGeneration;
        aksLoadState.aksStart(this::loadUsersInChats);
        aksUsersReference = database.getReference().child("Users");
        aksUsersListener = new ValueEventListener() {
                                           @Override
                                           public void onDataChange(@NonNull DataSnapshot snapshot) {
                                               if (binding == null || aksRequest != aksLoadGeneration) return;
                                               binding.shimmer.stopShimmerAnimation();
                                               binding.shimmer.setVisibility(View.INVISIBLE);
                                               list.clear();
                                               for (DataSnapshot dataSnapshot : snapshot.getChildren()){
                                                   Users users = dataSnapshot.getValue(Users.class);
                                                   if (users == null) continue;
                                                   users.setUsersID(dataSnapshot.getKey());
                                                 // if (!(users.getUsersID().equals(FirebaseAuth.getInstance().getCurrentUser().getUid()))) {
                                                       binding.shimmer.stopShimmerAnimation();
                                                       binding.shimmer.setVisibility(View.INVISIBLE);
                                                       list.add(users);
                                              //     }
                                               }
                                               adapter.notifyDataSetChanged();
                                               aksLoadState.aksResult(list.isEmpty(), com.arunkumarsingh.fusionchat.R.string.aks_chats_empty);
                                           }

                                           @Override
                                           public void onCancelled(@NonNull DatabaseError error) {
                                               if (binding == null || aksRequest != aksLoadGeneration) return;
                                               binding.shimmer.stopShimmerAnimation();
                                               binding.shimmer.setVisibility(View.INVISIBLE);
                                               aksLoadState.aksError(error);
                                           }
                                       };
        aksUsersReference.addValueEventListener(aksUsersListener);
    }

    @Override
    public void onDestroyView() {
        ++aksLoadGeneration;
        aksLoadState.aksDispose();
        if (aksUsersReference != null && aksUsersListener != null) {
            aksUsersReference.removeEventListener(aksUsersListener);
        }
        binding.shimmer.stopShimmerAnimation();
        binding.chatRecyclerview.setAdapter(null);
        binding = null;
        super.onDestroyView();
    }
}