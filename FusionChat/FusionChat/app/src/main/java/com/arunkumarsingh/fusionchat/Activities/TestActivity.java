package com.arunkumarsingh.fusionchat.Activities;



import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.arunkumarsingh.fusionchat.Adapters.ChatBotAdapter;
import com.arunkumarsingh.fusionchat.databinding.ActivityTestBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class TestActivity extends AppCompatActivity {
    ActivityTestBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTestBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
    }

}
