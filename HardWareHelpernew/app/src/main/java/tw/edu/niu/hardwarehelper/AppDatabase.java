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
        version = 4
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract AtlasDao atlasDao();
    public abstract FavoriteDao favoriteDao();
    private static AppDatabase instance;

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

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "atlas_database")
                    .addMigrations(
                            MIGRATION_1_2,
                            MIGRATION_2_3,
                            MIGRATION_3_4
                    )
                    .build();
        }
        return instance;
    }
}
