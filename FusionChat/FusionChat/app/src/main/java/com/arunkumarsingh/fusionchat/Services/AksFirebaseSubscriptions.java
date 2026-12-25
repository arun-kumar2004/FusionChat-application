package com.arunkumarsingh.fusionchat.Services;

import androidx.annotation.NonNull;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

/** Owns listeners for one screen/view lifetime, including queued callback guards. */
public final class AksFirebaseSubscriptions {
    private final List<AksSubscription> aksSubscriptions = new ArrayList<>();

    public void aksListen(Query aksQuery, ValueEventListener aksListener) {
        AksSubscription aksSubscription = new AksSubscription(aksQuery, aksListener);
        aksSubscriptions.add(aksSubscription);
        aksQuery.addValueEventListener(aksSubscription);
    }

    public void aksListenOnce(Query aksQuery, ValueEventListener aksListener) {
        AksSubscription aksSubscription = new AksSubscription(aksQuery, aksListener);
        aksSubscriptions.add(aksSubscription);
        aksQuery.addListenerForSingleValueEvent(aksSubscription);
    }

    public void aksClear() {
        for (AksSubscription aksSubscription : aksSubscriptions) {
            aksSubscription.aksIsActive = false;
            aksSubscription.aksQuery.removeEventListener(aksSubscription);
        }
        aksSubscriptions.clear();
    }

    private static final class AksSubscription implements ValueEventListener {
        private final Query aksQuery;
        private final ValueEventListener aksListener;
        private boolean aksIsActive = true;

        private AksSubscription(Query aksQuery, ValueEventListener aksListener) {
            this.aksQuery = aksQuery;
            this.aksListener = aksListener;
        }

        @Override public void onDataChange(@NonNull DataSnapshot aksSnapshot) {
            if (aksIsActive) aksListener.onDataChange(aksSnapshot);
        }

        @Override public void onCancelled(@NonNull DatabaseError aksError) {
            if (aksIsActive) aksListener.onCancelled(aksError);
        }
    }
}
