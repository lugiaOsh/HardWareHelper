package tw.edu.niu.hardwarehelper;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface FavoriteDao {

    // 新增收藏
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(FavoriteItem item);

    // 取消收藏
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
            "AND itemKey = :itemKey")
    int isFavorite(
            String ownerKey,
            String itemKey
    );

    // 取得使用者所有收藏
    @Query("SELECT itemKey FROM atlas_favorites " +
            "WHERE ownerKey = :ownerKey " +
            "ORDER BY createdAt DESC")
    List<String> getFavoriteKeys(String ownerKey);
}