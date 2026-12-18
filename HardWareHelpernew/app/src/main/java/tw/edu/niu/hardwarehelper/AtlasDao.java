package tw.edu.niu.hardwarehelper;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface AtlasDao {
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    void saveBuiltin(BuiltinChange change);

    @Query("SELECT * FROM builtin_changes WHERE ownerKey=:ownerKey")
    List<BuiltinChange> builtinChanges(String ownerKey);

    @Query("DELETE FROM user_atlas WHERE id=:id AND ownerUid IS :owner AND isUserAdded=1")
    int deleteOwned(int id, String owner);

    @Query("UPDATE user_atlas SET deleted=1, pending=1, revision=lower(hex(randomblob(16))) "
            + "WHERE id=:id AND ownerUid=:owner AND isUserAdded=1 AND deleted=0")
    int queueDelete(int id, String owner);

    @Query("SELECT * FROM user_atlas WHERE ownerUid=:uid AND pending=1")
    List<userItem> pending(String uid);

    @Query("SELECT * FROM user_atlas WHERE ownerUid=:uid AND cloudId=:key LIMIT 1")
    userItem byCloudId(String uid, String key);

    @Query("UPDATE user_atlas SET pending=0 WHERE ownerUid=:uid AND cloudId=:key AND revision=:revision")
    void confirm(String uid, String key, String revision);

    @androidx.room.Update
    void replaceLocal(userItem item);

    @Insert
    void insert(userItem item);

    @Query("UPDATE user_atlas SET name=:name, title=:title, description=:description, "
            + "category=:category, imagePath=:imagePath, keyword=:keyword, app=:app, revision=lower(hex(randomblob(16))), "
            + "pending=(ownerUid IS NOT NULL) "
            + "WHERE id=:id AND ownerUid IS :owner AND isUserAdded=1 AND deleted=0")
    int updateOwned(int id, String owner, String name, String title, String description,
                    String category, String imagePath, String keyword, String app);

    // SQLite 的 IS 也能比對訪客的 NULL。
    @Query("SELECT * FROM user_atlas WHERE ownerUid IS :ownerUid AND deleted=0 ORDER BY id DESC")
    List<userItem> getForOwner(String ownerUid);
}
