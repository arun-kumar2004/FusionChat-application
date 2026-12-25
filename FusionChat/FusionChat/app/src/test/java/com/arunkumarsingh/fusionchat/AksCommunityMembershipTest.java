package com.arunkumarsingh.fusionchat;

import com.arunkumarsingh.fusionchat.Services.AksCommunityMembership;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class AksCommunityMembershipTest {
    @Test public void aksJoinDeduplicatesWithoutMutatingOriginal() {
        List<String> aksOriginal = Arrays.asList("owner", "member", "member");
        assertEquals(Arrays.asList("owner", "member"),
                AksCommunityMembership.aksChangedMembers(aksOriginal, "owner", "member", true));
        assertEquals(3, aksOriginal.size());
    }
    @Test public void aksRemoveRetainsOtherMembers() {
        assertEquals(Arrays.asList("owner", "other"), AksCommunityMembership.aksChangedMembers(
                Arrays.asList("owner", "remove", "other"), "owner", "remove", false));
    }
    @Test public void aksCannotRemoveCreator() {
        assertEquals(Arrays.asList("owner", "member"), AksCommunityMembership.aksChangedMembers(
                Arrays.asList("owner", "member"), "owner", "owner", false));
    }
    @Test public void aksEmptyMembershipIncludesCreatorAndJoiner() {
        assertEquals(Arrays.asList("owner", "joiner"),
                AksCommunityMembership.aksChangedMembers(null, "owner", "joiner", true));
    }
}
