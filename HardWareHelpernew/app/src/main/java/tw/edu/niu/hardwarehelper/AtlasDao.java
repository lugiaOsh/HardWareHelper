package tw.edu.niu.hardwarehelper;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface AtlasDao {
    @Query("DELETE FROM user_atlas WHERE id=:id AND ownerUid IS :owner AND isUserAdded=1")
    int deleteOwned(int id, String owner);

    @Insert
    void insert(userItem item);

    @Query("UPDATE user_atlas SET name=:name, title=:title, description=:description, "
            + "category=:category, imagePath=:imagePath, keyword=:keyword, app=:app "
            + "WHERE id=:id AND ownerUid IS :owner AND isUserAdded=1")
    int updateOwned(int id, String owner, String name, String title, String description,
                    String category, String imagePath, String keyword, String app);

    // SQLite 的 IS 也能比對訪客的 NULL。
    @Query("SELECT * FROM user_atlas WHERE ownerUid IS :ownerUid ORDER BY id DESC")
    List<userItem> getForOwner(String ownerUid);
}
