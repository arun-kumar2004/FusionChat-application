package com.arunkumarsingh.fusionchat;

import android.content.Intent;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.arunkumarsingh.fusionchat.Activities.SignInActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;

@RunWith(AndroidJUnit4.class)
public class AksOtpScreenTest {
    private Intent aksIntent() {
        Intent aksIntent = new Intent(InstrumentationRegistry.getInstrumentation().getTargetContext(), SignInActivity.class);
        aksIntent.putExtra("formattedNumber", "+16505550123");
        aksIntent.putExtra("verificationId", "aks-local-ui-test");
        return aksIntent;
    }
    @Test public void aksIncompleteCodeShowsPersistentErrorAndRetry() {
        try (ActivityScenario<SignInActivity> aksScenario = ActivityScenario.launch(aksIntent())) {
            onView(withId(R.id.verify_btn)).perform(scrollTo(), click());
            onView(withId(R.id.aks_auth_status)).check(matches(withText(R.string.aks_auth_code_incomplete)));
            onView(withId(R.id.verify_btn)).check(matches(isEnabled()));
            onView(withId(R.id.aks_change_number)).perform(scrollTo()).check(matches(isDisplayed()));
        }
    }
    @Test public void aksPastedCodeDistributesAndRemainsEditable() {
        try (ActivityScenario<SignInActivity> aksScenario = ActivityScenario.launch(aksIntent())) {
            onView(withId(R.id.box1)).perform(scrollTo(), replaceText("012345"));
            onView(withId(R.id.box1)).check(matches(withText("0")));
            onView(withId(R.id.box6)).check(matches(withText("5")));
            onView(withId(R.id.box6)).perform(replaceText("9"));
            onView(withId(R.id.box6)).check(matches(withText("9")));
        }
    }
}
