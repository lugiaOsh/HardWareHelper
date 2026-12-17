package tw.edu.niu.hardwarehelper;

import android.content.Context;
import java.util.Locale;

public class FavoriteKeys {

    // 取得收藏者識別
    public static String ownerKey(Context context) {

        String uid = AppDatabase.currentOwnerUid(context);

        if (uid == null || uid.trim().isEmpty()) {
            return "guest";
        }

        return "uid:" + uid;
    }

    // 取得圖鑑識別
    public static String itemKey(int atlasId, String name) {

        // 使用者新增圖鑑
        if (atlasId > 0) {
            return "custom:" + atlasId;
        }

        // 系統預設圖鑑
        if (name == null || name.trim().isEmpty()) {
            return null;
        }

        return "builtin:" +
                name.trim().toLowerCase(Locale.ROOT);
    }
}