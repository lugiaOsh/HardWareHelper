package tw.edu.niu.hardwarehelper;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tw.edu.niu.hardwarehelper.models.Item;

final class AtlasSearch {
    private static final Pattern LS_MODEL = Pattern.compile("74ls([0-9]{2,3})");
    private final String[] keywords;

    AtlasSearch(String keyword) {
        String query = normalize(keyword);
        keywords = query.isEmpty() ? new String[0] : query.split("\\s+");
    }

    boolean matches(Item item) {
        if (keywords.length == 0) return true;

        // 讓圖上的 7400 也能找到 74LS00，保留原型號和收藏識別碼。
        String name = normalize(item.name);
        Matcher model = LS_MODEL.matcher(name);
        if (model.matches()) name += " 74" + model.group(1);

        String text = name + " " + normalize(item.title) + " " + normalize(item.desc)
                + " " + normalize(item.keyword) + " " + normalize(item.application)
                + " " + normalize(item.type) + " " + normalize(item.voltage)
                + " " + normalize(item.packageName) + " " + normalize(item.pins)
                + " " + normalize(item.pinConfig);
        for (String word : keywords) {
            if (!text.contains(word)) return false;
        }
        return true;
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
