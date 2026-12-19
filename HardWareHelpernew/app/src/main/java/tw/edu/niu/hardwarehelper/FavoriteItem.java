package tw.edu.niu.hardwarehelper;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;

@Entity(
        tableName = "atlas_favorites",
        primaryKeys = {"ownerKey", "itemKey"}
)
public class FavoriteItem {

    // 收藏者的帳號識別
    @NonNull
    public String ownerKey;

    // 被收藏的圖鑑識別
    @NonNull
    public String itemKey;

    // 收藏時間
    public long createdAt;

    // null 表示無待上傳變更。舊版收藏只有在雲端尚無此筆紀錄時才匯入。
    static final String LEGACY = "legacy";
    public String pendingRevision;

    @ColumnInfo(defaultValue = "0")
    public boolean deleted;

    public FavoriteItem(
            @NonNull String ownerKey,
            @NonNull String itemKey,
            long createdAt) {

        this.ownerKey = ownerKey;
        this.itemKey = itemKey;
        this.createdAt = createdAt;
    }

    boolean accepts(String revision) {
        return pendingRevision == null || LEGACY.equals(pendingRevision)
                || pendingRevision.equals(revision);
    }
}
