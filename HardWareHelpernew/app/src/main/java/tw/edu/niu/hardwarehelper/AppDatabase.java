package tw.edu.niu.hardwarehelper;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

@Database(
        entities = {
                userItem.class,
                FavoriteItem.class,
                BuiltinChange.class
        },
        version = 6
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract AtlasDao atlasDao();
    public abstract FavoriteDao favoriteDao();
    private static AppDatabase instance;

    boolean toggleFavorite(String ownerKey, String itemKey) {
        return runInTransaction(() -> favoriteDao().toggle(ownerKey, itemKey));
    }

    public static String currentOwnerUid(Context context) {
        if (FirebaseApp.getApps(context).isEmpty()) return null;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? null : user.getUid();
    }

    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE user_atlas ADD COLUMN ownerUid TEXT");
        }
    };
    private static final Migration MIGRATION_2_3 =
            new Migration(2, 3) {

                @Override
                public void migrate(SupportSQLiteDatabase db) {

                    db.execSQL(
                            "CREATE TABLE IF NOT EXISTS atlas_favorites (" +
                                    "ownerKey TEXT NOT NULL, " +
                                    "itemKey TEXT NOT NULL, " +
                                    "createdAt INTEGER NOT NULL, " +
                                    "PRIMARY KEY(ownerKey, itemKey))"
                    );
                }
            };
    // 使用單例模式 (Singleton) 確保全 App 只有一個資料庫連線
    private static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS builtin_changes ("
                    + "ownerKey TEXT NOT NULL, itemKey TEXT NOT NULL, deleted INTEGER NOT NULL, "
                    + "name TEXT, title TEXT, description TEXT, category TEXT, imagePath TEXT, "
                    + "keyword TEXT, application TEXT, PRIMARY KEY(ownerKey, itemKey))");
        }
    };

    private static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE user_atlas ADD COLUMN cloudId TEXT");
            db.execSQL("ALTER TABLE user_atlas ADD COLUMN revision TEXT");
            db.execSQL("ALTER TABLE user_atlas ADD COLUMN pending INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE user_atlas ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0");
            db.execSQL("UPDATE user_atlas SET cloudId=lower(hex(randomblob(16))), "
                    + "revision=lower(hex(randomblob(16))), pending=1 "
                    + "WHERE ownerUid IS NOT NULL AND isUserAdded=1");
        }
    };

    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE atlas_favorites ADD COLUMN pendingRevision TEXT");
            db.execSQL("ALTER TABLE atlas_favorites ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0");
            // 只轉換同帳號的個人圖鑑。訪客與已無對應圖鑑的舊編號留在本機。
            db.execSQL("UPDATE atlas_favorites SET itemKey=COALESCE(("
                    + "SELECT 'cloud:' || cloudId FROM user_atlas "
                    + "WHERE 'uid:' || ownerUid = atlas_favorites.ownerKey "
                    + "AND 'custom:' || id = atlas_favorites.itemKey "
                    + "AND isUserAdded=1 AND deleted=0 AND cloudId <> ''"
                    + "), itemKey) WHERE ownerKey LIKE 'uid:%' AND itemKey LIKE 'custom:%'");
            db.execSQL("UPDATE atlas_favorites SET pendingRevision='legacy' "
                    + "WHERE ownerKey LIKE 'uid:%' AND (itemKey LIKE 'builtin:%' OR itemKey LIKE 'cloud:%')");
        }
    };

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "atlas_database")
                    .addMigrations(
                            MIGRATION_1_2,
                            MIGRATION_2_3,
                            MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6
                    )
                    .build();
        }
        return instance;
    }
}
