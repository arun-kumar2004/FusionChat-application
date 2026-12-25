package com.arunkumarsingh.fusionchat.Activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.arunkumarsingh.fusionchat.Adapters.ChatBotAdapter;
import com.arunkumarsingh.fusionchat.Models.MsgModel;
import com.arunkumarsingh.fusionchat.Services.RetrofitAPI;
import com.arunkumarsingh.fusionchat.R;
import com.arunkumarsingh.fusionchat.databinding.ActivityChatBotBinding;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ChatBotActivity extends AppCompatActivity {
    private ActivityChatBotBinding aksBinding;
    private final ArrayList<String> aksMessages = new ArrayList<>();
    private ChatBotAdapter aksAdapter;
    private Call<MsgModel> aksActiveCall;
    private RetrofitAPI aksApi;
    private final String aksSessionId = java.util.UUID.randomUUID().toString();
    private static final String AKS_BRAIN_ID = "173152";
    private static final String AKS_EXISTING_API_KEY = "kqt9LPzuyF0Su40q";

    @Override protected void onCreate(Bundle aksState) {
        super.onCreate(aksState);
        aksBinding = ActivityChatBotBinding.inflate(getLayoutInflater());
        setContentView(aksBinding.getRoot());
        aksAdapter = new ChatBotAdapter(this, aksMessages);
        aksBinding.chatbot.setLayoutManager(new LinearLayoutManager(this));
        aksBinding.chatbot.setAdapter(aksAdapter);
        aksBinding.presence.setText(R.string.aks_ai_ready);
        okhttp3.OkHttpClient aksClient = new okhttp3.OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS).build();
        aksApi = new Retrofit.Builder().baseUrl("https://api.brainshop.ai/")
                .client(aksClient).addConverterFactory(GsonConverterFactory.create()).build().create(RetrofitAPI.class);
        aksBinding.backarrow.setOnClickListener(aksView -> finish());
        aksBinding.button.setOnClickListener(aksView -> aksSend());
    }
    private void aksSend() {
        String aksQuestion = aksBinding.editTextText.getText().toString();
        if (aksQuestion.trim().isEmpty() || aksActiveCall != null) return;
        aksMessages.add(aksQuestion);
        aksMessages.add(getString(R.string.aks_ai_typing));
        int aksReply = aksMessages.size() - 1;
        aksAdapter.notifyDataSetChanged();
        aksBinding.editTextText.setText("");
        aksBinding.button.setEnabled(false);
        aksBinding.presence.setText(R.string.aks_ai_connecting);
        aksActiveCall = aksApi.aksGetMessage(AKS_BRAIN_ID, AKS_EXISTING_API_KEY, aksSessionId, aksQuestion);
        aksActiveCall.enqueue(new Callback<MsgModel>() {
            @Override public void onResponse(Call<MsgModel> aksCall, Response<MsgModel> aksResponse) {
                if (isFinishing() || isDestroyed()) return;
                MsgModel aksBody = aksResponse.body();
                boolean aksValid = aksResponse.isSuccessful() && aksBody != null
                        && aksBody.getCnt() != null && !aksBody.getCnt().trim().isEmpty();
                if (!aksValid) android.util.Log.w("AksChatbot", "HTTP_" + aksResponse.code() + "_INVALID_REPLY");
                aksFinish(aksReply, aksValid ? aksBody.getCnt() : getString(R.string.aks_ai_unavailable), aksValid, aksQuestion);
            }
            @Override public void onFailure(Call<MsgModel> aksCall, Throwable aksError) {
                if (isFinishing() || isDestroyed()) return;
                String aksCategory = aksError instanceof java.net.UnknownHostException ? "DNS_UNAVAILABLE"
                        : aksError instanceof java.io.InterruptedIOException ? "TIMEOUT" : "REQUEST_FAILED";
                android.util.Log.w("AksChatbot", aksCategory);
                aksFinish(aksReply, getString(R.string.aks_ai_unavailable), false, aksQuestion);
            }
        });
    }
    private void aksFinish(int aksReply, String aksText, boolean aksSuccess, String aksQuestion) {
        aksActiveCall = null;
        aksBinding.button.setEnabled(true);
        aksBinding.presence.setText(aksSuccess ? R.string.aks_ai_online : R.string.aks_ai_offline);
        aksMessages.set(aksReply, aksText);
        if (!aksSuccess && aksBinding.editTextText.length() == 0) aksBinding.editTextText.setText(aksQuestion);
        aksAdapter.notifyDataSetChanged();
        aksBinding.chatbot.smoothScrollToPosition(aksMessages.size() - 1);
    }
    @Override protected void onDestroy() {
        if (aksActiveCall != null) aksActiveCall.cancel();
        super.onDestroy();
    }
}
