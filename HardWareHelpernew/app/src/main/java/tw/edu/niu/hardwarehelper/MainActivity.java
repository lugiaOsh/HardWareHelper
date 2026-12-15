
package tw.edu.niu.hardwarehelper;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.widget.ImageButton;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    ImageButton btnEncyclopedia;
    ImageButton btnQuiz;
    ImageButton btnMemoryGame;

    Spinner spinnerMusic;
    ImageButton btnMute;

    // 音樂資源清單
    int[] musicTracks = {
            R.raw.ayano,
            R.raw.bgmusic,
            R.raw.forest,
            R.raw.moon,
            R.raw.yesterdayevening
    };

    // 音樂名稱
    String[] musicNames = {
            "アヤノの幸福理論",
            "bgm1",
            "想像フォレスト",
            "オツキミリサイタル",
            "夕景イエスタデイ"
    };


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);


        // 取得原本的功能按鈕
        btnEncyclopedia = findViewById(R.id.btnEncyclopedia);
        btnQuiz = findViewById(R.id.btnQuiz);
        btnMemoryGame = findViewById(R.id.btnMemoryGame);


        // 取得音樂控制元件
        spinnerMusic = findViewById(R.id.spinnerMusic);
        btnMute = findViewById(R.id.btnMute);


        // 建立音樂下拉式選單
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        musicNames
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerMusic.setAdapter(adapter);


        // 根據目前播放歌曲設定選單位置
        int currentTrack = MusicManager.getCurrentTrack();

        for (int i = 0; i < musicTracks.length; i++) {

            if (musicTracks[i] == currentTrack) {

                spinnerMusic.setSelection(i, false);

                break;
            }
        }


        // 選擇音樂
        spinnerMusic.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        int selectedMusic =
                                musicTracks[position];

                        // 切換音樂
                        MusicManager.playTrack(
                                MainActivity.this,
                                selectedMusic
                        );
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );


        // 初始化靜音按鈕文字
        //updateMuteButton();
        btnMute = findViewById(R.id.btnMute);

