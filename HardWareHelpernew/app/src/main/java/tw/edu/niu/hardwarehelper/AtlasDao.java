package tw.edu.niu.hardwarehelper;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface AtlasDao {
    @Insert
    void insert(userItem item);

    // SQLite 的 IS 也能比對訪客的 NULL。
    @Query("SELECT * FROM user_atlas WHERE ownerUid IS :ownerUid ORDER BY id DESC")
    List<userItem> getForOwner(String ownerUid);
}
