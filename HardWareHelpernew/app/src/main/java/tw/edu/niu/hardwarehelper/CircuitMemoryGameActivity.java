package tw.edu.niu.hardwarehelper;

import android.app.AlertDialog;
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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;

public class CircuitMemoryGameActivity extends AppCompatActivity {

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

        // 電路符號題庫：每局隨機抽三組
        List<String> values = new ArrayList<>();
        Collections.addAll(values, "0", "1", "2", "3", "4", "5", "6", "7");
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
        // 計時與配對說明獨立置中。
        LinearLayout parent = (LinearLayout) timerText.getParent();
        parent.removeView(timerText);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        header.setOrientation(LinearLayout.VERTICAL);
        timerText.setText("時間：0 秒");
        header.addView(timerText, new LinearLayout.LayoutParams(-1, -2));
        TextView instruction = new TextView(this);
        instruction.setText("配對元件外觀與電路符號");
        instruction.setTextSize(TypedValue.COMPLEX_UNIT_PX, timerText.getTextSize());
        instruction.setTextColor(timerText.getCurrentTextColor());
        instruction.setTypeface(timerText.getTypeface());
        instruction.setGravity(android.view.Gravity.CENTER);
        header.addView(instruction, new LinearLayout.LayoutParams(-1, -2));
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
        startTime = android.os.SystemClock.elapsedRealtime();

        timerRunnable = new Runnable() {

            @Override
            public void run() {

                long currentTime =
                        android.os.SystemClock.elapsedRealtime();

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

        btn.setImageBitmap(getImage(card));

        if (firstBtn == null) {

            firstBtn = btn;

        } else {

            secondBtn = btn;

            isBusy = true;

            timerHandler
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

    private Bitmap createCardBack() { return CircuitArt.back(); }
    private Bitmap getImage(Card card) {
        return CircuitArt.face(Integer.parseInt(card.id), card.isFront);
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
                android.os.SystemClock.elapsedRealtime();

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