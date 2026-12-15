package tw.edu.niu.hardwarehelper;

import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import tw.edu.niu.hardwarehelper.models.Card;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;

public class ResistorMemoryGameActivity extends AppCompatActivity {

    LinearLayout container;
    private Bitmap cardBack;

    TextView timerText;

    List<Card> cards = new ArrayList<>();

    ImageButton firstBtn = null;

    ImageButton secondBtn = null;

    boolean isBusy = false;

    // 計時
    long startTime;

    Handler timerHandler = new Handler();

    Runnable timerRunnable;

    // 震動
    Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 鎖直向
        setRequestedOrientation(
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        );

        setContentView(R.layout.activity_memory_game);

        container = findViewById(R.id.container);

        timerText = findViewById(R.id.timerText);
        timerText.setSingleLine(false);

        // 初始化震動
        vibrator = (Vibrator) getSystemService(
                Context.VIBRATOR_SERVICE
        );

        // 電阻題庫：每局隨機抽三組
        List<String> values = new ArrayList<>();
        Collections.addAll(values, "100", "220", "330", "470", "1000", "2200", "4700", "10000", "47000", "100000");
        Collections.shuffle(values);
        for (String value : values.subList(0, 3)) {
            cards.add(new Card(value, true));
            cards.add(new Card(value, false));
        }

        Collections.shuffle(cards);

        // 使用實際可用空間，而非整個螢幕尺寸
        timerText.setText("時間：0 秒");
        android.widget.ScrollView scroll = (android.widget.ScrollView) container.getParent().getParent();
        scroll.setFillViewport(true);
        // 計時獨立置中，提示按鈕緊鄰判讀文字。
        LinearLayout parent = (LinearLayout) timerText.getParent();
        parent.removeView(timerText);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        header.setOrientation(LinearLayout.VERTICAL);
        timerText.setText("時間：0 秒");
        header.addView(timerText, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout hintRow = new LinearLayout(this);
        hintRow.setOrientation(LinearLayout.HORIZONTAL);
        hintRow.setGravity(android.view.Gravity.CENTER);
        TextView instruction = new TextView(this);
        instruction.setText("電阻色環由左至右判讀");
        instruction.setTextSize(TypedValue.COMPLEX_UNIT_PX, timerText.getTextSize());
        instruction.setTextColor(timerText.getCurrentTextColor());
        instruction.setTypeface(timerText.getTypeface());
        hintRow.addView(instruction, new LinearLayout.LayoutParams(-2, -2));
        ImageButton hint = new ImageButton(this);
        hint.setImageResource(R.drawable.hint);
        hint.setScaleType(ImageView.ScaleType.FIT_CENTER);
        hint.setBackground(null);
        hint.setPadding(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));
        hint.setContentDescription("電阻色環小提示");
        hint.setOnClickListener(v -> showHintDialog());
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(dpToPx(32), dpToPx(32));
        hintParams.leftMargin = dpToPx(6);
        hintRow.addView(hint, hintParams);
        header.addView(hintRow, new LinearLayout.LayoutParams(-1, -2));
        parent.addView(header, 0, new LinearLayout.LayoutParams(-1, -2));
        container.setPadding(dpToPx(12), dpToPx(6), dpToPx(12), dpToPx(8));
        container.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        int margin = dpToPx(6);
        int cardWidth = 1;
        int cardHeight = 1;

        cardBack = createCardBack();

        // 建立 UI
        for (int i = 0; i < cards.size(); i += 2) {

            LinearLayout row = new LinearLayout(this);

            row.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            row.setGravity(android.view.Gravity.CENTER_HORIZONTAL);

            for (int j = 0; j < 2; j++) {

                Card c = cards.get(i + j);

                ImageButton btn = new ImageButton(this);

                // 透明按鈕背景
                btn.setBackground(null);
                btn.setPadding(0, 0, 0, 0);

                btn.setImageBitmap(cardBack);

                btn.setScaleType(
                        ImageView.ScaleType.FIT_CENTER
                );

                btn.setAdjustViewBounds(true);

                btn.setTag(c);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                cardWidth,
                                cardHeight
                        );

                params.setMargins(
                        margin,
                        margin,
                        margin,
                        margin
                );

                btn.setLayoutParams(params);

                btn.setOnClickListener(
                        v -> onCardClick(btn)
                );

                row.addView(btn);
            }

