package tw.edu.niu.hardwarehelper;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class FavoriteSyncTest {
    private static final String USER = "uid:alice";
    private static final String KEY = "builtin:74ls00";

    @Test public void syncWarningAppearsOnlyOncePerAccountAcrossScreens() {
        assertTrue(FavoriteSync.markWarningShown(USER));
        assertFalse(FavoriteSync.markWarningShown(USER));
        assertTrue(FavoriteSync.markWarningShown("uid:bob"));
        assertFalse(FavoriteSync.markWarningShown(USER));
    }

    @Test public void customAtlasKeysAreIndependentOfDeviceAndRename() {
        String phone = FavoriteKeys.itemKey(7, "A", "same-id");
        String emulator = FavoriteKeys.itemKey(25, "B", "same-id");
        assertEquals(phone, emulator);
        assertNotEquals(phone, FavoriteKeys.itemKey(7, "A", "other-id"));
        assertFalse(FavoriteKeys.canSync(USER, FavoriteKeys.itemKey(7, "A")));
    }

    @Test public void builtinsKeepOriginalKeyAndSafeDocumentId() {
        assertEquals(KEY, FavoriteKeys.itemKey(0, " 74LS00 "));
        assertFalse(FavoriteKeys.documentId("builtin:a/b").contains("/"));
        assertNotEquals(FavoriteKeys.documentId("builtin:a/b"),
                FavoriteKeys.documentId("builtin:a%2Fb"));
    }

    @Test public void addOnPhoneAndRemoveOnEmulator() {
        MemoryDao phone = new MemoryDao();
        MemoryDao emulator = new MemoryDao();
        assertTrue(phone.toggle(USER, KEY));
        FavoriteItem add = phone.pending(USER).get(0);
        assertTrue(emulator.apply(add));
        assertFalse(emulator.apply(add));
        assertFalse(phone.apply(add));
        assertTrue(phone.pending(USER).isEmpty());
        assertEquals(1, emulator.isFavorite(USER, KEY));
        assertFalse(emulator.toggle(USER, KEY));
        FavoriteItem remove = emulator.pending(USER).get(0);
        assertTrue(remove.deleted);
        assertTrue(phone.apply(remove));
        assertEquals(0, phone.isFavorite(USER, KEY));
        assertTrue(phone.pending(USER).isEmpty());
    }

    @Test public void offlineRemovalSurvivesOldSnapshotAndDelayedAcknowledgement() {
        MemoryDao dao = new MemoryDao();
        dao.toggle(USER, KEY);
        FavoriteItem add = dao.find(USER, KEY);
        dao.toggle(USER, KEY);
        FavoriteItem remove = dao.find(USER, KEY);
        assertFalse(dao.apply(add));
        assertSame(remove, dao.find(USER, KEY));
        assertTrue(dao.getFavoriteKeys(USER).isEmpty());
        assertFalse(dao.apply(remove));
        assertTrue(dao.pending(USER).isEmpty());
        assertNull(dao.find(USER, KEY));
    }

    @Test public void existingServerRemovalWinsOverLegacyImport() {
        MemoryDao dao = new MemoryDao();
        FavoriteItem legacy = new FavoriteItem(USER, KEY, 1);
        legacy.pendingRevision = FavoriteItem.LEGACY;
        dao.save(legacy);
        assertTrue(dao.receive(USER, KEY, 2, true, "other-device"));
        assertNull(dao.find(USER, KEY));
        assertTrue(dao.pending(USER).isEmpty());
    }

    @Test public void guestAndOtherAccountsStaySeparate() {
        MemoryDao dao = new MemoryDao();
        dao.toggle("guest", KEY);
        dao.toggle(USER, KEY);
        assertTrue(dao.pending("guest").isEmpty());
        assertFalse(dao.toggle("guest", KEY));
        assertNull(dao.find("guest", KEY));
        assertEquals(0, dao.isFavorite("uid:bob", KEY));
        assertEquals(1, dao.isFavorite(USER, KEY));
    }

    // 以記憶體代替 Room 的 SQL，兩台裝置各自執行正式的 toggle 和 receive。
    private static class MemoryDao implements FavoriteDao {
        private final Map<String, FavoriteItem> rows = new HashMap<>();

        boolean apply(FavoriteItem change) {
            return receive(change.ownerKey, change.itemKey, change.createdAt,
                    change.deleted, change.pendingRevision);
        }
        @Override public void save(FavoriteItem row) {
            rows.put(row.ownerKey + "/" + row.itemKey, row);
        }
        @Override public FavoriteItem find(String owner, String key) {
            return rows.get(owner + "/" + key);
        }
        @Override public int deleteFavorite(String owner, String key) {
            return rows.remove(owner + "/" + key) == null ? 0 : 1;
        }
        @Override public int isFavorite(String owner, String key) {
            FavoriteItem row = find(owner, key);
            return row != null && !row.deleted ? 1 : 0;
        }
        @Override public List<FavoriteItem> pending(String owner) {
            List<FavoriteItem> result = new ArrayList<>();
            for (FavoriteItem row : rows.values())
                if (row.ownerKey.equals(owner) && row.pendingRevision != null) result.add(row);
            return result;
        }
        @Override public List<String> getFavoriteKeys(String owner) {
            List<String> result = new ArrayList<>();
            for (FavoriteItem row : rows.values())
                if (row.ownerKey.equals(owner) && !row.deleted) result.add(row.itemKey);
            return result;
        }
        @Override public void confirm(String owner, String key, String revision) {
            FavoriteItem row = find(owner, key);
            if (row != null && revision.equals(row.pendingRevision)) row.pendingRevision = null;
        }
    }
}
