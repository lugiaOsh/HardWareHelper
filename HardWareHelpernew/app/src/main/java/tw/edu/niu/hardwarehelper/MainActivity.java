
package tw.edu.niu.hardwarehelper;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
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


        // 記憶遊戲
        btnMemoryGame.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    MemoryGameActivity.class
            );

            startActivity(intent);
        });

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
