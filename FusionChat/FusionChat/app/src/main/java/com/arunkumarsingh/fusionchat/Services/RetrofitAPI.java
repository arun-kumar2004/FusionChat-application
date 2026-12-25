package com.arunkumarsingh.fusionchat.Services;

import com.arunkumarsingh.fusionchat.Models.MsgModel;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface RetrofitAPI {
    @GET("get")
    Call<MsgModel> aksGetMessage(@Query("bid") String aksBrainId, @Query("key") String aksApiKey,
            @Query("uid") String aksSessionId, @Query("msg") String aksQuestion);
}
