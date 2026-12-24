package com.abdullah.islamicclocktv;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private final Handler handler = new Handler();
    private final Map<String, String[]> schedule = new HashMap<>();
    private LinearLayout root;
    private TextView clockView, dateView, nextPrayerView, countdownView, statusView;
    private LinearLayout prayerGrid;
    private String currentPage = "home";

    private static final String[] PRAYER_KEYS = {"fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"};
    private static final String[] PRAYER_NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        loadSchedule();
        showHome();
        handler.post(tick);
    }

    private void loadSchedule() {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(getAssets().open("aden_prayer_times_2026_12.csv"), "UTF-8"))) {
            String line; br.readLine();
            while ((line = br.readLine()) != null) {
                String[] p = line.trim().split(",");
                if (p.length == 7) schedule.put(p[0], new String[]{p[1],p[2],p[3],p[4],p[5],p[6]});
            }
        } catch (Exception ignored) { }
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (clockView != null && currentPage.equals("home")) {
                Date now = new Date();
                Calendar clock = Calendar.getInstance();
                String time = new SimpleDateFormat("hh:mm:ss", Locale.US).format(now);
                String period = clock.get(Calendar.AM_PM) == Calendar.AM ? "صباحاً" : "مساءً";
                clockView.setText(time + "  " + period);
                dateView.setText(new SimpleDateFormat("EEEE، d MMMM yyyy", new Locale("ar")).format(now) + "  |  عدن، اليمن");
                updateNextPrayer();
            }
            handler.postDelayed(this, 1000);
        }
    };

    private void showHome() {
        currentPage = "home";
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(34, 20, 34, 22); root.setBackgroundColor(0xFF0B1728);
        setContentView(root);

        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("الساعة الإسلامية", 25, 0xFFE7C982, true); brand.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        header.addView(brand, new LinearLayout.LayoutParams(0, 58, 1));
        TextView city = text("عدن • اليمن", 18, 0xFFD5DCE8, true); city.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
        header.addView(city, new LinearLayout.LayoutParams(-2, 58)); root.addView(header);

        dateView = text("", 17, 0xFFC5CEDB, false); dateView.setGravity(Gravity.CENTER); root.addView(dateView);
        clockView = text("--:--:--", 76, 0xFFF3DDA8, true); clockView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, 150); cp.topMargin = 2; root.addView(clockView, cp);

        TextView prayerTitle = text("مواقيت الصلاة", 23, 0xFFE7C982, true); prayerTitle.setGravity(Gravity.CENTER); root.addView(prayerTitle);
        prayerGrid = new LinearLayout(this); prayerGrid.setOrientation(LinearLayout.HORIZONTAL); prayerGrid.setGravity(Gravity.CENTER); 
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, 118); gp.topMargin = 12; gp.bottomMargin = 12; root.addView(prayerGrid, gp);
        buildPrayerCards();

        LinearLayout nextBox = panel(); nextBox.setOrientation(LinearLayout.VERTICAL); nextBox.setGravity(Gravity.CENTER);
        nextPrayerView = text("الصلاة القادمة: --", 23, 0xFFF3DDA8, true); nextPrayerView.setGravity(Gravity.CENTER);
        countdownView = text("--:--:--", 30, 0xFFFFFFFF, true); countdownView.setGravity(Gravity.CENTER);
        nextBox.addView(nextPrayerView); nextBox.addView(countdownView);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, 100); root.addView(nextBox, np);

        TextView verse = text("﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾", 22, 0xFFE7C982, true);
        verse.setGravity(Gravity.CENTER); LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, 65); vp.topMargin = 10; root.addView(verse, vp);

        LinearLayout nav = new LinearLayout(this); nav.setGravity(Gravity.CENTER); nav.setOrientation(LinearLayout.HORIZONTAL);
        Button morning = navButton("أذكار الصباح", () -> showAdhkar(true));
        Button evening = navButton("أذكار المساء", () -> showAdhkar(false));
        Button settings = navButton("الإعدادات", this::showSettings);
        nav.addView(morning); nav.addView(evening); nav.addView(settings);
        morning.post(morning::requestFocus);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, 66); bp.topMargin = 8; root.addView(nav, bp);

        statusView = text("المصدر: وزارة الأوقاف والإرشاد اليمنية • بيانات ديسمبر 2026 الأولية", 12, 0xFF9AA8BA, false);
        statusView.setGravity(Gravity.CENTER); root.addView(statusView);
        updateNextPrayer();
    }

    private void buildPrayerCards() {
        prayerGrid.removeAllViews();
        String[] today = schedule.get(todayKey());
        for (int i=0;i<PRAYER_NAMES.length;i++) {
            LinearLayout card = panel(); card.setOrientation(LinearLayout.VERTICAL); card.setGravity(Gravity.CENTER);
            TextView n = text(PRAYER_NAMES[i], 17, 0xFFD5DCE8, true); n.setGravity(Gravity.CENTER);
            String time = today == null ? "--:--" : formatTime(today[i]);
            TextView t = text(time, 25, 0xFFF3DDA8, true); t.setGravity(Gravity.CENTER);
            card.addView(n); card.addView(t);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.setMargins(5,0,5,0); prayerGrid.addView(card,p);
        }
    }

    private void updateNextPrayer() {
        if (nextPrayerView == null || countdownView == null) return;
        String[] today = schedule.get(todayKey());
        if (today == null) { nextPrayerView.setText("لا تتوفر بيانات موثقة لهذا اليوم"); countdownView.setText("--:--:--"); return; }
        Calendar now = Calendar.getInstance(); long nowMs = now.getTimeInMillis();
        int best = -1; long target = Long.MAX_VALUE;
        // الشروق ليس صلاة مفروضة، لذلك لا يظهر ضمن الصلاة القادمة.
        int[] actualPrayerIndexes = {0, 2, 3, 4, 5};
        for (int i : actualPrayerIndexes) {
            String[] hm = today[i].split(":");
            Calendar c = (Calendar) now.clone(); c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(hm[0])); c.set(Calendar.MINUTE, Integer.parseInt(hm[1])); c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0);
            if (c.getTimeInMillis() > nowMs && c.getTimeInMillis() < target) { target=c.getTimeInMillis(); best=i; }
        }
        if (best < 0) {
            Calendar tomorrow = (Calendar) now.clone();
            tomorrow.add(Calendar.DAY_OF_YEAR, 1);
            String tomorrowKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(tomorrow.getTime());
            String[] nextDay = schedule.get(tomorrowKey);
            if (nextDay == null) { nextPrayerView.setText("لا تتوفر بيانات موثقة لليوم التالي"); countdownView.setText("--:--:--"); return; }
            String[] hm = nextDay[0].split(":");
            tomorrow.set(Calendar.HOUR_OF_DAY, Integer.parseInt(hm[0]));
            tomorrow.set(Calendar.MINUTE, Integer.parseInt(hm[1]));
            tomorrow.set(Calendar.SECOND, 0); tomorrow.set(Calendar.MILLISECOND, 0);
            target = tomorrow.getTimeInMillis();
            nextPrayerView.setText("الصلاة القادمة: فجر الغد");
        } else {
            nextPrayerView.setText("الصلاة القادمة: " + PRAYER_NAMES[best]);
        }
        long left = Math.max(0, target-nowMs)/1000;
        countdownView.setText(String.format(Locale.US,"%02d:%02d:%02d",left/3600,(left%3600)/60,left%60));
    }

    private String todayKey() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    private String formatTime(String time) {
        try { String[] p=time.split(":"); int h=Integer.parseInt(p[0]); String ap=h>=12?"م":"ص"; h=h%12; if(h==0)h=12; return String.format(Locale.US,"%02d:%s %s",h,p[1],ap); }
        catch(Exception e){return time;}
    }

    private void showAdhkar(boolean morning) {
        currentPage = "adhkar"; basePage(morning ? "أذكار الصباح" : "أذكار المساء");
        String dayOpening = morning
                ? "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ. لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ..."
                : "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ. لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ...";
        String[] items = {
            "آية الكرسي – سورة البقرة، الآية 255\nاللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            "سورة الإخلاص – تُكرر ثلاث مرات\nقُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَهُ كُفُوًا أَحَدٌ",
            dayOpening,
            morning ? "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ."
                    : "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا."
        };
        for (String item: items) { TextView v=text(item,25,0xFFF2E6C9,true); v.setGravity(Gravity.CENTER); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(8,14,8,14); root.addView(v,p); root.addView(divider()); }
        Button back=navButton("العودة إلى الساعة",this::showHome); root.addView(back);
        back.post(back::requestFocus);
    }

    private void showSettings() {
        currentPage = "settings"; basePage("إعدادات الساعة الإسلامية");
        addInfo("المدينة", "عدن – اليمن");
        addInfo("مرجع المواقيت", "وزارة الأوقاف والإرشاد اليمنية");
        addInfo("مصدر الجدول", "https://www.yemenawqaf.org/prayer-times");
        addInfo("الأذان", "أذان المسجد الحرام – ملف صوتي مرخّص مطلوب لإضافته قبل تفعيل التشغيل");
        addInfo("حالة البيانات", "النسخة الأولية تحتوي على جدول ديسمبر 2026 فقط. يلزم ربط تحديث شهري موثوق قبل الاستخدام الدائم.");
        Button back=navButton("العودة إلى الساعة",this::showHome); root.addView(back);
        back.post(back::requestFocus);
    }

    private void basePage(String title) {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(40,30,40,30); root.setBackgroundColor(0xFF0B1728); setContentView(root);
        TextView h=text(title,32,0xFFE7C982,true); h.setGravity(Gravity.CENTER); root.addView(h,new LinearLayout.LayoutParams(-1,80));
    }
    private void addInfo(String label,String value) {
        LinearLayout p=panel(); p.setOrientation(LinearLayout.VERTICAL); p.setPadding(18,14,18,14);
        TextView a=text(label,18,0xFFE7C982,true); TextView b=text(value,20,0xFFFFFFFF,false); p.addView(a); p.addView(b);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,8,0,8); root.addView(p,lp);
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView v=new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); v.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT); v.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL)); v.setTextDirection(View.TEXT_DIRECTION_RTL); return v;
    }
    private LinearLayout panel() {
        LinearLayout l=new LinearLayout(this); GradientDrawable d=new GradientDrawable(); d.setColor(0xFF1B2B43); d.setCornerRadius(18); d.setStroke(1,0xFF40516A); l.setBackground(d); l.setPadding(10,8,10,8); return l;
    }
    private View divider() { View v=new View(this); v.setBackgroundColor(0xFF34445C); v.setLayoutParams(new LinearLayout.LayoutParams(-1,1)); return v; }
    private Button navButton(String label,Runnable action) {
        Button b=new Button(this); b.setText(label); b.setTextSize(17); b.setTextColor(0xFF102039); b.setAllCaps(false); b.setFocusable(true); b.setOnClickListener(v->action.run());
        GradientDrawable d=new GradientDrawable(); d.setColor(0xFFE7C982); d.setCornerRadius(14); b.setBackground(d);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,58,1); p.setMargins(8,0,8,0); b.setLayoutParams(p); return b;
    }
    @Override public void onBackPressed() {
        if (!"home".equals(currentPage)) {
            showHome();
        } else {
            super.onBackPressed();
        }
    }

    @Override protected void onDestroy() { handler.removeCallbacks(tick); super.onDestroy(); }
}
