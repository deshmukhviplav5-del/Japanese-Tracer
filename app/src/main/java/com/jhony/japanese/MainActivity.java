package com.example.japanesetracer;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    private static final String[] CHARS = {
        // 46 Hiragana (0 - 45)
        "あ","い","う","え","お","か","き","く","け","こ",
        "さ","し","す","せ","そ","た","ち","つ","て","と",
        "な","に","ぬ","ね","の","は","ひ","ふ","へ","ほ",
        "ま","み","む","め","も","や","ゆ","よ","ら","り",
        "る","れ","ろ","わ","を","ん",
        // 46 Katakana (46 - 91)
        "ア","イ","ウ","エ","オ","カ","キ","ク","ケ","コ",
        "サ","シ","ス","セ","ソ","タ","チ","ツ","テ","ト",
        "ナ","ニ","ヌ","ネ","ノ","ハ","ヒ","フ","ヘ","ホ",
        "マ","ミ","ム","メ","モ","ヤ","ユ","ヨ","ラ","リ",
        "ル","レ","ロ","ワ","ヲ","ン",
        // 40 JLPT N5 Kanji (92 - 131)
        "一","二","三","四","五","六","七","八","九","十",
        "百","千","万","円","日","月","火","水","木","金",
        "土","年","時","分","今","先","生","学","校","人",
        "子","女","男","大","小","中","上","下","左","右"
    };

    private static final String[] ROMAJI = {
        "a","i","u","e","o","ka","ki","ku","ke","ko",
        "sa","shi","su","se","so","ta","chi","tsu","te","to",
        "na","ni","nu","ne","no","ha","hi","fu","he","ho",
        "ma","mi","mu","me","mo","ya","yu","yo","ra","ri",
        "ru","re","ro","wa","wo","n",
        "a","i","u","e","o","ka","ki","ku","ke","ko",
        "sa","shi","su","se","so","ta","chi","tsu","te","to",
        "na","ni","nu","ne","no","ha","hi","fu","he","ho",
        "ma","mi","mu","me","mo","ya","yu","yo","ra","ri",
        "ru","re","ro","wa","wo","n",
        "ichi","ni","san","yon","go","roku","nana","hachi","kyuu","juu",
        "hyaku","sen","man","en","nichi","getsu","ka","sui","moku","kin",
        "do","nen","ji","fun","ima","saki","sei","gaku","kou","hito",
        "ko","onna","otoko","dai","shou","chuu","ue","shita","hidari","migi"
    };

    private static final int[] MODE_START_INDEX = { 0, 46, 92 };
    private static final String[] MODE_NAMES = { "Hiragana", "Katakana", "Kanji" };

    private final Map<Integer, List<float[][]>> strokeMap = new HashMap<Integer, List<float[][]>>();
    private int currentIndex = 0;
    private int currentMode = 0;

    private Button btnMode;
    private TextView tvChar;
    private TextView tvScore;
    private TracingView tracingView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnMode = (Button) findViewById(R.id.btnMode);
        tvChar = (TextView) findViewById(R.id.tvChar);
        tvScore = (TextView) findViewById(R.id.tvScore);
        tracingView = (TracingView) findViewById(R.id.tracingView);

        Button btnPrev = (Button) findViewById(R.id.btnPrev);
        Button btnNext = (Button) findViewById(R.id.btnNext);
        Button btnClear = (Button) findViewById(R.id.btnClear);

        loadStrokesBin();

        tracingView.setOnStrokeListener(new TracingView.OnStrokeListener() {
            @Override
            public void onScoreChanged(int score) {
                tvScore.setText(score < 0 ? "Score: --" : "Score: " + score + "%");
            }

            @Override
            public void onCompleted() {
                // Ready for next character
            }
        });

        btnMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentMode = (currentMode + 1) % MODE_NAMES.length;
                currentIndex = MODE_START_INDEX[currentMode];
                updateDisplay();
            }
        });

        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentIndex = (currentIndex - 1 + CHARS.length) % CHARS.length;
                updateDisplay();
            }
        });

        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentIndex = (currentIndex + 1) % CHARS.length;
                updateDisplay();
            }
        });

        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tracingView.clear();
            }
        });

        updateDisplay();
    }

    private void updateDisplay() {
        if (currentIndex < 46) currentMode = 0;
        else if (currentIndex < 92) currentMode = 1;
        else currentMode = 2;

        btnMode.setText(MODE_NAMES[currentMode]);
        String ch = CHARS[currentIndex];
        tvChar.setText(ch + " (" + ROMAJI[currentIndex] + ")");

        int codepoint = ch.codePointAt(0);
        tracingView.setCharacter(ch, strokeMap.get(codepoint));
    }

    private void loadStrokesBin() {
        try {
            InputStream is = getAssets().open("strokes.bin");
            DataInputStream dis = new DataInputStream(is);
            int charCount = dis.readInt();
            for (int i = 0; i < charCount; i++) {
                int codepoint = dis.readInt();
                int strokeCount = dis.readUnsignedShort();
                List<float[][]> strokes = new ArrayList<float[][]>(strokeCount);
                for (int s = 0; s < strokeCount; s++) {
                    int ptCount = dis.readUnsignedShort();
                    float[][] pts = new float[ptCount][2];
                    for (int p = 0; p < ptCount; p++) {
                        pts[p][0] = dis.readFloat();
                        pts[p][1] = dis.readFloat();
                    }
                    strokes.add(pts);
                }
                strokeMap.put(codepoint, strokes);
            }
            dis.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
