package tw.edu.niu.hardwarehelper;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.content.Context;
import android.content.Intent;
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
import tw.edu.niu.hardwarehelper.models.IC;

public class MemoryGameActivity extends AppCompatActivity {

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

        // 初始化震動
        vibrator = (Vibrator) getSystemService(
                Context.VIBRATOR_SERVICE
        );

        // IC 資料
        List<IC> allIC = new ArrayList<>();

        allIC.add(new IC("7408", "AND"));

        allIC.add(new IC("7432", "OR"));

        allIC.add(new IC("7486", "XOR"));

        allIC.add(new IC("7400", "NAND"));

        allIC.add(new IC("7402", "NOR"));
        allIC.add(new IC("7404", "NOT"));

        // 隨機抽 3 組
        Collections.shuffle(allIC);

        List<IC> selected = allIC.subList(0, 3);

        // 建立卡片
        for (IC ic : selected) {

            cards.add(new Card(ic.id, true));

            cards.add(new Card(ic.id, false));
        }

        Collections.shuffle(cards);

        android.widget.ScrollView scroll = (android.widget.ScrollView) container.getParent().getParent();
        scroll.setFillViewport(true);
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
                    - scroll.getPaddingBottom() - timerText.getHeight()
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
        timerText.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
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

        btn.setImageResource(getImage(card));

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

    private Bitmap createCardBack() {
        Bitmap bitmap = Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(2f, 2f);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFE5E7EB);
        canvas.drawRoundRect(new RectF(0, 0, 240, 320), 22, 22, p);
        p.setColor(0xFF9CA3AF);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f);
        canvas.drawRoundRect(new RectF(14, 14, 226, 306), 13, 13, p);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2f);
        // 遠側接腳先畫，由晶片本體遮擋。
        for (int i = 0; i < 2; i++) {
            float x = 44 + i * 16, y = 148 - i * 9.26f;
            Path pin = new Path();
            pin.moveTo(x, y); pin.rLineTo(-6, 3.5f); pin.rLineTo(0, 26);
            pin.rLineTo(4, 2.3f); pin.rLineTo(0, -23); pin.rLineTo(5, -3);
            pin.close();
            drawOutlined(canvas, p, pin, 0xFFD1D5DB);
        }
        drawOutlined(canvas, p, polygon(39,151,153,85,203,114,89,180), 0xFFF0F1F3);
        drawOutlined(canvas, p, polygon(39,151,39,162,89,191,89,180), 0xFFD1D5DB);
        drawOutlined(canvas, p, polygon(89,180,203,114,203,125,89,191), 0xFFC4C9D0);
        for (int i = 0; i < 7; i++) {
            float x = 95 + i * 16, y = 184 - i * 9.26f;
            Path pin = new Path();
            pin.moveTo(x, y); pin.rLineTo(6, 3.5f); pin.rQuadTo(2, 1, 2, 4);
            pin.rLineTo(0, 16); pin.rLineTo(-4, 2.3f); pin.rLineTo(0, -16);
            pin.rLineTo(-4, -2.3f); pin.close();
            drawOutlined(canvas, p, pin, 0xFFE5E7EB);
        }
        p.setStyle(Paint.Style.STROKE);
        canvas.drawOval(new RectF(53, 148.6f, 61, 153.4f), p);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setTextSize(26);
        canvas.save();
        canvas.translate(121, 139);
        canvas.rotate(-30);
        canvas.skew(0.4663f, 0);
        canvas.drawText("IC", 0, 0, p);
        canvas.restore();
        return bitmap;
    }

    private Path polygon(float... xy) {
        Path path = new Path();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.close();
        return path;
    }

    private void drawOutlined(Canvas canvas, Paint p, Path path, int fill) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        canvas.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFF606873);
        canvas.drawPath(path, p);
    }

    // 圖片對應
    private int getImage(Card card) {

        if (card.isFront) {

            switch (card.id) {

                case "7408":
                    return R.drawable.ic_7408;

                case "7432":
                    return R.drawable.ic_7432;

                case "7486":
                    return R.drawable.ic_7486;

                case "7400":
                    return R.drawable.ic_7400;

                case "7402":
                    return R.drawable.ic_7402;

                case "7404":
                    return R.drawable.ic_7404;
            }

        } else {

            switch (card.id) {

                case "7408":
                    return R.drawable.ic_7408_pin;

                case "7432":
                    return R.drawable.ic_7432_pin;

                case "7486":
                    return R.drawable.ic_7486_pin;

                case "7400":
                    return R.drawable.ic_7400_pin;

                case "7402":
                    return R.drawable.ic_7402_pin;

                case "7404":
                    return R.drawable.ic_7404_pin;
            }
        }

        return R.drawable.card_back;
    }

    // 配對判斷
    private boolean isMatch(ImageButton a,
                            ImageButton b) {

        Card c1 = (Card) a.getTag();

        Card c2 = (Card) b.getTag();

        return c1.id.equals(c2.id);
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

                            Intent intent =
                                    new Intent(
                                            MemoryGameActivity.this,
                                            MainActivity.class
                                    );

                            startActivity(intent);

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