package com.arunkumarsingh.fusionchat;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.content.ContextWrapper;
import android.database.DatabaseErrorHandler;
import java.io.File;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.arunkumarsingh.fusionchat.Database.MyDatabaseHelper;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AksDatabaseCreationTest {
    @Test public void aksCreatesEmptyDatabaseWithoutRecursiveOpen() {
        Context aksContext = new AksDatabaseTestContext(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), "aks_creation_test_");
        aksContext.deleteDatabase("Users.db");
        try (MyDatabaseHelper aksHelper = new MyDatabaseHelper(aksContext)) {
            try (Cursor aksCursor = aksHelper.getWritableDatabase().rawQuery("SELECT COUNT(*) FROM Users", null)) {
                assertTrue(aksCursor.moveToFirst());
                assertEquals(0, aksCursor.getInt(0));
            }
        } finally {
            aksContext.deleteDatabase("Users.db");
        }
    }

    @Test public void aksUndefinedUpgradeRetainsExistingData() {
        Context aksContext = new AksDatabaseTestContext(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), "aks_upgrade_test_");
        aksContext.deleteDatabase("Users.db");
        try (MyDatabaseHelper aksHelper = new MyDatabaseHelper(aksContext)) {
            SQLiteDatabase aksDatabase = aksHelper.getWritableDatabase();
            aksDatabase.execSQL("INSERT INTO Users(uid, name) VALUES (?, ?)", new Object[]{"test-user", "Test"});
            try {
                aksHelper.onUpgrade(aksDatabase, 1, 2);
                fail("Undefined migration must not silently destroy data");
            } catch (IllegalStateException aksExpected) {
                try (Cursor aksCursor = aksDatabase.rawQuery("SELECT uid FROM Users", null)) {
                    assertTrue(aksCursor.moveToFirst());
                    assertEquals("test-user", aksCursor.getString(0));
                }
            }
        } finally {
            aksContext.deleteDatabase("Users.db");
        }
    }
    private static final class AksDatabaseTestContext extends ContextWrapper {
        private final String aksPrefix;

        AksDatabaseTestContext(Context aksBase, String aksPrefix) {
            super(aksBase);
            this.aksPrefix = aksPrefix;
        }

        @Override public File getDatabasePath(String aksName) {
            return super.getDatabasePath(aksPrefix + aksName);
        }

        @Override public SQLiteDatabase openOrCreateDatabase(String aksName, int aksMode,
                SQLiteDatabase.CursorFactory aksFactory) {
            return super.openOrCreateDatabase(aksPrefix + aksName, aksMode, aksFactory);
        }

        @Override public SQLiteDatabase openOrCreateDatabase(String aksName, int aksMode,
                SQLiteDatabase.CursorFactory aksFactory, DatabaseErrorHandler aksHandler) {
            return super.openOrCreateDatabase(aksPrefix + aksName, aksMode, aksFactory, aksHandler);
        }

        @Override public boolean deleteDatabase(String aksName) {
            return super.deleteDatabase(aksPrefix + aksName);
        }
    }
}
