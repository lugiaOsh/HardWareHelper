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
        return itemKey(atlasId, name, null);
    }

    public static String itemKey(int atlasId, String name, String cloudId) {

        // 同一筆個人圖鑑在兩台裝置的 Room 編號可能不同。訪客才使用本機編號。
        if (atlasId > 0) {
            if (cloudId != null && !cloudId.isEmpty()) return "cloud:" + cloudId;
            return "custom:" + atlasId;
        }

        // 系統預設圖鑑
        if (name == null || name.trim().isEmpty()) {
            return null;
        }

        return "builtin:" +
                name.trim().toLowerCase(Locale.ROOT);
    }

    static boolean canSync(String ownerKey, String itemKey) {
        return ownerKey.startsWith("uid:") && (itemKey.startsWith("builtin:")
                || itemKey.startsWith("cloud:"));
    }

    static String documentId(String key) {
        // 元件名稱可以包含斜線，Firestore 文件 ID 不可包含斜線。
        return key.replace("%", "%25").replace("/", "%2F");
    }
}
