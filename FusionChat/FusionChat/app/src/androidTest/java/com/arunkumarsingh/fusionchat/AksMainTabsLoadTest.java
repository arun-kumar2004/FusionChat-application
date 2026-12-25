package com.arunkumarsingh.fusionchat;

import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.arunkumarsingh.fusionchat.Activities.MainActivity;
import com.google.firebase.auth.FirebaseAuth;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Live authenticated read-only tab journeys; never creates messages or communities. */
@RunWith(AndroidJUnit4.class)
public class AksMainTabsLoadTest {
    @Test public void aksAllTabsResolveToContentOrEmptyState() throws Exception {
        assumeTrue("Requires an owner-authorized authenticated test session", FirebaseAuth.getInstance().getCurrentUser() != null);
        try (ActivityScenario<MainActivity> aksScenario = ActivityScenario.launch(MainActivity.class)) {
            for (int aksTab = 0; aksTab < 3; aksTab++) {
                final int aksIndex = aksTab;
                CountDownLatch aksLoaded = new CountDownLatch(1);
                AtomicReference<String> aksError = new AtomicReference<>();
                aksScenario.onActivity(aksActivity -> {
                    ViewPager2 aksPager = aksActivity.findViewById(R.id.viewPager);
                    aksPager.setCurrentItem(aksIndex, false);
                    ViewTreeObserver.OnGlobalLayoutListener aksListener = new ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override public void onGlobalLayout() {
                            RecyclerView aksPages = (RecyclerView) aksPager.getChildAt(0);
                            RecyclerView.ViewHolder aksHolder = aksPages.findViewHolderForAdapterPosition(aksIndex);
                            if (aksHolder == null) return;
                            View aksState = aksHolder.itemView.findViewById(R.id.aks_data_state);
                            if (aksState == null || aksState.findViewById(R.id.aks_data_progress).getVisibility() == View.VISIBLE) return;
                            String aksMessage = ((TextView) aksState.findViewById(R.id.aks_data_message)).getText().toString();
                            if (aksState.getVisibility() == View.VISIBLE &&
                                    (aksMessage.equals(aksActivity.getString(R.string.aks_data_unavailable))
                                    || aksMessage.equals(aksActivity.getString(R.string.aks_data_denied)))) {
                                aksError.set("Tab " + aksIndex + " returned an unavailable/access-denied state");
                            }
                            aksPager.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            aksLoaded.countDown();
                        }
                    };
                    aksPager.getViewTreeObserver().addOnGlobalLayoutListener(aksListener);
                    aksListener.onGlobalLayout();
                });
                assertTrue("Tab " + aksIndex + " did not finish loading", aksLoaded.await(20, TimeUnit.SECONDS));
                assertNull(aksError.get(), aksError.get());
            }
        }
    }
}
