package tw.edu.niu.hardwarehelper;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.room.InvalidationTracker;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** 收藏與圖鑑分開同步，任一方先抵達都能以相同的 key 配對。 */
final class FavoriteSync {
    private static final Executor IO = Executors.newSingleThreadExecutor();
    // 清單與詳情頁每次恢復都會重建監聽器，同一個 App 行程只提醒每個帳號一次。
    private static final Set<String> WARNED_OWNERS = new HashSet<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Context context;
    private final String ownerKey;
    private final FavoriteDao dao;
    private final CollectionReference favorites;
    private final InvalidationTracker tracker;
    private final ListenerRegistration listener;
    private final Map<String, String> sending = new HashMap<>();
    private volatile boolean stopped;
    private boolean ready;

    private final InvalidationTracker.Observer observer =
            new InvalidationTracker.Observer("atlas_favorites") {
                @Override
                public void onInvalidated(@NonNull Set<String> tables) {
                    IO.execute(FavoriteSync.this::upload);
                }
            };

    static FavoriteSync start(Context context, Runnable refresh) {
        String uid = AppDatabase.currentOwnerUid(context);
        return uid == null ? null : new FavoriteSync(context.getApplicationContext(), uid, refresh);
    }

    private FavoriteSync(Context context, String uid, Runnable refresh) {
        this.context = context;
        ownerKey = "uid:" + uid;
        AppDatabase db = AppDatabase.getInstance(context);
        dao = db.favoriteDao();
        tracker = db.getInvalidationTracker();
        tracker.addObserver(observer);
        favorites = FirebaseFirestore.getInstance().collection("atlasUsers").document(uid)
                .collection("favorites");
        listener = favorites.addSnapshotListener(IO, MetadataChanges.INCLUDE, (snapshot, error) -> {
            if (!active()) return;
            if (error != null) {
                warn("listen", error);
                return;
            }
            if (snapshot == null || snapshot.getMetadata().isFromCache()) return;
            boolean changed = false;
            for (DocumentSnapshot doc : snapshot) {
                if (!active()) return;
                if (doc.getMetadata().hasPendingWrites()) continue;
                try {
                    String key = doc.getString("itemKey");
                    String revision = doc.getString("revision");
                    Long createdAt = doc.getLong("createdAt");
                    Boolean deleted = doc.getBoolean("deleted");
                    if (key == null || !FavoriteKeys.canSync(ownerKey, key)
                            || !doc.getId().equals(FavoriteKeys.documentId(key))
                            || revision == null || createdAt == null || deleted == null) continue;
                    changed |= db.runInTransaction(() ->
                            dao.receive(ownerKey, key, createdAt, deleted, revision));
                } catch (RuntimeException e) {
                    warn("apply to Room", e);
                }
            }
            if (!ready && !snapshot.getMetadata().hasPendingWrites()) {
                ready = true;
                upload();
            }
            if (changed) main.post(() -> { if (active()) refresh.run(); });
        });
    }

    void stop() {
        stopped = true;
        tracker.removeObserver(observer);
        listener.remove();
    }

    private boolean active() {
        return !stopped && ownerKey.equals(FavoriteKeys.ownerKey(context));
    }

    private void upload() {
        if (!ready || !active()) return;
        for (FavoriteItem row : dao.pending(ownerKey)) {
            if (!active()) return;
            String key = row.itemKey;
            String revision = row.pendingRevision;
            if (!FavoriteKeys.canSync(ownerKey, key) || revision.equals(sending.get(key))) continue;
            DocumentReference doc = favorites.document(FavoriteKeys.documentId(key));
            Map<String, Object> data = new HashMap<>();
            data.put("itemKey", key);
            data.put("createdAt", row.createdAt);
            data.put("deleted", row.deleted);
            data.put("revision", revision);
            sending.put(key, revision);
            Task<Void> write;
            if (FavoriteItem.LEGACY.equals(revision)) {
                // 另一台裝置可能已取消這筆舊收藏，匯入時不能覆寫雲端紀錄。
                write = doc.getFirestore().runTransaction(tx -> {
                    if (!tx.get(doc).exists()) tx.set(doc, data);
                    return null;
                });
            } else {
                write = doc.set(data);
            }
            write.addOnCompleteListener(IO, task -> {
                sending.remove(key, revision);
                if (task.isSuccessful()) {
                    dao.confirm(ownerKey, key, revision);
                } else {
                    warn("upload", task.getException());
                }
            });
        }
    }

    @MainThread
    static boolean markWarningShown(String ownerKey) {
        return WARNED_OWNERS.add(ownerKey);
    }

    private void warn(String operation, Exception error) {
        FirebaseFirestoreException.Code code = error instanceof FirebaseFirestoreException
                ? ((FirebaseFirestoreException) error).getCode() : null;
        Log.w("FavoriteSync", operation + " failed" + (code == null ? "" : " (" + code + ")"), error);
        main.post(() -> {
            if (active() && markWarningShown(ownerKey)) {
                int message = R.string.favorite_sync_failed;
                if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    message = R.string.favorite_sync_denied;
                } else if (code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                    message = R.string.favorite_sync_sign_in;
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