            container.addView(row);
        }

        // 等待版面量測完成，並在可用空間變動時重新計算。
        Runnable resizeCards = () -> {
            int availableWidth = container.getWidth() - container.getPaddingLeft()
                    - container.getPaddingRight();
            int availableHeight = scroll.getHeight() - scroll.getPaddingTop()
                    - scroll.getPaddingBottom() - header.getHeight()
                    - container.getPaddingTop() - container.getPaddingBottom();
            if (availableWidth <= 4 * margin || availableHeight <= 6 * margin) return;
            int width = Math.min((availableWidth - 4 * margin) / 2,
                    ((availableHeight - 6 * margin) / 3) * 3 / 4);
            int height = width * 4 / 3;
            for (int r = 0; r < container.getChildCount(); r++) {
                LinearLayout row = (LinearLayout) container.getChildAt(r);
                for (int c = 0; c < row.getChildCount(); c++) {
                    View card = row.getChildAt(c);
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) card.getLayoutParams();
                    if (lp.width != width || lp.height != height) {
                        lp.width = width;
                        lp.height = height;
                        card.setLayoutParams(lp);
                    }
                }
            }
        };
        scroll.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> resizeCards.run());
        header.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot) resizeCards.run();
        });
        scroll.post(resizeCards);

        // 開始計時
        startTime = System.currentTimeMillis();

        timerRunnable = new Runnable() {

            @Override
            public void run() {

                long currentTime =
                        System.currentTimeMillis();

                long elapsed =
                        (currentTime - startTime) / 1000;

                timerText.setText(
                        "時間：" + elapsed + " 秒"
                );

                timerHandler.postDelayed(
                        this,
                        500
                );
            }
        };

        timerHandler.post(timerRunnable);
    }

    private void showHintDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("電阻色環小提示")
                .setMessage("色碼記憶：\n黑0、棕1、紅2、橙3、黃4、綠5、藍6、紫7、灰8、白9\n\n"
                        + "色碼判讀小技巧：\n第一環：第一位數字\n第二環：第二位數字\n第三環：倍率（10 的色碼次方）\n\n"
                        + "舉例：\n橙（3）、紫（7）、黃（×10⁴）\n37 × 10⁴ = 370000 Ω = 370 kΩ")
                .setPositiveButton("返回", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // dp → px
    private int dpToPx(int dp) {

        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }

    // 點擊邏輯
    private void onCardClick(ImageButton btn) {

        if (isBusy
                || btn.getVisibility() != View.VISIBLE) {

            return;
        }

        if (btn == firstBtn) return;

        Card card = (Card) btn.getTag();

        btn.setImageBitmap(getImage(card));

        if (firstBtn == null) {

            firstBtn = btn;

        } else {

            secondBtn = btn;

            isBusy = true;

            new Handler(getMainLooper())
                    .postDelayed(() -> {

                        if (isMatch(
                                firstBtn,
                                secondBtn
                        )) {

                            // 配對成功震動
                            vibratePhone();

                            firstBtn.setVisibility(
                                    View.INVISIBLE
                            );

                            secondBtn.setVisibility(
                                    View.INVISIBLE
                            );

                            if (checkGameEnd()) {

                                showWinDialog();
                            }

                        } else {

                            firstBtn.setImageBitmap(cardBack);

                            secondBtn.setImageBitmap(cardBack);
                        }

                        firstBtn = null;

                        secondBtn = null;

                        isBusy = false;

                    }, 800);
        }
    }

    // 震動
    private void vibratePhone() {

        if (vibrator == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            vibrator.vibrate(
                    VibrationEffect.createOneShot(
                            15,   // 震動時間（毫秒）
                            255    // 最大震動強度
                    )
            );

        } else {

            // 舊版 Android
            vibrator.vibrate(300);
        }
    }

    // 米色極簡電阻卡背，四角透明
    private Bitmap createCardBack() {
        Bitmap bitmap = Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFF1E6CF);
        canvas.drawRoundRect(new RectF(0, 0, 480, 640), 44, 44, p);
        p.setColor(0xFFAD9270);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5);
        canvas.drawRoundRect(new RectF(28, 28, 452, 612), 26, 26, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF75654F);
        p.setStrokeWidth(10);
        canvas.drawLine(72, 250, 408, 250, p);
        RectF resistor = new RectF(126, 210, 354, 290);
        p.setColor(0xFFCEB48A);
        canvas.drawRoundRect(resistor, 25, 25, p);
        p.setColor(0xFF75654F);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        canvas.drawRoundRect(resistor, 25, 25, p);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        p.setTextSize(54);
        canvas.drawText("Ω", 240, 250 - (p.ascent() + p.descent()) / 2, p);
        p.setTextSize(36);
        canvas.drawText("RESISTOR", 240, 383, p);
        p.setTextSize(25);
        return bitmap;
    }

    // 以 Canvas 產生色環圖或電阻值卡片
    private Bitmap getImage(Card card) {
        Bitmap bitmap = Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.drawColor(Color.WHITE);
        int value = Integer.parseInt(card.id);
        if (card.isFront) {
            int[] colors = {0xFF171717, 0xFF804020, 0xFFD52222, 0xFFF08018,
                    0xFFF2D320, 0xFF238B45, 0xFF2455BD, 0xFF8438A5,
                    0xFF888888, 0xFFFFFFFF};
            int digits = value;
            int multiplier = 0;
            while (digits >= 100) { digits /= 10; multiplier++; }
            p.setColor(0xFF888888);
            p.setStrokeWidth(9);
            canvas.drawLine(20, 320, 460, 320, p);
            p.setColor(0xFFE4C79A);
            canvas.drawRoundRect(new RectF(65, 255, 415, 385), 38, 38, p);
            int[] bands = {colors[digits / 10], colors[digits % 10],
                    colors[multiplier]};
            int[] positions = {105, 185, 265};
            for (int i = 0; i < bands.length; i++) {
                p.setColor(bands[i]);
                canvas.drawRect(positions[i], 255, positions[i] + 25, 385, p);
            }
        } else {
            String label = value < 1000 ? value + " Ω" :
                    (value % 1000 == 0 ? String.valueOf(value / 1000) :
                            String.valueOf(value / 1000.0)) + " kΩ";
            p.setColor(Color.BLACK);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(72);
            p.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(label, 240, 320 - (p.ascent() + p.descent()) / 2, p);
        }
        return bitmap;
    }

    // 配對判斷
    private boolean isMatch(ImageButton a,
                            ImageButton b) {

        Card c1 = (Card) a.getTag();

        Card c2 = (Card) b.getTag();

        return c1.id.equals(c2.id) && c1.isFront != c2.isFront;
    }

    // 是否完成
    private boolean checkGameEnd() {

        for (int i = 0;
             i < container.getChildCount();
             i++) {

            LinearLayout row =
                    (LinearLayout)
                            container.getChildAt(i);

            for (int j = 0;
                 j < row.getChildCount();
                 j++) {

                ImageButton btn =
                        (ImageButton)
                                row.getChildAt(j);

                if (btn.getVisibility()
                        == View.VISIBLE) {

                    return false;
                }
            }
        }

        return true;
    }

    // 完成視窗
    private void showWinDialog() {

        timerHandler.removeCallbacks(
                timerRunnable
        );

        long endTime =
                System.currentTimeMillis();

        long elapsedTime =
                (endTime - startTime) / 1000;

        new AlertDialog.Builder(this)
                .setTitle("完成！")
                .setMessage(
                        "你已完成所有配對 💪\n"
                                + "花費時間："
                                + elapsedTime
                                + " 秒"
                )
                .setCancelable(false)

                // 重新開始
                .setPositiveButton(
                        "重新開始",
                        (dialog, which) -> recreate()
                )

                // 返回
                .setNegativeButton(
                        "返回",
                        (dialog, which) -> {

                            finish();
                        }
                )

                .show();
    }
    @Override
    protected void onDestroy() {
        timerHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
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