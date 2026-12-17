package tw.edu.niu.hardwarehelper;

import androidx.annotation.NonNull;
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

    public FavoriteItem(
            @NonNull String ownerKey,
            @NonNull String itemKey,
            long createdAt) {

        this.ownerKey = ownerKey;
        this.itemKey = itemKey;
        this.createdAt = createdAt;
    }
}