package com.jhony.japanese;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {

    private static final String[] KANA_LIST = {
        // 46 Hiragana
        "あ","い","う","え","お","か","き","く","け","こ",
        "さ","し","す","せ","そ","た","ち","つ","て","と",
        "な","に","ぬ","ね","の","は","ひ","ふ","へ","ほ",
        "ま","み","む","め","も","や","ゆ","よ",
        "ら","り","る","れ","ろ","わ","を","ん",
        // 46 Katakana
        "ア","イ","ウ","エ","オ","カ","キ","ク","ケ","コ",
        "サ","シ","ス","セ","ソ","タ","チ","ツ","テ","ト",
        "ナ","ニ","ヌ","ネ","ノ","ハ","ヒ","フ","ヘ","ホ",
        "マ","ミ","ム","メ","モ","ヤ","ユ","ヨ",
        "ラ","リ","ル","レ","ロ","ワ","ヲ","ン",
        // 40 JLPT N5 Kanji
        "一","二","三","四","五","六","七","八","九","十",
        "百","千","万","上","下","左","右","中","大","小",
        "月","火","水","木","金","土","日","年","時","分",
        "今","前","後","男","女","人","子","学","校","生"
    };

    private static final String[] ROMAJI_LIST = {
        // Hiragana
        "a","i","u","e","o","ka","ki","ku","ke","ko",
        "sa","shi","su","se","so","ta","chi","tsu","te","to",
        "na","ni","nu","ne","no","ha","hi","fu","he","ho",
        "ma","mi","mu","me","mo","ya","yu","yo",
        "ra","ri","ru","re","ro","wa","wo","n",
        // Katakana
        "a","i","u","e","o","ka","ki","ku","ke","ko",
        "sa","shi","su","se","so","ta","chi","tsu","te","to",
        "na","ni","nu","ne","no","ha","hi","fu","he","ho",
        "ma","mi","mu","me","mo","ya","yu","yo",
        "ra","ri","ru","re","ro","wa","wo","n",
        // N5 Kanji
        "ichi (1)","ni (2)","san (3)","yon (4)","go (5)","roku (6)","nana (7)","hachi (8)","kyuu (9)","juu (10)",
        "hyaku (100)","sen (1000)","man (10000)","ue (up)","shita (down)","hidari (left)","migi (right)","naka (in)","dai (big)","shou (small)",
        "tsuki (moon)","hi (fire)","mizu (water)","ki (tree)","kane (gold)","tsuchi (earth)","hi (sun)","toshi (year)","ji (hour)","fun (min)",
        "ima (now)","mae (front)","ato (back)","otoko (man)","onna (woman)","hito (person)","ko (child)","gaku (study)","kou (school)","sei (life)"
    };

    private static class SentenceEntry {
        final String japanese, romaji, english;
        SentenceEntry(String jp, String rm, String en) {
            this.japanese = jp; this.romaji = rm; this.english = en;
        }
    }

    private static final SentenceEntry[] SENTENCE_BANK = new SentenceEntry[] {
        new SentenceEntry("あい", "ai", "love"),
        new SentenceEntry("いえ", "ie", "house"),
        new SentenceEntry("うえ", "ue", "up / above"),
        new SentenceEntry("あおい", "aoi", "blue"),
        new SentenceEntry("いう", "iu", "to say"),
        new SentenceEntry("あう", "au", "to meet"),
        new SentenceEntry("あかい", "akai", "red"),
        new SentenceEntry("えき", "eki", "station"),
        new SentenceEntry("かお", "kao", "face"),
        new SentenceEntry("いく", "iku", "to go"),
        new SentenceEntry("きく", "kiku", "to listen"),
        new SentenceEntry("ここ", "koko", "here"),
        new SentenceEntry("あさ", "asa", "morning"),
        new SentenceEntry("いす", "isu", "chair"),
        new SentenceEntry("すし", "sushi", "sushi"),
        new SentenceEntry("うし", "ushi", "cow"),
        new SentenceEntry("すき", "suki", "like"),
        new SentenceEntry("うた", "uta", "song"),
        new SentenceEntry("くつ", "kutsu", "shoes"),
        new SentenceEntry("つき", "tsuki", "moon"),
        new SentenceEntry("いぬ", "inu", "dog"),
        new SentenceEntry("ねこ", "neko", "cat"),
        new SentenceEntry("なつ", "natsu", "summer"),
        new SentenceEntry("なに", "nani", "what"),
        new SentenceEntry("はな", "hana", "flower"),
        new SentenceEntry("ひと", "hito", "person"),
        new SentenceEntry("おはよう", "ohayou", "good morning"),
        new SentenceEntry("こんにちは", "konnichiwa", "hi / hello"),
        new SentenceEntry("あめ", "ame", "rain"),
        new SentenceEntry("うみ", "umi", "sea"),
        new SentenceEntry("やま", "yama", "mountain"),
        new SentenceEntry("ゆき", "yuki", "snow"),
        new SentenceEntry("そら", "sora", "sky"),
        new SentenceEntry("さくら", "sakura", "cherry blossom"),
        new SentenceEntry("ありがとう", "arigatou", "thank you"),
        new SentenceEntry("わたし", "watashi", "I / me"),
        new SentenceEntry("こんにちは、わたしは ヴィプラブ です", "konnichiwa, watashi wa Vipurabu desu", "Hi, I am Viplav"),
        new SentenceEntry("アイス", "aisu", "ice cream"),
        new SentenceEntry("カメラ", "kamera", "camera"),
        new SentenceEntry("カレー", "karee", "curry"),
        new SentenceEntry("コーヒー", "koohii", "coffee"),
        new SentenceEntry("タクシー", "takushii", "taxi"),
        new SentenceEntry("ホテル", "hoteru", "hotel"),
        new SentenceEntry("インド", "indo", "India"),
        new SentenceEntry("学生", "gakusei", "student"),
        new SentenceEntry("学校", "gakkou", "school"),
        new SentenceEntry("今日", "kyou", "today"),
        new SentenceEntry("水", "mizu", "water"),
        new SentenceEntry("月", "tsuki", "moon / month"),
        new SentenceEntry("日", "hi / nichi", "sun / day")
    };

    private static final long TEN_MINUTES_MS = 10L * 60L * 1000L;

    private int currentIndex = 0;
    private TracingView tracingView;
    private TextView tvKanaTitle;
    private TextView tvScoreBadge;

    private TextToSpeech tts;
    private boolean ttsReady = false;

    private final Set<Character> tracedThisWindow = new HashSet<Character>();
    private final Handler sessionHandler = new Handler();
    private final Random random = new Random();

    private final Runnable tenMinuteTask = new Runnable() {
        @Override
        public void run() {
            showGeneratedSentence();
            sessionHandler.postDelayed(this, TEN_MINUTES_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tracingView = (TracingView) findViewById(R.id.tracingView);
        tvKanaTitle = (TextView) findViewById(R.id.tvKanaTitle);
        tvScoreBadge = (TextView) findViewById(R.id.tvScoreBadge);

        Button btnPrev = (Button) findViewById(R.id.btnPrev);
        Button btnNext = (Button) findViewById(R.id.btnNext);
        Button btnReplay = (Button) findViewById(R.id.btnReplay);
        Button btnClear = (Button) findViewById(R.id.btnClear);

        tts = new TextToSpeech(this, this);
        sessionHandler.postDelayed(tenMinuteTask, TEN_MINUTES_MS);

        Toast.makeText(this, "Loaded strokes: " + tracingView.getLoadedStrokeCount(), Toast.LENGTH_SHORT).show();

        tracingView.setOnStrokeEvaluatedListener(new TracingView.OnStrokeEvaluatedListener() {
            @Override
            public void onStrokeProgress(final int currentStroke, final int totalStrokes, final boolean lastStrokeCorrect) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!lastStrokeCorrect) {
                            tvScoreBadge.setText(String.format("Stroke %d/%d: Retry", currentStroke, totalStrokes));
                            tvScoreBadge.setBackgroundColor(Color.parseColor("#FFE0B2"));
                            tvScoreBadge.setTextColor(Color.parseColor("#E65100"));
                        } else if (currentStroke < totalStrokes) {
                            tvScoreBadge.setText(String.format("Stroke %d/%d OK", currentStroke, totalStrokes));
                            tvScoreBadge.setBackgroundColor(Color.parseColor("#E3F2FD"));
                            tvScoreBadge.setTextColor(Color.parseColor("#0D47A1"));
                        }
                    }
                });
            }

            @Override
            public void onEvaluationComplete(final int score, final boolean passed) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        tvScoreBadge.setText(String.format("Score: %d%%", score));
                        if (passed) {
                            recordTraced(KANA_LIST[currentIndex]);
                            tvScoreBadge.setBackgroundColor(Color.parseColor("#C8E6C9"));
                            tvScoreBadge.setTextColor(Color.parseColor("#1B5E20"));
                            Toast.makeText(MainActivity.this, "Great job! (合格)", Toast.LENGTH_SHORT).show();
                            speakText(KANA_LIST[currentIndex]);
                        } else {
                            tvScoreBadge.setBackgroundColor(Color.parseColor("#FFCDD2"));
                            tvScoreBadge.setTextColor(Color.parseColor("#B71C1C"));
                        }
                    }
                });
            }
        });

        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentIndex > 0) {
                    currentIndex--;
                    updateKana();
                }
            }
        });

        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentIndex < KANA_LIST.length - 1) {
                    currentIndex++;
                    updateKana();
                }
            }
        });

        btnReplay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tracingView.playStrokes();
            }
        });

        // Long-press Replay to speak the current character aloud
        btnReplay.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                speakText(KANA_LIST[currentIndex]);
                return true;
            }
        });

        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tracingView.clearWriting();
                resetScoreBadge();
            }
        });

        // Long-press Clear to toggle Blind/Quiz Mode (hide/show guide)
        btnClear.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                boolean next = !tracingView.isGuideVisible();
                tracingView.setGuideVisible(next);
                Toast.makeText(MainActivity.this, next ? "Guide Shown" : "Blind Quiz Mode", Toast.LENGTH_SHORT).show();
                return true;
            }
        });

        updateKana();
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && tts != null) {
            int res = tts.setLanguage(Locale.JAPANESE);
            ttsReady = (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED);
            if (ttsReady) tts.setSpeechRate(0.9f);
        }
    }

    private void speakText(String text) {
        if (text == null || text.trim().isEmpty()) return;
        if (ttsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
        } else {
            try {
                Intent install = new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
                startActivity(install);
            } catch (Exception ignored) {
                Toast.makeText(this, "Japanese TTS voice not available.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void recordTraced(String ch) {
        if (ch == null) return;
        for (int i = 0; i < ch.length(); i++) {
            tracedThisWindow.add(ch.charAt(i));
        }
    }

    private void showGeneratedSentence() {
        List<SentenceEntry> matches = new ArrayList<SentenceEntry>();
        for (SentenceEntry entry : SENTENCE_BANK) {
            if (canForm(entry.japanese)) matches.add(entry);
        }
        if (!matches.isEmpty()) {
            SentenceEntry pick = matches.get(random.nextInt(matches.size()));
            Toast.makeText(this, pick.japanese + " (" + pick.romaji + ") — " + pick.english, Toast.LENGTH_LONG).show();
            speakText(pick.japanese);
            tracedThisWindow.clear();
        }
    }

    private boolean canForm(String phrase) {
        boolean hasChar = false;
        for (int i = 0; i < phrase.length(); i++) {
            char c = phrase.charAt(i);
            if (c == ' ' || c == ' ' || c == '、' || c == '。' || c == 'ー') continue;
            hasChar = true;
            if (!tracedThisWindow.contains(c)) return false;
        }
        return hasChar;
    }

    private void updateKana() {
        tvKanaTitle.setText(String.format("%s (%s)", KANA_LIST[currentIndex], ROMAJI_LIST[currentIndex]));
        resetScoreBadge();
        tracingView.setKana(KANA_LIST[currentIndex], currentIndex);
    }

    private void resetScoreBadge() {
        tvScoreBadge.setText("Score: --");
        tvScoreBadge.setBackgroundColor(Color.parseColor("#E0E0E0"));
        tvScoreBadge.setTextColor(Color.parseColor("#424242"));
    }

    @Override
    protected void onDestroy() {
        sessionHandler.removeCallbacks(tenMinuteTask);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        super.onDestroy();
    }
}
