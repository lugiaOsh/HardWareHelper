package tw.edu.niu.hardwarehelper;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import tw.edu.niu.hardwarehelper.models.Item;

// Keep the original JSON key even after a rename. A deleted row hides the asset for one owner.
@Entity(tableName = "builtin_changes", primaryKeys = {"ownerKey", "itemKey"})
public class BuiltinChange {
    @NonNull public String ownerKey;
    @NonNull public String itemKey;
    public boolean deleted;
    public String name, title, description, category, imagePath, keyword, application;

    public BuiltinChange(@NonNull String ownerKey, @NonNull String itemKey) {
        this.ownerKey = ownerKey;
        this.itemKey = itemKey;
    }

    public void applyTo(Item item) {
        item.name = name;
        item.title = title;
        item.desc = description;
        item.type = category;
        item.imagePath = imagePath;
        item.keyword = keyword;
        item.application = application;
    }
}
