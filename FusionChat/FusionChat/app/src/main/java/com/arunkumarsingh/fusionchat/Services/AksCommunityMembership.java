package com.arunkumarsingh.fusionchat.Services;

import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.GenericTypeIndicator;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import java.util.ArrayList;
import java.util.List;

public final class AksCommunityMembership {
    private AksCommunityMembership() { }

    public static ArrayList<String> aksChangedMembers(List<String> aksExisting, String aksCreatorUid,
            String aksMemberUid, boolean aksJoin) {
        ArrayList<String> aksResult = new ArrayList<>();
        aksResult.add(aksCreatorUid);
        if (aksExisting != null) for (String aksUid : aksExisting) {
            if (aksUid != null && !aksUid.equals(aksCreatorUid) && !aksUid.equals(aksMemberUid)
                    && !aksResult.contains(aksUid)) aksResult.add(aksUid);
        }
        if (aksJoin && !aksResult.contains(aksMemberUid)) aksResult.add(aksMemberUid);
        return aksResult;
    }

    public static void aksChange(DatabaseReference aksMembersReference, String aksCreatorUid,
            String aksMemberUid, boolean aksJoin, DatabaseReference.CompletionListener aksCompletion) {
        aksMembersReference.runTransaction(new Transaction.Handler() {
            @Override public Transaction.Result doTransaction(MutableData aksData) {
                ArrayList<String> aksExisting = aksData.getValue(new GenericTypeIndicator<ArrayList<String>>() { });
                aksData.setValue(aksChangedMembers(aksExisting, aksCreatorUid, aksMemberUid, aksJoin));
                return Transaction.success(aksData);
            }
            @Override public void onComplete(DatabaseError aksError, boolean aksCommitted, DataSnapshot aksData) {
                aksCompletion.onComplete(aksError != null ? aksError : aksCommitted ? null
                        : DatabaseError.fromException(new IllegalStateException("Membership update cancelled")), aksMembersReference);
            }
        }, false);
    }
}
