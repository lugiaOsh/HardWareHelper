package tw.edu.niu.hardwarehelper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

// Room owns local IDs. Only cloudId crosses devices.
final class AtlasSync {
    private static final Executor IO = Executors.newSingleThreadExecutor();
    private final Context context;
    private final AppDatabase db;
    private final AtlasDao dao;
    private final String uid;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CollectionReference items;
    private final ListenerRegistration listener;
    private volatile boolean stopped;
    private boolean warned;
    private boolean uploaded;

    static AtlasSync start(Context context, Runnable refresh) {
        String uid = AppDatabase.currentOwnerUid(context);
        return uid == null ? null : new AtlasSync(context.getApplicationContext(), uid, refresh);
    }

    private AtlasSync(Context context, String uid, Runnable refresh) {
        this.context = context;
        this.uid = uid;
        db = AppDatabase.getInstance(context);
        dao = db.atlasDao();
        items = FirebaseFirestore.getInstance().collection("atlasUsers").document(uid).collection("items");

        listener = items.addSnapshotListener(IO, MetadataChanges.INCLUDE, (snapshot, error) -> {
            if (!active()) return;
            if (error != null) {
                warn(error);
                return;
            }
            // Never treat a cached snapshot or a speculative write as server confirmation.
            if (snapshot == null || snapshot.getMetadata().isFromCache()) return;
            boolean changed = false;
            for (DocumentSnapshot doc : snapshot) {
                if (!active()) return;
                if (doc.getMetadata().hasPendingWrites()) continue;
                try {
                    changed |= receive(doc);
                } catch (Exception e) {
                    warn(e);
                }
            }
            // Process server deletions and previously acknowledged revisions before retrying.
            if (!uploaded && !snapshot.getMetadata().hasPendingWrites()) {
                uploaded = true;
                upload();
            }
            if (changed) main.post(() -> { if (active()) refresh.run(); });
        });
    }

    void stop() {
        stopped = true;
        listener.remove();
    }

    private boolean active() {
        return !stopped && uid.equals(AppDatabase.currentOwnerUid(context));
    }

    private void warn(Exception error) {
        android.util.Log.w("AtlasSync", "Sync failed", error);
        main.post(() -> {
            if (active() && !warned) {
                warned = true;
                Toast.makeText(context, "圖鑑同步未完成，請稍後重新開啟圖鑑", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void upload() {
        for (userItem row : dao.pending(uid)) {
            if (!active()) return;
            try {
                Map<String, Object> data = new HashMap<>();
                data.put("revision", row.revision);
                data.put("deleted", row.deleted);
                if (!row.deleted) {
                    data.put("name", row.name);
                    data.put("title", row.title);
                    data.put("description", row.description);
                    data.put("category", row.category);
                    data.put("keyword", row.keyword);
                    data.put("app", row.app);
                    if (row.imagePath != null && !row.imagePath.isEmpty()) {
                        data.put("photo", photo(row.imagePath));
                    }
                }
                if (!active()) return;
                items.document(row.cloudId).set(data)
                        .addOnSuccessListener(IO, ignored -> {
                            if (!row.deleted) dao.confirm(uid, row.cloudId, row.revision);
                        })
                        .addOnFailureListener(this::warn);
            } catch (Exception e) {
                warn(e);
            }
        }
    }

    private boolean receive(DocumentSnapshot doc) throws IOException {
        String key = doc.getId();
        String revision = doc.getString("revision");
        if (revision == null) return false;
        boolean deleted = Boolean.TRUE.equals(doc.getBoolean("deleted"));
        userItem old = dao.byCloudId(uid, key);
        if (old == null && deleted) return false;
        if (old != null && !deleted && (old.pending || revision.equals(old.revision))) {
            if (old.pending && revision.equals(old.revision)) dao.confirm(uid, key, revision);
            return false;
        }
        userItem row = new userItem();
        row.ownerUid = uid;
        row.isUserAdded = true;
        row.cloudId = key;
        row.revision = revision;
        if (!deleted) {
            row.name = doc.getString("name");
            row.title = doc.getString("title");
            row.description = doc.getString("description");
            row.category = doc.getString("category");
            row.keyword = doc.getString("keyword");
            row.app = doc.getString("app");
            Blob image = doc.getBlob("photo");
            if (image != null) {
                File file = File.createTempFile("atlas-", ".jpg", context.getFilesDir());
                try (FileOutputStream out = new FileOutputStream(file)) {
                    out.write(image.toBytes());
                }
                row.imagePath = file.getAbsolutePath();
            }
        }
        return db.runInTransaction(() -> {
            userItem current = dao.byCloudId(uid, key);
            if (deleted) {
                if (current == null) return false;
                dao.deleteOwned(current.id, uid);
                db.favoriteDao().deleteFavorite("uid:" + uid,
                        FavoriteKeys.itemKey(current.id, current.name, key));
            } else if (current == null) {
                dao.insert(row);
            } else {
                if (current.pending) return false;
                row.id = current.id;
                dao.replaceLocal(row);
            }
            return true;
        });
    }

    private static Blob photo(String path) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1280)
            options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap == null) throw new IOException("Unreadable atlas photo");
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (int quality = 85; quality >= 25; quality -= 15) {
                out.reset();
                if (bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out) && out.size() <= 450000)
                    return Blob.fromBytes(out.toByteArray());
            }
            throw new IOException("Photo too large");
        } finally {
            bitmap.recycle();
        }
    }
}
