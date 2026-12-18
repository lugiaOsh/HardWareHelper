package tw.edu.niu.hardwarehelper;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import tw.edu.niu.hardwarehelper.adapters.ItemAdapter;
import tw.edu.niu.hardwarehelper.models.Item;
import tw.edu.niu.hardwarehelper.utils.JsonUtils;

import android.content.res.ColorStateList;
import android.graphics.Color;
import java.util.HashSet;
import java.util.Set;
import android.widget.Toast;

public class EncyclopediaActivity extends AppCompatActivity {

    RecyclerView recyclerView;

    EditText searchBox;

    Button btnAll, btnIC, btnSensor, btnFavorites, buttonAdd;

    TextView emptyView;

    List<Item> fullList;

    List<Item> displayList;

    ItemAdapter adapter;
    private final Set<String> favoriteKeys = new HashSet<>();
    // 記錄正在處理的收藏操作
    private final Set<String> pendingFavoriteKeys = new HashSet<>();
    String currentFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_encyclopedia);

        recyclerView = findViewById(R.id.recyclerView);

        searchBox = findViewById(R.id.searchBox);

        btnAll = findViewById(R.id.btnAll);

        btnIC = findViewById(R.id.btnIC);

        btnSensor = findViewById(R.id.btnSensor);
        btnFavorites = findViewById(R.id.btnFavorites);
        buttonAdd = findViewById(R.id.button);

        emptyView = findViewById(R.id.emptyView);

        recyclerView.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        fullList = new ArrayList<>();

        displayList = new ArrayList<>();

        adapter = new ItemAdapter(
                displayList,
                new ItemAdapter.FavoriteActions() {

                    @Override
                    public boolean isFavorite(Item item) {

                        return isItemFavorite(item);
                    }

                    @Override
                    public boolean isPending(Item item) {

                        String key = keyFor(item);

                        return key == null
                                || pendingFavoriteKeys.contains(key);
                    }

                    @Override
                    public void onFavoriteClick(Item item) {

                        toggleItemFavorite(item);
                    }
                }
        );

        recyclerView.setAdapter(adapter);
        updateFilterButtons();
        // 搜尋
        searchBox.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s,
                                          int start,
                                          int count,
                                          int after) {}

            @Override
            public void onTextChanged(CharSequence s,
                                      int start,
                                      int before,
                                      int count) {

                updateList(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // 全部
        btnAll.setOnClickListener(v -> {

            currentFilter = "ALL";

            updateFilterButtons();

            updateList(searchBox.getText().toString());
        });

        // IC
        btnIC.setOnClickListener(v -> {

            currentFilter = "IC";

            updateFilterButtons();

            updateList(searchBox.getText().toString());
        });

        // 感測器
        btnSensor.setOnClickListener(v -> {

            currentFilter = "sensor";

            updateFilterButtons();

            updateList(searchBox.getText().toString());
        });
        // 我的收藏
        btnFavorites.setOnClickListener(v -> {

            currentFilter = "FAVORITES";

            updateFilterButtons();

            updateList(searchBox.getText().toString());
        });
        // 新增
        buttonAdd.setOnClickListener(v -> {

            Intent intent = new Intent(
                    EncyclopediaActivity.this,
                    AddActivity.class
            );

            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        sync = AtlasSync.start(this, this::reloadData);

        reloadData();
    }

    private AtlasSync sync;

    @Override
    protected void onPause() {
        if (sync != null) sync.stop();
        super.onPause();
    }

    private int loadVersion;

    private void reloadData() {
        int version = ++loadVersion;
        String owner = AppDatabase.currentOwnerUid(this);
        String favoriteOwner = FavoriteKeys.ownerKey(this);
        AppDatabase db = AppDatabase.getInstance(this);

        fullList.clear();
        displayList.clear();
        favoriteKeys.clear();
        adapter.notifyDataSetChanged();
        db.getQueryExecutor().execute(() -> {
            List<Item> loaded = new ArrayList<>();

            // JSON 圖鑑資料
            List<Item> jsonItems =
                    JsonUtils.loadItems(this);

            if (jsonItems != null) {

                java.util.Map<String, BuiltinChange> changes = new java.util.HashMap<>();
                for (BuiltinChange change : db.atlasDao().builtinChanges(favoriteOwner)) {
                    changes.put(change.itemKey, change);
                }
                for (Item item : jsonItems) {
                    item.builtinKey = FavoriteKeys.itemKey(0, item.name);
                    BuiltinChange change = changes.get(item.builtinKey);
                    if (change != null) {
                        if (change.deleted) continue;
                        change.applyTo(item);
                    }
                    loaded.add(item);
                }
            }

            // Room 使用者新增資料
            List<userItem> userItems = db.atlasDao().getForOwner(owner);

            for (userItem u : userItems) {

                Item item = new Item();
                if (u.isUserAdded) item.atlasId = u.id;
                item.keyword = u.keyword;

                item.name = u.name;

                item.title = u.title;

                item.desc = u.description;

                item.type = u.category;

                item.application = u.app;

                // drawable 預設圖
                item.image = "ic_launcher_foreground";

                // 使用者新增圖片
                item.imagePath = u.imagePath;

                loaded.add(item);
            }
            // 從 Room 讀取目前使用者的收藏資料
            List<String> loadedFavorites =
                    db.favoriteDao().getFavoriteKeys(favoriteOwner);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || version != loadVersion
                        || !Objects.equals(owner, AppDatabase.currentOwnerUid(this))
                        || !favoriteOwner.equals(FavoriteKeys.ownerKey(this))) return;
                fullList = loaded;
                // 更新收藏清單
                favoriteKeys.clear();
                favoriteKeys.addAll(loadedFavorites);
                updateList(searchBox.getText().toString());
            });
        });
    }

    // 更新列表
    private void updateList(String keyword) {

        displayList.clear();

        // 統一大小寫及移除前後空白
        String query = normalizeText(keyword);

        // 支援多關鍵詞搜尋
        String[] keywords = query.isEmpty()
                ? new String[0]
                : query.split("\\s+");

        for (Item item : fullList) {

            // 我的收藏分類
            if (currentFilter.equals("FAVORITES")) {

                if (!isItemFavorite(item)) {
                    continue;
                }

            } else if (!currentFilter.equals("ALL")) {

                // 原本的 IC、Sensor 分類
                if (item.type == null
                        || !item.type.equalsIgnoreCase(currentFilter)) {
                    continue;
                }
            }

            // 整合所有可搜尋欄位
            String searchableText =
                    normalizeText(item.name) + " " +
                            normalizeText(item.title) + " " +
                            normalizeText(item.desc) + " " +
                            normalizeText(item.keyword) + " " +
                            normalizeText(item.application) + " " +
                            normalizeText(item.type) + " " +
                            normalizeText(item.voltage) + " " +
                            normalizeText(item.packageName) + " " +
                            normalizeText(item.pins) + " " +
                            normalizeText(item.pinConfig);

            // 確認所有關鍵詞是否符合
            boolean matched = true;

            for (String word : keywords) {

                if (!searchableText.contains(word)) {
                    matched = false;
                    break;
                }
            }

            if (matched) {
                displayList.add(item);
            }
        }

        adapter.notifyDataSetChanged();

        // 空資料提示
        if (displayList.isEmpty()) {

            emptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);

        } else {

            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
    // 判斷指定圖鑑是否已收藏
    private static String keyFor(Item item) {
        return item.builtinKey != null ? item.builtinKey : FavoriteKeys.itemKey(item.atlasId, item.name);
    }

    private boolean isItemFavorite(Item item) {

        String key = keyFor(item);

        return key != null && favoriteKeys.contains(key);
    }
    // 切換圖鑑卡片的收藏狀態
    private void toggleItemFavorite(Item item) {

        String itemKey = keyFor(item);

        // 避免無效識別及重複操作
        if (itemKey == null
                || pendingFavoriteKeys.contains(itemKey)) {
            return;
        }

        String ownerKey = FavoriteKeys.ownerKey(this);

        AppDatabase db = AppDatabase.getInstance(this);

        int version = loadVersion;

        // 標記正在處理
        pendingFavoriteKeys.add(itemKey);

        adapter.notifyDataSetChanged();

        db.getTransactionExecutor().execute(() -> {

            try {

                boolean favorite = db.runInTransaction(() -> {

                    FavoriteDao dao = db.favoriteDao();

                    boolean current =
                            dao.isFavorite(ownerKey, itemKey) > 0;

                    if (current) {

                        // 取消收藏
                        dao.deleteFavorite(ownerKey, itemKey);

                    } else {

                        // 新增收藏
                        dao.insert(new FavoriteItem(
                                ownerKey,
                                itemKey,
                                System.currentTimeMillis()
                        ));
                    }

                    return !current;
                });

                runOnUiThread(() -> {

                    pendingFavoriteKeys.remove(itemKey);

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // 避免帳號切換或重新載入造成資料不一致
                    if (!ownerKey.equals(FavoriteKeys.ownerKey(this))
                            || version != loadVersion) {

                        reloadData();
                        return;
                    }

                    // 即時更新收藏清單
                    if (favorite) {

                        favoriteKeys.add(itemKey);

                    } else {

                        favoriteKeys.remove(itemKey);
                    }

                    // 重新整理目前分類與搜尋結果
                    updateList(searchBox.getText().toString());

                    Toast.makeText(
                            this,
                            favorite ? "已加入收藏" : "已取消收藏",
                            Toast.LENGTH_SHORT
                    ).show();
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "AtlasFavorite",
                        "卡片收藏操作失敗",
                        e
                );

                runOnUiThread(() -> {

                    pendingFavoriteKeys.remove(itemKey);

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    reloadData();

                    Toast.makeText(
                            this,
                            "收藏操作失敗",
                            Toast.LENGTH_SHORT
                    ).show();
                });
            }
        });
    }
    // 統一搜尋文字格式
    private String normalizeText(String text) {

        if (text == null) {
            return "";
        }

        return text.trim().toLowerCase(Locale.ROOT);
    }
    // 更新分類按鈕的選取狀態
    private void updateFilterButtons() {

        setFilterButtonStyle(btnAll, currentFilter.equals("ALL"));

        setFilterButtonStyle(btnIC, currentFilter.equals("IC"));

        setFilterButtonStyle(btnSensor, currentFilter.equals("sensor"));

        setFilterButtonStyle(btnFavorites, currentFilter.equals("FAVORITES"));
    }

    // 設定分類按鈕顏色
    private void setFilterButtonStyle(Button button, boolean selected) {

        button.setSelected(selected);

        if (selected) {

            button.setBackgroundTintList(
                    ColorStateList.valueOf(Color.parseColor("#6750A4"))
            );

            button.setTextColor(Color.WHITE);

        } else {

            button.setBackgroundTintList(
                    ColorStateList.valueOf(Color.parseColor("#EADDFF"))
            );

            button.setTextColor(Color.parseColor("#21005D"));
        }
    }
    protected void onStart() {
        super.onStart();
        // 👉 頁面亮起：計動計數器並確保音樂播放
        MusicManager.activityStarted(this, R.raw.bgmusic);
    }

    @Override
    protected void onStop() {
        super.onStop();
        // 👉 頁面隱藏：減少計數，若全退則會自動暫停
        MusicManager.activityStopped();
    }
}