// 暫時強制顯示靜音圖片

        // 靜音 / 取消靜音
        btnMute.setOnClickListener(v -> {

            MusicManager.toggleMute();

            updateMuteButton();
        });


        // 百科
        btnEncyclopedia.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    EncyclopediaActivity.class
            );

            startActivity(intent);
        });


        // 測驗
        btnQuiz.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    ResistorQuizActivity.class
            );

            startActivity(intent);
        });


        // 記憶遊戲：選擇關卡
        btnMemoryGame.setOnClickListener(v -> showMemoryGameMenu());

    }



    // 新增遊戲時，只需在清單中加入一筆資料及對應圖示。
    private static class GameOption {
        final String name;
        final Class<?> activity;
        final int background, border, ink;
        final Bitmap icon;
        GameOption(String name, Class<?> activity, int background, int border,
                   int ink, Bitmap icon) {
            this.name = name; this.activity = activity;
            this.background = background; this.border = border;
            this.ink = ink; this.icon = icon;
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int stroke, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        if (stroke != 0) shape.setStroke(dp(1), stroke);
        return shape;
    }

    private TextView menuText(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text); view.setTextSize(size); view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private void showMemoryGameMenu() {
        GameOption[] games = {
                new GameOption("IC 翻翻看", MemoryGameActivity.class,
                        0xFFE5E7EB, 0xFF9CA3AF, 0xFF606873, createIcIcon()),
                new GameOption("電阻翻翻看", ResistorMemoryGameActivity.class,
                        0xFFF1E6CF, 0xFFAD9270, 0xFF75654F, createResistorIcon()),
                new GameOption("電路符號翻翻看", CircuitMemoryGameActivity.class,
                        0xFFDFEAF5, 0xFF94AEC8, 0xFF54789C, CircuitArt.icon())
        };
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(18), dp(16), dp(12));
        panel.setBackground(rounded(0xFFF5EFFB, 0xFFD7CBE8, 22));
        TextView title = menuText("選擇翻翻看", 20, 0xFF59477D, true);
        panel.addView(title, new LinearLayout.LayoutParams(-1, dp(44)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        for (GameOption game : games) {
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(7), dp(7), dp(7), dp(7));
            card.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22706090),
                    rounded(game.background, 0, 13), null));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, dp(100));
            cardParams.setMargins(0, dp(6), 0, dp(6));
            list.addView(card, cardParams);
            LinearLayout inner = new LinearLayout(this);
            inner.setGravity(Gravity.CENTER_VERTICAL);
            inner.setPadding(dp(6), 0, dp(6), 0);
            inner.setBackground(rounded(Color.TRANSPARENT, game.border, 8));
            card.addView(inner, new LinearLayout.LayoutParams(-1, -1));
            ImageView icon = new ImageView(this);
            icon.setImageBitmap(game.icon);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            inner.addView(icon, new LinearLayout.LayoutParams(dp(96), -1));
            TextView name = menuText(game.name, 18, game.ink, true);
            inner.addView(name, new LinearLayout.LayoutParams(0, -1, 1));
            card.setContentDescription(game.name);
            card.setFocusable(true);
            card.setOnClickListener(v -> {
                dialog.dismiss();
                startActivity(new Intent(MainActivity.this, game.activity));
            });
        }
        Rect visible = new Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(visible);
        int availableHeight = visible.height() > 0 ? visible.height()
                : getResources().getDisplayMetrics().heightPixels;
        int maxListHeight = Math.max(dp(100), availableHeight - dp(180));
        panel.addView(scroll, new LinearLayout.LayoutParams(-1,
                Math.min(games.length * dp(112), maxListHeight)));
        TextView cancel = menuText("取消", 15, 0xFF82709F, false);
        cancel.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22706090),
                rounded(Color.TRANSPARENT, 0xFFB9A6D1, 18), null));
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(dp(100), dp(40));
        cancelParams.gravity = Gravity.CENTER_HORIZONTAL;
        cancelParams.topMargin = dp(8);
        panel.addView(cancel, cancelParams);
        cancel.setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(panel);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = visible.width() > 0 ? visible.width() : getResources().getDisplayMetrics().widthPixels;
            window.setLayout(Math.min(dp(360), width - dp(32)), -2);
        }
    }

    private Bitmap createResistorIcon() {
        Bitmap bitmap = Bitmap.createBitmap(240, 180, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF75654F); p.setStrokeWidth(5);
        canvas.drawLine(24, 65, 216, 65, p);
        RectF body = new RectF(54, 43, 186, 87);
        p.setColor(0xFFCEB48A); canvas.drawRoundRect(body, 13, 13, p);
        p.setColor(0xFF75654F); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f);
        canvas.drawRoundRect(body, 13, 13, p);
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        p.setTextSize(30); canvas.drawText("Ω", 120, 65 - (p.ascent()+p.descent())/2, p);
        p.setTextSize(20); canvas.drawText("RESISTOR", 120, 128, p);
        return bitmap;
    }
    private Bitmap createIcIcon() {
        Bitmap bitmap = Bitmap.createBitmap(480, 360, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(2f, 2f);
        canvas.translate(0, -55);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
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
        p.setColor(0xFF606873);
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

    // 更新靜音按鈕
    private void updateMuteButton() {

        if (MusicManager.isMuted()) {

            btnMute.setImageResource(
                    R.drawable.mute_17235344
            );
        } else {

            btnMute.setImageResource(
                    R.drawable.volume_16701156
            );        }



    }


    // Activity 進入前景
    @Override
    protected void onStart() {

        super.onStart();

        MusicManager.activityStarted(
                this,
                R.raw.bgmusic
        );
    }


    // Activity 離開前景
    @Override
    protected void onStop() {

        super.onStop();

        MusicManager.activityStopped();
    }

}
