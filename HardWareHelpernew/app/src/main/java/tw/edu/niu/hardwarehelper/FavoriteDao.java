package tw.edu.niu.hardwarehelper;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;
import java.util.UUID;

@Dao
public interface FavoriteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(FavoriteItem item);

    @Query("SELECT * FROM atlas_favorites WHERE ownerKey=:ownerKey AND itemKey=:itemKey")
    FavoriteItem find(String ownerKey, String itemKey);

    @Query("SELECT * FROM atlas_favorites WHERE ownerKey=:ownerKey AND pendingRevision IS NOT NULL")
    List<FavoriteItem> pending(String ownerKey);

    @Query("UPDATE atlas_favorites SET pendingRevision=NULL WHERE ownerKey=:ownerKey "
            + "AND itemKey=:itemKey AND pendingRevision=:revision")
    void confirm(String ownerKey, String itemKey, String revision);

    // 僅清除本機紀錄，不會產生雲端操作。
    @Query("DELETE FROM atlas_favorites " +
            "WHERE ownerKey = :ownerKey " +
            "AND itemKey = :itemKey")
    int deleteFavorite(
            String ownerKey,
            String itemKey
    );

    // 確認是否已經收藏
    @Query("SELECT COUNT(*) FROM atlas_favorites " +
            "WHERE ownerKey = :ownerKey " +
            "AND itemKey = :itemKey AND deleted=0")
    int isFavorite(
            String ownerKey,
            String itemKey
    );

    // 取得使用者所有收藏
    @Query("SELECT itemKey FROM atlas_favorites " +
            "WHERE ownerKey = :ownerKey AND deleted=0 " +
            "ORDER BY createdAt DESC")
    List<String> getFavoriteKeys(String ownerKey);

    // 由 AppDatabase 在同一筆交易內讀取與寫入。
    default boolean toggle(String ownerKey, String itemKey) {
        boolean favorite = isFavorite(ownerKey, itemKey) == 0;
        setFavorite(ownerKey, itemKey, favorite);
        return favorite;
    }

    default void setFavorite(String ownerKey, String itemKey, boolean favorite) {
        FavoriteItem row = new FavoriteItem(ownerKey, itemKey, System.currentTimeMillis());
        if (FavoriteKeys.canSync(ownerKey, itemKey)) {
            // 離線取消也必須留到同步完成，避免下次下載把它加回來。
            row.pendingRevision = UUID.randomUUID().toString();
            row.deleted = !favorite;
        } else if (!favorite) {
            deleteFavorite(ownerKey, itemKey);
            return;
        }
        save(row);
    }

    default boolean receive(String ownerKey, String itemKey, long createdAt,
                            boolean deleted, String revision) {
        FavoriteItem old = find(ownerKey, itemKey);
        if (old != null && !old.accepts(revision)) return false;
        if (deleted) {
            if (old != null) deleteFavorite(ownerKey, itemKey);
        } else if (old == null || old.deleted || old.pendingRevision != null
                || old.createdAt != createdAt) {
            save(new FavoriteItem(ownerKey, itemKey, createdAt));
        }
        boolean wasFavorite = old != null && !old.deleted;
        boolean isFavorite = !deleted;
        return wasFavorite != isFavorite;
    }
}
