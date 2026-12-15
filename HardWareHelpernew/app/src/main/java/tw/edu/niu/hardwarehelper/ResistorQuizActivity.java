
package tw.edu.niu.hardwarehelper;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.LinkedHashSet;
import java.util.Random;

public class ResistorQuizActivity extends AppCompatActivity {

    TextView textLevel, textRightAnswer;

    View band1, band2, band3;

    Button button1, button2, button3;

    Dialog dialoghint;

    int level = 0;
    int great = 0;
    int rightAns = 0;

    private final Random random = new Random();

    int[] colors = {
            0xFF000000, // 黑
            0xFF8B4513, // 棕
            0xFFFF0000, // 紅
            0xFFFFA500, // 橙
            0xFFFFFF00, // 黃
            0xFF008000, // 綠
            0xFF0000FF, // 藍
            0xFF800080, // 紫
            0xFF808080, // 灰
            0xFFFFFFFF  // 白
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resistor_quiz);

        textLevel = findViewById(R.id.textQuestionNumber);
        textRightAnswer = findViewById(R.id.textRightAns);

        button1 = findViewById(R.id.button);
        button2 = findViewById(R.id.button2);
        button3 = findViewById(R.id.button3);

        band1 = findViewById(R.id.view);
        band2 = findViewById(R.id.view2);
        band3 = findViewById(R.id.view3);

        textLevel.setText("Q: " + level + " / 10");
        textRightAnswer.setText("RA: " + great + " / 10");

        getARandomQuestion();
    }

    // 計算三環電阻值
    private int calculateResistance(int a, int b, int c) {
        return (a * 10 + b) * (int) Math.pow(10, c);
    }

    // 產生新題目與選項
    private void getARandomQuestion() {

        button1.setBackgroundResource(R.drawable.buttons_option_bg);
        button2.setBackgroundResource(R.drawable.buttons_option_bg);
        button3.setBackgroundResource(R.drawable.buttons_option_bg);

        int a, b, c;

        do {
            a = random.nextInt(10);
            b = random.nextInt(10);
            c = random.nextInt(5);

            rightAns = calculateResistance(a, b, c);

        } while (rightAns == 0);

        // 顯示三個電阻色環
        band1.setBackgroundColor(colors[a]);
        band2.setBackgroundColor(colors[b]);
        band3.setBackgroundColor(colors[c]);

        // 建立三種不同色環誤判的錯誤選項
        LinkedHashSet<Integer> optionSet = new LinkedHashSet<>();

        optionSet.add(rightAns);

// 第一環數字看錯
        int wrong1 = calculateResistance((a + 1) % 10, b, c);

// 第二環數字看錯
        int wrong2 = calculateResistance(a, (b + 1) % 10, c);

// 第三環倍率看錯
        int wrong3 = calculateResistance(a, b, (c + 1) % 5);

// 加入錯誤答案
        if (wrong1 != rightAns) {
            optionSet.add(wrong1);
        }

        if (wrong2 != rightAns) {
            optionSet.add(wrong2);
        }

        if (wrong3 != rightAns) {
            optionSet.add(wrong3);
        }

// 如果已經有三個以上選項，只保留正確答案及兩個錯誤答案
        while (optionSet.size() > 3) {
            Integer lastValue = null;

            for (Integer value : optionSet) {
                if (value != rightAns) {
                    lastValue = value;
                }
            }

            if (lastValue != null) {
                optionSet.remove(lastValue);
            }
        }

// 如果選項不足三個，補充其他錯誤答案
        while (optionSet.size() < 3) {

            int wrong = calculateResistance(
                    random.nextInt(10),
                    random.nextInt(10),
                    random.nextInt(5)
            );

            if (wrong != rightAns) {
                optionSet.add(wrong);
            }
        }

// 轉換成陣列
        int[] options = new int[3];

        int index = 0;

        for (int value : optionSet) {
            options[index++] = value;
        }

// 隨機排列三個選項
        for (int i = options.length - 1; i > 0; i--) {

            int j = random.nextInt(i + 1);

            int temp = options[i];
            options[i] = options[j];
            options[j] = temp;
        }

// 設定按鈕文字
        button1.setText(String.valueOf(options[0]));
        button2.setText(String.valueOf(options[1]));
        button3.setText(String.valueOf(options[2]));
    }

    public void onbutton1(View view) {
        checkAnswer(button1);
    }

    public void onbutton2(View view) {
        checkAnswer(button2);
    }

    public void onbutton3(View view) {
        checkAnswer(button3);
    }

    private void checkAnswer(Button button) {

        // 避免同一題被重複點擊
        if (!button1.isEnabled()) {
            return;
        }

        button1.setEnabled(false);
        button2.setEnabled(false);
        button3.setEnabled(false);

        if (button.getText().toString().equals(String.valueOf(rightAns))) {

            button.setBackgroundResource(R.drawable.right_answer_bg);

            great++;

            textRightAnswer.setText("RA: " + great + " / 10");

        } else {

            button.setBackgroundResource(R.drawable.wrong_answer_bg);
        }

        level++;

        textLevel.setText("Q: " + level + " / 10");

        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (level < 10) {

                getARandomQuestion();

                button1.setEnabled(true);
                button2.setEnabled(true);
                button3.setEnabled(true);

            } else {

                Intent intent = new Intent(
                        ResistorQuizActivity.this,
                        QuizResultActivity.class
                );

                intent.putExtra("RA", great);

                startActivity(intent);

                finish();
            }

        }, 1000);
    }

    public void onhint(View view) {

        dialoghint = new Dialog(ResistorQuizActivity.this);

        dialoghint.setContentView(R.layout.activity_hint);

        dialoghint.setCancelable(false);

        Button back = dialoghint.findViewById(R.id.button5);

        back.setOnClickListener(v -> dialoghint.dismiss());

        dialoghint.show();

        // 放大 Hint 視窗
        if (dialoghint.getWindow() != null) {

            dialoghint.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        MusicManager.activityStarted(this, R.raw.bgmusic);
    }

    @Override
    protected void onStop() {
        super.onStop();

        MusicManager.activityStopped();
    }
}
