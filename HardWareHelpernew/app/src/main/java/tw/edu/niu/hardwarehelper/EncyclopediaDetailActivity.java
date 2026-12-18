package tw.edu.niu.hardwarehelper;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.content.ClipData;

import androidx.core.content.FileProvider;
import androidx.core.view.OneShotPreDrawListener;

import android.widget.Button;
import android.content.res.ColorStateList;

import java.io.FileOutputStream;
import java.io.IOException;
import android.net.Uri;
import android.content.Intent;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import java.io.File;

import tw.edu.niu.hardwarehelper.models.Item;

public class EncyclopediaDetailActivity
        extends AppCompatActivity {

    ImageView img;

    ImageView pinImg;

    TextView name;

    TextView title;

    TextView voltage;

    TextView pkg;

    TextView pins;

    TextView desc;

    TextView app;

    TextView pinConfig;

    CardView basicCard;

    private final ActivityResultLauncher<Intent> editor = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) finish();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(
                R.layout.activity_encyclopedia_detail
        );

        img = findViewById(R.id.img);

        pinImg = findViewById(R.id.pinImg);

        name = findViewById(R.id.name);

        title = findViewById(R.id.title);

        voltage = findViewById(R.id.voltage);

        pkg = findViewById(R.id.pkg);

        pins = findViewById(R.id.pins);

        desc = findViewById(R.id.desc);

        app = findViewById(R.id.app);

        pinConfig = findViewById(R.id.pinConfig);
        int atlasId = getIntent().getIntExtra("atlasId", 0);
        if (atlasId > 0 || getIntent().getStringExtra("builtinKey") != null) {
            findViewById(R.id.atlasActions).setVisibility(View.VISIBLE);
            View edit = findViewById(R.id.editAtlas);
            View delete = findViewById(R.id.deleteAtlas);
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_atlas)
                    .setMessage(getString(R.string.delete_atlas_message, name.getText()))
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.confirm_delete_atlas,
                            (dialog, which) -> deleteAtlas(atlasId, edit, delete))
                    .show());
            edit.setOnClickListener(v -> editor.launch(
                    new Intent(this, AddActivity.class).putExtras(getIntent())));
        }

        // 基本資訊卡片
        basicCard =
                (CardView) voltage.getParent().getParent();

        // 接收資料
        Item item = new Item();

        item.name =
                getIntent().getStringExtra("name");

        item.title =
                getIntent().getStringExtra("title");

        item.desc =
                getIntent().getStringExtra("desc");

        item.application =
                getIntent().getStringExtra("application");

        item.voltage =
                getIntent().getStringExtra("voltage");

        item.packageName =
                getIntent().getStringExtra("packageName");

        item.pins =
                getIntent().getStringExtra("pins");

        item.image =
                getIntent().getStringExtra("image");

        item.imagePath =
                getIntent().getStringExtra("imagePath");

        item.pinImage =
                getIntent().getStringExtra("pinImage");

        item.pinConfig =
                getIntent().getStringExtra("pinConfig");
        // 分享圖鑑
        findViewById(R.id.btnShare).setOnClickListener(v -> {
            showShareDialog(item);
        });
        // 初始化收藏功能
        setupFavoriteButton(atlasId, item);
        // 主圖片
        if (item.imagePath != null
                && !item.imagePath.isEmpty()) {

            File imgFile =
                    new File(item.imagePath);

            if (imgFile.exists()) {

                img.setImageURI(
                        Uri.fromFile(imgFile)
                );

            } else {

                img.setImageResource(
                        R.drawable.ic_launcher_foreground
                );
            }

        } else {

            int imageId =
                    getResources().getIdentifier(
                            item.image,
                            "drawable",
                            getPackageName()
                    );

            if (imageId == 0) {

                imageId =
                        R.drawable.ic_launcher_foreground;
            }

            img.setImageResource(imageId);
        }

        // 名稱
        name.setText(safeText(item.name));

        // 標題
        title.setText(safeText(item.title));

        // 功能說明
        desc.setText(safeText(item.desc));

        // 應用範圍
        app.setText(safeText(item.application));

        // 是否為使用者新增資料
        boolean isUserItem =
                item.voltage == null
                        && item.packageName == null
                        && item.pins == null;

        if (isUserItem) {

            // 隱藏基本資訊
            basicCard.setVisibility(View.GONE);

            // 隱藏 pin 圖
            pinImg.setVisibility(View.GONE);

            // 隱藏 pinConfig
            pinConfig.setVisibility(View.GONE);

        } else {

            // 基本資訊
            voltage.setText(
                    "電壓：" + safeText(item.voltage)
            );

            pkg.setText(
                    "封裝：" + safeText(item.packageName)
            );

            pins.setText(
                    "腳位：" + safeText(item.pins)
            );

            // pin image
            if (item.pinImage != null) {

                int pinId =
                        getResources().getIdentifier(
                                item.pinImage,
                                "drawable",
                                getPackageName()
                        );

                if (pinId != 0) {

                    pinImg.setImageResource(pinId);

                } else {

                    pinImg.setVisibility(View.GONE);
                }

            } else {

                pinImg.setVisibility(View.GONE);
            }

            // pin config
            if (item.pinConfig != null
                    && !item.pinConfig.trim().isEmpty()) {

                pinConfig.setVisibility(View.VISIBLE);

                pinConfig.setText(item.pinConfig);

            } else {

                pinConfig.setVisibility(View.GONE);
            }
        }
    }

    private void deleteAtlas(int id, View edit, View delete) {
        String ownerKey = FavoriteKeys.ownerKey(this);
        String builtinKey = getIntent().getStringExtra("builtinKey");
        if (builtinKey != null && !ownerKey.equals(getIntent().getStringExtra("atlasOwner"))) {
            Toast.makeText(this, R.string.atlas_unavailable, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        edit.setEnabled(false);
        delete.setEnabled(false);
        String owner = AppDatabase.currentOwnerUid(this);
        AppDatabase db = AppDatabase.getInstance(this);
        db.getTransactionExecutor().execute(() -> {
            int result;
            try {
                result = db.runInTransaction(() -> {
                    if (builtinKey != null) {
                        BuiltinChange change = new BuiltinChange(ownerKey, builtinKey);
                        change.deleted = true;
                        db.atlasDao().saveBuiltin(change);
                        db.favoriteDao().deleteFavorite(ownerKey, builtinKey);
                        return 1;
                    }
                    int count = owner == null ? db.atlasDao().deleteOwned(id, null)
                            : db.atlasDao().queueDelete(id, owner);
                    if (count == 1) db.favoriteDao().deleteFavorite(ownerKey, "custom:" + id);
                    return count;
                });
            } catch (android.database.SQLException error) {
                result = -1;
            }
            final int count = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (count < 0) {
                    edit.setEnabled(true);
                    delete.setEnabled(true);
                    Toast.makeText(this, R.string.atlas_delete_failed, Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(this, count == 1 ? R.string.atlas_deleted : R.string.atlas_unavailable,
                        Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
    // 初始化收藏按鈕
    private void setupFavoriteButton(int atlasId, Item item) {

        Button btnFavorite = findViewById(R.id.btnFavorite);

        String builtinKey = getIntent().getStringExtra("builtinKey");
        String itemKey = builtinKey != null ? builtinKey : FavoriteKeys.itemKey(atlasId, item.name);

        // 無法取得圖鑑識別時，不開放收藏
        if (itemKey == null) {
            btnFavorite.setEnabled(false);
            return;
        }

        // 讀取原本的收藏狀態
        updateFavorite(btnFavorite, itemKey, false);

        // 點擊收藏或取消收藏
        btnFavorite.setOnClickListener(v -> {
            updateFavorite(btnFavorite, itemKey, true);
        });
    }
    // 讀取或切換收藏狀態
    private void updateFavorite(
            Button button,
            String itemKey,
            boolean toggle) {

        String ownerKey = FavoriteKeys.ownerKey(this);

        AppDatabase db = AppDatabase.getInstance(this);

        // 避免使用者連續點擊
        button.setEnabled(false);

        db.getTransactionExecutor().execute(() -> {

            try {

                boolean favorite = db.runInTransaction(() -> {

                    FavoriteDao dao = db.favoriteDao();

                    boolean current =
                            dao.isFavorite(ownerKey, itemKey) > 0;

                    if (!toggle) {
                        return current;
                    }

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

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // 如果帳號已切換，重新讀取收藏狀態
                    if (!ownerKey.equals(FavoriteKeys.ownerKey(this))) {
                        updateFavorite(button, itemKey, false);
                        return;
                    }

                    setFavoriteButtonStyle(button, favorite);

                    button.setEnabled(true);

                    if (toggle) {

                        Toast.makeText(
                                this,
                                favorite ? "已加入收藏" : "已取消收藏",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "AtlasFavorite",
                        "收藏操作失敗",
                        e
                );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    button.setEnabled(true);

                    Toast.makeText(
                            this,
                            "收藏操作失敗",
                            Toast.LENGTH_SHORT
                    ).show();
                });
            }
        });
    }
    // 更新收藏按鈕的外觀
    private void setFavoriteButtonStyle(
            Button button,
            boolean favorite) {

        button.setSelected(favorite);

        if (favorite) {

            button.setText("♥ 已收藏");

            button.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#D32F2F")
                    )
            );

            button.setTextColor(Color.WHITE);

        } else {

            button.setText("♡ 收藏");

            button.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#EADDFF")
                    )
            );

            button.setTextColor(
                    Color.parseColor("#21005D")
            );
        }
    }
    // 選擇圖鑑分享方式
    private void showShareDialog(Item item) {

        String[] options = {
                "分享文字",
                "分享完整圖鑑圖片"
        };

        new AlertDialog.Builder(this)
                .setTitle("選擇分享方式")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {

                        shareItem(item);

                    } else {

                        shareAtlasImage();
                    }

                })
                .setNegativeButton("取消", null)
                .show();
    }
    // 擷取並分享完整圖鑑圖片
    private void shareAtlasImage() {

        View content = findViewById(R.id.atlasShareContent);

        View interactionActions =
                findViewById(R.id.interactionActions);

        View atlasActions =
                findViewById(R.id.atlasActions);

        // 記錄原本的按鈕顯示狀態
        int interactionVisibility =
                interactionActions.getVisibility();

        int atlasVisibility =
                atlasActions.getVisibility();

        // 暫時隱藏分享、收藏、編輯及刪除按鈕
        interactionActions.setVisibility(View.GONE);
        atlasActions.setVisibility(View.GONE);

        // 等待版面重新排列後再擷取
        OneShotPreDrawListener.add(content, () -> {

            Bitmap bitmap = null;

            try {

                int width = content.getWidth();
                int height = content.getHeight();

                if (width <= 0 || height <= 0) {
                    throw new IOException("圖鑑畫面尚未完成載入");
                }

                // 建立完整圖鑑圖片
                bitmap = Bitmap.createBitmap(
                        width,
                        height,
                        Bitmap.Config.ARGB_8888
                );

                Canvas canvas = new Canvas(bitmap);

                // 保留原本圖鑑背景顏色
                canvas.drawColor(Color.parseColor("#F3F0F7"));

                // 繪製完整圖鑑內容
                content.draw(canvas);

                // 建立圖片暫存資料夾
                File folder = new File(
                        getCacheDir(),
                        "atlas_share"
                );

                if (!folder.exists() && !folder.mkdirs()) {
                    throw new IOException("無法建立分享資料夾");
                }

                // 建立 PNG 圖片
                File imageFile = new File(
                        folder,
                        "HardWareHelper_"
                                + System.currentTimeMillis()
                                + ".png"
                );

                try (FileOutputStream output =
                             new FileOutputStream(imageFile)) {

                    if (!bitmap.compress(
                            Bitmap.CompressFormat.PNG,
                            100,
                            output)) {

                        throw new IOException("圖片儲存失敗");
                    }
                }

                // 取得可安全分享的圖片 URI
                Uri imageUri = FileProvider.getUriForFile(
                        this,
                        getPackageName() + ".atlas.share",
                        imageFile
                );

                // 建立圖片分享 Intent
                Intent shareIntent =
                        new Intent(Intent.ACTION_SEND);

                shareIntent.setType("image/png");

                shareIntent.putExtra(
                        Intent.EXTRA_STREAM,
                        imageUri
                );

                shareIntent.setClipData(
                        ClipData.newRawUri("圖鑑圖片", imageUri)
                );

                shareIntent.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );

                // 開啟 Android 分享選單
                startActivity(
                        Intent.createChooser(
                                shareIntent,
                                "分享圖鑑圖片"
                        )
                );

            } catch (Exception e) {

                android.util.Log.e(
                        "AtlasShare",
                        "圖片分享失敗",
                        e
                );

                Toast.makeText(
                        this,
                        "圖片分享失敗，請稍後再試",
                        Toast.LENGTH_SHORT
                ).show();

            } finally {

                // 恢復原本的按鈕顯示狀態
                interactionActions.setVisibility(
                        interactionVisibility
                );

                atlasActions.setVisibility(
                        atlasVisibility
                );

                if (bitmap != null) {
                    bitmap.recycle();
                }
            }
        });
    }
    // 分享圖鑑文字
    private void shareItem(Item item) {

        StringBuilder content = new StringBuilder();

        content.append("【HardWareHelper 電子元件圖鑑】\n\n");

        appendShareField(content, "元件名稱", item.name);
        appendShareField(content, "標題", item.title);
        appendShareField(content, "工作電壓", item.voltage);
        appendShareField(content, "封裝", item.packageName);
        appendShareField(content, "腳位", item.pins);
        appendShareField(content, "功能說明", item.desc);
        appendShareField(content, "腳位配置", item.pinConfig);
        appendShareField(content, "應用範圍", item.application);

        content.append("\n來自 HardWareHelper 電子元件學習系統");

        // 建立 Android 分享功能
        Intent shareIntent = new Intent(Intent.ACTION_SEND);

        shareIntent.setType("text/plain");

        shareIntent.putExtra(
                Intent.EXTRA_SUBJECT,
                "HardWareHelper 圖鑑 - " + safeText(item.name)
        );

        shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                content.toString()
        );

        // 開啟系統分享選單
        startActivity(
                Intent.createChooser(shareIntent, "分享圖鑑")
        );
    }

    // 只加入有資料的欄位
    private void appendShareField(
            StringBuilder content,
            String label,
            String value) {

        if (value != null && !value.trim().isEmpty()) {

            content.append(label)
                    .append("：")
                    .append(value)
                    .append("\n");
        }
    }
    private String safeText(String text) {

        if (text == null
                || text.trim().isEmpty()) {

            return "無資料";
        }

        return text;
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
