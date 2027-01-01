package com.molido.eamanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.molido.eamanager.SessionLog;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.TimeZone;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class MainActivity extends Activity {
    // Design 10 (iOS-like): grouped light background, white inset cards, iOS blue accent
    static final int BG = -855305;        // #F2F2F7 systemGroupedBackground
    static final int GLASS = -1;          // #FFFFFF card
    static final int GOLD = -16745729;    // #007AFF iOS blue (accent)
    static final int GOLD2 = -10827526;   // #5AC8FA
    static final int GREEN = -13318311;   // #34C759
    static final int LINE = -1710614;     // #E5E5EA separator
    static final int MUT = -7434605;      // #8E8E93 secondary label
    static final int PANEL = -1;          // #FFFFFF
    static final int PANEL2 = -855305;    // #F2F2F7 inset fill
    static final int RED = -50384;        // #FF3B30
    static final int TEAL = -13586233;    // #30B0C7
    static final int TXT = -14935010;     // #1C1C1E label
    static final int VIOLET = -5287202;   // #AF52DE
    static final int SEGTRACK = -1842200; // #E3E3E8 segmented track
    static final List<Double> priceHist = new ArrayList();
    LinearLayout content;
    LinearLayout navHolder;
    ScrollView scroll;
    SharedPreferences sp;
    LinearLayout topHolder;
    String tab = "home";
    int selAcct = 0;
    boolean animateNext = true;
    int animIdx = 0;
    JSONObject live = null;
    String liveError = null;
    long liveAt = 0;
    JSONObject intel = null;
    String intelError = null;
    long intelAt = 0;
    String updName = null;
    int updCode = 0;
    long updCheckedAt = 0;
    Handler handler = new Handler(Looper.getMainLooper());
    boolean pendingInstallAfterPermission = false;
    boolean foreground = false;
    long nextRefreshAt = 0;
    boolean fetching = false;
    long fetchingSince = 0;
    long lastSessionLogAt = 0;
    boolean fetchingFast = false;
    long fetchingFastSince = 0;
    long fastBackoffUntil = 0;
    int fastFails = 0;
    boolean fetchingIntel = false;
    String goodBase = null;
    long lastRttMs = -1;
    long lastFullAt = 0;
    long fastAt = 0;
    double fastBid = 0.0d;
    double fastFloat = 0.0d;
    boolean fastHasFloat = false;
    TextView refreshLine = null;
    View refreshBarFill = null;
    String manualAcct = "robo";
    String tradePin = null;
    long tradePinAt = 0;
    TextView manualLive = null;
    TextView manualPosLine = null;
    TextView manualMsg = null;
    EditText manualVol = null;
    EditText manualSl = null;
    EditText manualTp = null;
    Runnable poller = new Runnable() { // from class: com.molido.eamanager.MainActivity.1
        @Override // java.lang.Runnable
        public void run() {
            if (MainActivity.this.foreground) {
                if (MainActivity.this.fetching && System.currentTimeMillis() - MainActivity.this.fetchingSince > 6000) {
                    MainActivity.this.fetching = false;
                }
                if (MainActivity.this.fetchingFast && System.currentTimeMillis() - MainActivity.this.fetchingFastSince > 4000) {
                    MainActivity.this.fetchingFast = false;
                }
                MainActivity.this.fetchLiveFast();
                if (System.currentTimeMillis() - MainActivity.this.lastFullAt >= 2000) {
                    MainActivity.this.lastFullAt = System.currentTimeMillis();
                    MainActivity.this.fetchLive();
                }
                if ((MainActivity.this.tab.equals("market") || MainActivity.this.tab.equals("check") || MainActivity.this.tab.equals("home")) && System.currentTimeMillis() - MainActivity.this.intelAt > 60000) {
                    MainActivity.this.fetchIntel();
                }
                MainActivity.this.nextRefreshAt = System.currentTimeMillis() + 100;
                MainActivity.this.handler.postDelayed(this, 100L);
            }
        }
    };
    Runnable ticker = new Runnable() { // from class: com.molido.eamanager.MainActivity.2
        @Override // java.lang.Runnable
        public void run() {
            if (MainActivity.this.foreground) {
                MainActivity.this.updateRefreshLine();
                MainActivity.this.updateManualLive();
                MainActivity.this.handler.postDelayed(this, 250L);
            }
        }
    };

    void startPolling() {
        this.handler.removeCallbacks(this.poller);
        this.handler.removeCallbacks(this.ticker);
        this.nextRefreshAt = System.currentTimeMillis() + 100;
        this.handler.post(this.poller);
        this.handler.post(this.ticker);
    }

    void refreshNow() {
        if (this.foreground) {
            this.handler.removeCallbacks(this.poller);
            this.nextRefreshAt = System.currentTimeMillis() + 100;
            this.handler.post(this.poller);
        }
    }

    String tehranHms(long j) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);
        simpleDateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));
        return simpleDateFormat.format(new Date(j));
    }

    void updateRefreshLine() {
        String str;
        JSONArray jSONArrayOptJSONArray;
        if (this.refreshLine == null) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        long j = this.liveAt;
        if (j > 0) {
            long j2 = (jCurrentTimeMillis - j) / 1000;
        }
        JSONObject jSONObject = this.live;
        long j3 = -1;
        if (jSONObject != null && (jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts")) != null) {
            long j4 = -1;
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null && !jSONObjectOptJSONObject.has("error")) {
                    String strOptString = jSONObjectOptJSONObject.optString("label", "");
                    if (strOptString.equals("RoboForex") || strOptString.equals("FTMO")) {
                        long jOptLong = jSONObjectOptJSONObject.optLong("live_age_sec", -1L);
                        long jOptLong2 = jSONObjectOptJSONObject.optLong("file_age_sec", -1L);
                        if (jOptLong < 0) {
                            jOptLong = jOptLong2;
                        }
                        if (jOptLong >= 0 && (j4 < 0 || jOptLong < j4)) {
                            j4 = jOptLong;
                        }
                    }
                }
            }
            j3 = j4;
        }
        Math.max(0L, ((this.nextRefreshAt - jCurrentTimeMillis) + 999) / 1000);
        long j5 = this.liveAt;
        boolean z = j5 > 0 && (jCurrentTimeMillis - j5 > 5000 || j3 > 7);
        boolean z2 = j5 > 0 && !z && (jCurrentTimeMillis - j5 > 2500 || j3 > 3);
        if (j5 > 0) {
            str = (z ? "قطع  " : z2 ? "در حال اتصال  " : "زنده  ") + (this.fastBid > 0.0d ? String.format(Locale.US, "XAUUSD %.2f", Double.valueOf(this.fastBid)) : "") + (this.fastHasFloat ? String.format(Locale.US, "  شناور %+.2f$", Double.valueOf(this.fastFloat)) : "");
        } else {
            str = "در حال اتصال…";
        }
        String str2 = this.liveError;
        if (str2 != null && this.liveAt > 0) {
            str = str + "  خطای آخرین تلاش: " + str2;
        }
        this.refreshLine.setText(str);
        this.refreshLine.setTextColor(z ? RED : z2 ? GOLD : GREEN);
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) throws NumberFormatException {
        super.onCreate(bundle);
        this.sp = getSharedPreferences("ea_manager", 0);
        this.tab = (getIntent() == null || !getIntent().getBooleanExtra("open_nightly", false)) ? this.sp.getString("tab", "home") : "home";
        this.selAcct = this.sp.getInt("sel_acct", 0);
        this.manualAcct = this.sp.getString("manual_acct", "robo");
        int i = this.selAcct;
        if (i == 3) {
            this.selAcct = 1;
        } else if (i != 1) {
            this.selAcct = 0;
        }
        getWindow().setStatusBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.addView(new AuroraView(), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setLayoutDirection(1);
        LinearLayout linearLayout2 = new LinearLayout(this);
        this.topHolder = linearLayout2;
        linearLayout2.setOrientation(1);
        linearLayout.addView(this.topHolder);
        ScrollView scrollView = new ScrollView(this);
        this.scroll = scrollView;
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout3 = new LinearLayout(this);
        this.content = linearLayout3;
        linearLayout3.setOrientation(1);
        this.content.setPadding(dp(12), dp(4), dp(12), dp(12));
        this.scroll.addView(this.content);
        linearLayout.addView(this.scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayout4 = new LinearLayout(this);
        this.navHolder = linearLayout4;
        linearLayout4.setOrientation(1);
        this.navHolder.setPadding(dp(12), dp(2), dp(12), dp(8));
        linearLayout.addView(this.navHolder);
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
        lambda$checkUpdate$10();
        checkUpdate(false);
        AlertEngine.ensureScheduled(this);
        if (AlertEngine.enabled(this)) {
            if (!this.sp.getBoolean("alert_perm_asked", false)) {
                this.sp.edit().putBoolean("alert_perm_asked", true).apply();
                requestNotificationPermission();
            }
            AlertEngine.checkAsync(this);
        }
    }

    void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && !AlertEngine.notificationsAllowed(this)) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7002);
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) throws NumberFormatException {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i != 7002 || !this.tab.equals("rules")) {
            return;
        }
        lambda$checkUpdate$10();
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) throws NumberFormatException {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent == null || !intent.getBooleanExtra("open_nightly", false)) {
            return;
        }
        this.tab = "home";
        this.animateNext = true;
        lambda$checkUpdate$10();
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        this.foreground = true;
        startPolling();
        if (System.currentTimeMillis() - this.updCheckedAt > 600000) {
            checkUpdate(false);
        }
        if (this.pendingInstallAfterPermission) {
            this.pendingInstallAfterPermission = false;
            if (!getPackageManager().canRequestPackageInstalls()) {
                showUpdateError("اجازه نصب از این اپ داده نشد؛ آپدیت دانلود شده و از تب قوانین با دکمه «نصب آپدیت دانلودشده» قابل نصب است.");
            } else {
                lambda$downloadUpdate$16();
            }
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        this.foreground = false;
        this.handler.removeCallbacks(this.poller);
        this.handler.removeCallbacks(this.ticker);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.foreground = false;
        this.handler.removeCallbacks(this.poller);
        this.handler.removeCallbacks(this.ticker);
        super.onDestroy();
    }

    int dp(int i) {
        return Math.max(1, (int) (i * 0.82f * getResources().getDisplayMetrics().density));
    }

    String httpGet(String str) throws Exception {
        String str2 = this.goodBase;
        if (str2 == null) {
            str2 = "https://152.228.145.31";
        }
        String str3 = str2.equals("https://152.228.145.31") ? "http://152.228.145.31:18741" : "https://152.228.145.31";
        try {
            String strHttpGetBase = httpGetBase(str2, str);
            this.goodBase = str2;
            return strHttpGetBase;
        } catch (Exception e) {
            String strHttpGetBase2 = httpGetBase(str3, str);
            this.goodBase = str3;
            return strHttpGetBase2;
        }
    }

    String httpGetBase(String str, String str2) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str + str2).openConnection();
        boolean zEquals = str2.equals("/live");
        httpURLConnection.setConnectTimeout(zEquals ? 1500 : 3000);
        httpURLConnection.setReadTimeout(zEquals ? 1500 : 4000);
        httpURLConnection.setRequestProperty("Authorization", "Bearer a72YRtT5sKLjdNHweqS4Kk5qG5BI0P2MjqVjm9Qlvk");
        httpURLConnection.setRequestProperty("Connection", "keep-alive");
        int responseCode = httpURLConnection.getResponseCode();
        InputStream inputStream = responseCode == 200 ? httpURLConnection.getInputStream() : httpURLConnection.getErrorStream();
        StringBuilder sb = new StringBuilder();
        byte[] bArr = new byte[8192];
        if (inputStream != null) {
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                sb.append(new String(bArr, 0, i, "UTF-8"));
            }
            inputStream.close();
        }
        if (responseCode != 200) {
            throw new Exception(responseCode == 429 ? "سرور موقتاً شلوغ است" : "HTTP " + responseCode);
        }
        return sb.toString();
    }

    void fetchLive() {
        if (this.fetching) {
            return;
        }
        this.fetching = true;
        this.fetchingSince = System.currentTimeMillis();
        new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$fetchLive$2();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code restructure failed: missing block: B:14:0x0043, code lost:
    
        com.molido.eamanager.IranTime.updateFrom(r4);
        r3 = r4.optDouble("bid", 0.0d);
     */
    /* JADX WARN: Code restructure failed: missing block: B:15:0x0050, code lost:
    
        if (r3 <= 0.0d) goto L32;
     */
    /* JADX WARN: Code restructure failed: missing block: B:16:0x0052, code lost:
    
        r1 = com.molido.eamanager.MainActivity.priceHist;
     */
    /* JADX WARN: Code restructure failed: missing block: B:17:0x0054, code lost:
    
        monitor-enter(r1);
     */
    /* JADX WARN: Code restructure failed: missing block: B:19:0x0059, code lost:
    
        if (r1.isEmpty() != false) goto L22;
     */
    /* JADX WARN: Code restructure failed: missing block: B:21:0x0077, code lost:
    
        if (java.lang.Math.abs(r1.get(r1.size() - 1).doubleValue() - r3) <= 1.0E-9d) goto L26;
     */
    /* JADX WARN: Code restructure failed: missing block: B:22:0x0079, code lost:
    
        r1.add(java.lang.Double.valueOf(r3));
     */
    /* JADX WARN: Code restructure failed: missing block: B:23:0x0080, code lost:
    
        r3 = com.molido.eamanager.MainActivity.priceHist;
     */
    /* JADX WARN: Code restructure failed: missing block: B:24:0x0088, code lost:
    
        if (r3.size() <= 360) goto L44;
     */
    /* JADX WARN: Code restructure failed: missing block: B:25:0x008a, code lost:
    
        r3.remove(0);
     */
    /* JADX WARN: Code restructure failed: missing block: B:26:0x008e, code lost:
    
        monitor-exit(r1);
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
public /* synthetic */ void lambda$fetchLive$2() {
        try {
            final JSONObject status = new JSONObject(httpGet("/status"));
            if (System.currentTimeMillis() - this.lastSessionLogAt > 15000) {
                this.lastSessionLogAt = System.currentTimeMillis();
                SessionLog.recordFromStatus(getApplicationContext(), status);
            }
            JSONArray accounts = status.optJSONArray("accounts");
            if (accounts != null) {
                for (int i = 0; i < accounts.length(); i++) {
                    JSONObject account = accounts.optJSONObject(i);
                    if (account == null || account.has("error")) {
                        continue;
                    }
                    IranTime.updateFrom(account);
                    double bid = account.optDouble("bid", 0.0d);
                    if (bid > 0.0d) {
                        synchronized (priceHist) {
                            if (priceHist.isEmpty() || Math.abs(priceHist.get(priceHist.size() - 1).doubleValue() - bid) > 1.0E-9d) {
                                priceHist.add(Double.valueOf(bid));
                            }
                            while (priceHist.size() > 360) {
                                priceHist.remove(0);
                            }
                        }
                    }
                    break;
                }
            }
            runOnUiThread(new Runnable() {
                @Override
                public final void run() {
                    try { MainActivity.this.lambda$fetchLive$0(status); } catch (Exception e) { }
                }
            });
        } catch (final Exception e) {
            runOnUiThread(new Runnable() {
                @Override
                public final void run() {
                    try { MainActivity.this.lambda$fetchLive$1(e); } catch (Exception e2) { }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchLive$0(JSONObject jSONObject) throws NumberFormatException {
        this.fetching = false;
        this.live = jSONObject;
        this.liveError = null;
        this.liveAt = System.currentTimeMillis();
        if (this.tab.equals("home") || this.tab.equals("check") || this.tab.equals("market")) {
            lambda$checkUpdate$10();
        } else {
            updateRefreshLine();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchLive$1(Exception exc) throws NumberFormatException {
        this.fetching = false;
        if (System.currentTimeMillis() - this.fastAt > 5000) {
            this.liveError = exc.getMessage();
        }
        if (this.tab.equals("home") || this.tab.equals("check") || this.tab.equals("market")) {
            lambda$checkUpdate$10();
        } else {
            updateRefreshLine();
        }
    }

    void fetchLiveFast() {
        if (this.fetchingFast || System.currentTimeMillis() < this.fastBackoffUntil) {
            return;
        }
        this.fetchingFast = true;
        this.fetchingFastSince = System.currentTimeMillis();
        new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda35
            @Override // java.lang.Runnable
            public final void run() {
                try { MainActivity.this.lambda$fetchLiveFast$5(); } catch (Exception e) { }
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchLiveFast$5() throws JSONException {
        final boolean z;
        final double d;
        double d2;
        String str;
        String str2;
        String str3;
        JSONArray jSONArray;
        double d3;
        boolean z2;
        String str4;
        String str5;
        JSONArray jSONArray2;
        String str6 = "label";
        String str7 = "accounts";
        String str8 = "floating_pl";
        long jCurrentTimeMillis = System.currentTimeMillis();
        try {
            JSONObject jSONObject = new JSONObject(httpGet("/live"));
            final long jCurrentTimeMillis2 = System.currentTimeMillis() - jCurrentTimeMillis;
            JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts");
            if (jSONArrayOptJSONArray != null) {
                boolean z3 = false;
                int i = 0;
                double dOptDouble = 0.0d;
                double dOptDouble2 = 0.0d;
                while (i < jSONArrayOptJSONArray.length()) {
                    JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                    if (jSONObjectOptJSONObject == null || jSONObjectOptJSONObject.has("error")) {
                        str = str6;
                        str2 = str7;
                        str3 = str8;
                        jSONArray = jSONArrayOptJSONArray;
                        double d4 = dOptDouble;
                        dOptDouble = d4;
                        i++;
                        str7 = str2;
                        jSONArrayOptJSONArray = jSONArray;
                        str6 = str;
                        str8 = str3;
                    } else {
                        if (dOptDouble == 0.0d) {
                            dOptDouble = jSONObjectOptJSONObject.optDouble("bid", 0.0d);
                        }
                        if (jSONObjectOptJSONObject.has(str8)) {
                            d3 = dOptDouble;
                            dOptDouble2 += jSONObjectOptJSONObject.optDouble(str8, 0.0d);
                            z2 = true;
                        } else {
                            d3 = dOptDouble;
                            z2 = z3;
                        }
                        JSONObject jSONObject2 = this.live;
                        if (jSONObject2 == null) {
                            str = str6;
                            str2 = str7;
                            str3 = str8;
                            jSONArray = jSONArrayOptJSONArray;
                        } else {
                            JSONArray jSONArrayOptJSONArray2 = jSONObject2.optJSONArray(str7);
                            if (jSONArrayOptJSONArray2 != null) {
                                int i2 = 0;
                                while (i2 < jSONArrayOptJSONArray2.length()) {
                                    String str9 = str7;
                                    JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray2.optJSONObject(i2);
                                    if (jSONObjectOptJSONObject2 != null) {
                                        jSONArray2 = jSONArrayOptJSONArray;
                                        if (!jSONObjectOptJSONObject2.optString(str6).equals(jSONObjectOptJSONObject.optString(str6))) {
                                            str4 = str6;
                                            str5 = str8;
                                        } else {
                                            str4 = str6;
                                            String[] strArr = {"balance", "equity", str8, "bid", "ask", "spread_points", "positions_count", "positions", "status", "manual_enabled", "manual_positions_count", "manual_positions"};
                                            str5 = str8;
                                            int i3 = 0;
                                            for (int i4 = 12; i3 < i4; i4 = 12) {
                                                String str10 = strArr[i3];
                                                if (jSONObjectOptJSONObject.has(str10)) {
                                                    try {
                                                        jSONObjectOptJSONObject2.put(str10, jSONObjectOptJSONObject.get(str10));
                                                    } catch (Exception e) {
                                                    }
                                                }
                                                i3++;
                                            }
                                            i2++;
                                            str7 = str9;
                                            jSONArrayOptJSONArray = jSONArray2;
                                            str6 = str4;
                                            str8 = str5;
                                        }
                                    } else {
                                        str4 = str6;
                                        str5 = str8;
                                        jSONArray2 = jSONArrayOptJSONArray;
                                    }
                                    i2++;
                                    str7 = str9;
                                    jSONArrayOptJSONArray = jSONArray2;
                                    str6 = str4;
                                    str8 = str5;
                                }
                            }
                            str = str6;
                            str2 = str7;
                            str3 = str8;
                            jSONArray = jSONArrayOptJSONArray;
                        }
                        z3 = z2;
                        dOptDouble = d3;
                        i++;
                        str7 = str2;
                        jSONArrayOptJSONArray = jSONArray;
                        str6 = str;
                        str8 = str3;
                    }
                }
                d2 = dOptDouble;
                d = dOptDouble2;
                z = z3;
            } else {
                z = false;
                d = 0.0d;
                d2 = 0.0d;
            }
            final double d5 = d2;
            runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$fetchLiveFast$3(jCurrentTimeMillis2, d5, d, z);
                }
            });
        } catch (Exception e2) {
            runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$fetchLiveFast$4();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchLiveFast$3(long j, double d, double d2, boolean z) {
        this.fetchingFast = false;
        this.fastFails = 0;
        this.fastBackoffUntil = 0L;
        this.lastRttMs = j;
        this.fastAt = System.currentTimeMillis();
        if (d > 0.0d) {
            this.fastBid = d;
        }
        this.fastFloat = d2;
        this.fastHasFloat = z;
        this.liveAt = System.currentTimeMillis();
        this.liveError = null;
        updateRefreshLine();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchLiveFast$4() {
        this.fetchingFast = false;
        this.fastFails++;
        this.fastBackoffUntil = System.currentTimeMillis() + Math.min(2000L, 200 << Math.min(3, this.fastFails - 1));
        if (System.currentTimeMillis() - this.liveAt > 5000) {
            this.liveError = "در حال اتصال مجدد…";
        }
        updateRefreshLine();
    }

    void fetchIntel() {
        if (this.fetchingIntel) {
            return;
        }
        this.fetchingIntel = true;
        this.intelAt = System.currentTimeMillis();
        new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$fetchIntel$8();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchIntel$8() {
        try {
            final JSONObject jSONObject = new JSONObject(httpGet("/intel"));
            runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda51
                @Override // java.lang.Runnable
                public final void run() throws NumberFormatException {
                    MainActivity.this.lambda$fetchIntel$6(jSONObject);
                }
            });
        } catch (Exception e) {
            this.intelAt = System.currentTimeMillis();
            runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda52
                @Override // java.lang.Runnable
                public final void run() throws NumberFormatException {
                    MainActivity.this.lambda$fetchIntel$7(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchIntel$6(JSONObject jSONObject) throws NumberFormatException {
        this.fetchingIntel = false;
        this.intel = jSONObject;
        this.intelError = null;
        this.intelAt = System.currentTimeMillis();
        if (this.tab.equals("market") || this.tab.equals("check") || this.tab.equals("home")) {
            lambda$checkUpdate$10();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fetchIntel$7(Exception exc) throws NumberFormatException {
        this.fetchingIntel = false;
        this.intelError = exc.getMessage();
        if (this.tab.equals("market") || this.tab.equals("check")) {
            lambda$checkUpdate$10();
        }
    }

    int myVersionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    String myVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    File updateFile() {
        return ApkProvider.updateFile(this);
    }

    boolean downloadedUpdateReady() {
        File fileUpdateFile = updateFile();
        return fileUpdateFile.exists() && fileUpdateFile.length() > 0 && this.sp.getInt("update_version_code", 0) > myVersionCode();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showUpdateError$9(String str) {
        new AlertDialog.Builder(this).setTitle("نصب آپدیت").setMessage(str).setPositiveButton("باشه", (DialogInterface.OnClickListener) null).show();
    }

    void showUpdateError(final String str) {
        runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda34
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showUpdateError$9(str);
            }
        });
    }

    void checkUpdate(final boolean z) {
        new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$checkUpdate$15(z);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkUpdate$15(boolean z) {
        try {
            final JSONObject jSONObject = new JSONObject(httpGet("/version.json"));
            boolean z2 = false;
            int iOptInt = jSONObject.optInt("versionCode", 0);
            this.updCheckedAt = System.currentTimeMillis();
            if (iOptInt > myVersionCode()) {
                this.updCode = iOptInt;
                this.updName = jSONObject.optString("versionName", "");
            } else {
                this.updCode = 0;
                this.updName = null;
            }
            if (this.tab.equals("check")) {
                runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda16
                    @Override // java.lang.Runnable
                    public final void run() throws NumberFormatException {
                        MainActivity.this.lambda$checkUpdate$10();
                    }
                });
            }
            if (iOptInt > myVersionCode()) {
                if (downloadedUpdateReady() && this.sp.getInt("update_version_code", 0) == iOptInt) {
                    z2 = true;
                }
                final boolean z2Final = z2;
                runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda17
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.lambda$checkUpdate$12(jSONObject, z2Final);
                    }
                });
                return;
            }
            if (z) {
                runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda18
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.lambda$checkUpdate$13();
                    }
                });
            }
        } catch (Exception e) {
            if (z) {
                runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda19
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.lambda$checkUpdate$14(e);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkUpdate$12(final JSONObject jSONObject, final boolean z) {
        new AlertDialog.Builder(this).setTitle("نسخه جدید " + jSONObject.optString("versionName")).setMessage(jSONObject.optString("changelog", "") + "\nحجم: " + (jSONObject.optLong("size") / 1024) + " کیلوبایت" + (z ? "\n\nاین نسخه قبلاً دانلود شده است." : "")).setPositiveButton(z ? "نصب آپدیت دانلودشده" : "دانلود و نصب", new DialogInterface.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda15
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$checkUpdate$11(z, jSONObject, dialogInterface, i);
            }
        }).setNegativeButton("بعداً", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkUpdate$11(boolean z, JSONObject jSONObject, DialogInterface dialogInterface, int i) {
        if (z) {
            lambda$downloadUpdate$16();
        } else {
            downloadUpdate(jSONObject);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkUpdate$13() {
        Toast.makeText(this, "آخرین نسخه نصب است", 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkUpdate$14(Exception exc) {
        Toast.makeText(this, "بررسی آپدیت ناموفق: " + exc.getMessage(), 1).show();
    }

    HttpURLConnection openApk(String str) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str + "/EA-Manager.apk").openConnection();
        httpURLConnection.setConnectTimeout(15000);
        httpURLConnection.setReadTimeout(60000);
        httpURLConnection.setRequestProperty("Authorization", "Bearer a72YRtT5sKLjdNHweqS4Kk5qG5BI0P2MjqVjm9Qlvk");
        int responseCode = httpURLConnection.getResponseCode();
        if (responseCode != 200) {
            httpURLConnection.disconnect();
            throw new Exception("HTTP " + responseCode);
        }
        return httpURLConnection;
    }

    void downloadUpdate(final JSONObject jSONObject) {
        Toast.makeText(this, "در حال دانلود آپدیت…", 0).show();
        new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda43
            @Override // java.lang.Runnable
            public final void run() {
                try { MainActivity.this.lambda$downloadUpdate$17(jSONObject); } catch (Exception e) { }
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$downloadUpdate$17(JSONObject jSONObject) throws Exception {
        HttpURLConnection httpURLConnectionOpenApk;
        try {
            String str = this.goodBase;
            if (str == null) {
                str = "https://152.228.145.31";
            }
            String str2 = str.equals("https://152.228.145.31") ? "http://152.228.145.31:18741" : "https://152.228.145.31";
            try {
                httpURLConnectionOpenApk = openApk(str);
            } catch (Exception e) {
                httpURLConnectionOpenApk = openApk(str2);
            }
            File fileUpdateFile = updateFile();
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            InputStream inputStream = httpURLConnectionOpenApk.getInputStream();
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(fileUpdateFile);
                try {
                    byte[] bArr = new byte[8192];
                    while (true) {
                        int i = inputStream.read(bArr);
                        if (i <= 0) {
                            break;
                        }
                        fileOutputStream.write(bArr, 0, i);
                        messageDigest.update(bArr, 0, i);
                    }
                    fileOutputStream.close();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                    StringBuilder sb = new StringBuilder();
                    for (byte b : messageDigest.digest()) {
                        sb.append(String.format("%02x", Byte.valueOf(b)));
                    }
                    String strOptString = jSONObject.optString("sha256", "");
                    if (!strOptString.isEmpty() && !strOptString.equalsIgnoreCase(sb.toString())) {
                        fileUpdateFile.delete();
                        throw new Exception("هش فایل دانلودشده با سرور یکی نیست");
                    }
                    this.sp.edit().putInt("update_version_code", jSONObject.optInt("versionCode", 0)).putString("update_version_name", jSONObject.optString("versionName", "")).putString("update_sha256", sb.toString()).apply();
                    runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda54
                        @Override // java.lang.Runnable
                        public final void run() {
                            MainActivity.this.lambda$downloadUpdate$16();
                        }
                    });
                } finally {
                }
            } finally {
            }
        } catch (Exception e2) {
            showUpdateError("دانلود آپدیت ناموفق: " + e2.getClass().getSimpleName() + ": " + e2.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: installDownloadedUpdate, reason: merged with bridge method [inline-methods] */
    public void lambda$downloadUpdate$16() {
        File fileUpdateFile = updateFile();
        if (!fileUpdateFile.exists() || fileUpdateFile.length() == 0) {
            showUpdateError("فایل آپدیت روی گوشی نیست؛ دوباره «بررسی آپدیت» را بزن.");
            return;
        }
        if (!getPackageManager().canRequestPackageInstalls()) {
            this.pendingInstallAfterPermission = true;
            new AlertDialog.Builder(this).setTitle("اجازه نصب لازم است").setMessage("آپدیت دانلود و تأیید شد. در صفحه بعد اجازه «نصب برنامه\u200cهای ناشناس» را برای این اپ روشن کن و برگرد؛ نصب خودکار ادامه پیدا می\u200cکند.").setPositiveButton("رفتن به تنظیمات", new DialogInterface.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda40
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.lambda$installDownloadedUpdate$18(dialogInterface, i);
                }
            }).setNegativeButton("بعداً", new DialogInterface.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda41
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.lambda$installDownloadedUpdate$19(dialogInterface, i);
                }
            }).show();
            return;
        }
        try {
            Uri uriUpdateUri = ApkProvider.updateUri();
            Intent intent = new Intent("android.intent.action.VIEW");
            intent.setDataAndType(uriUpdateUri, "application/vnd.android.package-archive");
            intent.addFlags(268435457);
            intent.setClipData(ClipData.newRawUri("EA-Manager update", uriUpdateUri));
            grantUriPermission("com.android.packageinstaller", uriUpdateUri, 1);
            startActivity(intent);
        } catch (Exception e) {
            showUpdateError("نصب\u200cکننده اندروید باز نشد: " + e.getClass().getSimpleName() + ": " + e.getMessage() + "\nآپدیت روی گوشی ذخیره است و از تب قوانین با دکمه «نصب آپدیت دانلودشده» دوباره قابل تلاش است.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installDownloadedUpdate$18(DialogInterface dialogInterface, int i) {
        try {
            startActivity(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            this.pendingInstallAfterPermission = false;
            showUpdateError("صفحه تنظیمات باز نشد: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installDownloadedUpdate$19(DialogInterface dialogInterface, int i) {
        this.pendingInstallAfterPermission = false;
    }

    class AuroraView extends View {
        AuroraView() {
            super(MainActivity.this);
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            Paint paint = new Paint();
            paint.setColor(MainActivity.BG);
            canvas.drawRect(0.0f, 0.0f, getWidth(), getHeight(), paint);
        }
    }

    class Spark extends View {
        boolean animate;
        int color;
        long start;
        double[] vals;

        Spark(double[] dArr, int i, int i2, boolean z) {
            super(MainActivity.this);
            this.vals = dArr;
            this.color = i;
            this.animate = z;
            this.start = System.currentTimeMillis();
            setLayoutParams(new LinearLayout.LayoutParams(-1, MainActivity.this.dp(i2)));
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            double[] dArr = this.vals;
            if (dArr == null || dArr.length < 2) {
                return;
            }
            int i = 0;
            double dMax = dArr[0];
            double dMin = dMax;
            for (double d : dArr) {
                dMin = Math.min(dMin, d);
                dMax = Math.max(dMax, d);
            }
            if (dMax - dMin < 1.0E-9d) {
                dMax += 1.0d;
                dMin -= 1.0d;
            }
            float fMin = this.animate ? Math.min(1.0f, (System.currentTimeMillis() - this.start) / 900.0f) : 1.0f;
            float f = 1.0f - fMin;
            int length = this.vals.length;
            float f2 = length - 1;
            float f3 = (1.0f - (f * f)) * f2;
            Path path = new Path();
            float width = 0.0f;
            float height = 0.0f;
            while (i < length) {
                float f4 = i;
                if (f4 > f3) {
                    break;
                }
                width = (getWidth() * f4) / f2;
                float f5 = f3;
                int i2 = length;
                double d2 = dMax;
                height = (float) ((getHeight() - MainActivity.this.dp(8)) - (((this.vals[i] - dMin) / (dMax - dMin)) * (getHeight() - MainActivity.this.dp(16))));
                if (i == 0) {
                    path.moveTo(width, height);
                } else {
                    path.lineTo(width, height);
                }
                i++;
                f3 = f5;
                length = i2;
                dMax = d2;
            }
            Paint paint = new Paint(1);
            paint.setColor(this.color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(MainActivity.this.dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            canvas.drawPath(path, paint);
            Paint paint2 = new Paint(1);
            paint2.setColor(this.color);
            canvas.drawCircle(width, height, MainActivity.this.dp(4), paint2);
            if (fMin < 1.0f) {
                postInvalidateDelayed(16L);
            }
        }
    }

    class CandleChart extends View {
        double bid;
        JSONArray candles;
        double floating;
        float lastDist;
        long lastTap;
        float lastX;
        boolean moved;
        int pan;
        JSONArray positions;
        int visible;

        CandleChart(JSONArray jSONArray, JSONArray jSONArray2, double d, double d2) {
            super(MainActivity.this);
            this.visible = 45;
            this.pan = 0;
            this.lastX = 0.0f;
            this.lastDist = 0.0f;
            this.lastTap = 0L;
            this.moved = false;
            this.candles = jSONArray;
            this.positions = jSONArray2;
            this.bid = d;
            this.floating = d2;
            setLayoutParams(new LinearLayout.LayoutParams(-1, MainActivity.this.dp(300)));
            setOnTouchListener(new View.OnTouchListener() { // from class: com.molido.eamanager.MainActivity$CandleChart$$ExternalSyntheticLambda0
                @Override // android.view.View.OnTouchListener
                public final boolean onTouch(View view, MotionEvent motionEvent) {
                    return CandleChart.this.lambda$new$0(view, motionEvent);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ boolean lambda$new$0(View view, MotionEvent motionEvent) {
            if (motionEvent.getPointerCount() == 2) {
                float x = motionEvent.getX(0) - motionEvent.getX(1);
                float y = motionEvent.getY(0) - motionEvent.getY(1);
                float fSqrt = (float) Math.sqrt((x * x) + (y * y));
                float f = this.lastDist;
                if (f > 0.0f && Math.abs(fSqrt - f) > MainActivity.this.dp(8)) {
                    this.visible = Math.max(20, Math.min(60, this.visible + (fSqrt > this.lastDist ? -5 : 5)));
                    this.lastDist = fSqrt;
                    invalidate();
                } else if (this.lastDist == 0.0f) {
                    this.lastDist = fSqrt;
                }
                this.moved = true;
                return true;
            }
            if (motionEvent.getAction() == 0) {
                this.lastX = motionEvent.getX();
                this.lastDist = 0.0f;
                this.moved = false;
                long jCurrentTimeMillis = System.currentTimeMillis();
                if (jCurrentTimeMillis - this.lastTap < 350) {
                    this.visible = 45;
                    this.pan = 0;
                    invalidate();
                }
                this.lastTap = jCurrentTimeMillis;
                return true;
            }
            if (motionEvent.getAction() == 2) {
                float x2 = motionEvent.getX() - this.lastX;
                if (Math.abs(x2) > MainActivity.this.dp(18)) {
                    int iMax = Math.max(1, this.visible / 15);
                    int iMax2 = Math.max(0, this.candles.length() - this.visible);
                    int i = this.pan;
                    if (x2 <= 0.0f) {
                        iMax = -iMax;
                    }
                    this.pan = Math.max(0, Math.min(iMax2, i + iMax));
                    this.lastX = motionEvent.getX();
                    this.moved = true;
                    invalidate();
                }
                return true;
            }
            if (motionEvent.getAction() != 1 && motionEvent.getAction() != 3) {
                return true;
            }
            this.lastDist = 0.0f;
            if (this.moved && getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            return true;
        }

        String tehranHm(long j) {
            long j2 = (j + (IranTime.offsetMin * 60)) % 86400;
            if (j2 < 0) {
                j2 += 86400;
            }
            return String.format(Locale.US, "%02d:%02d", Long.valueOf(j2 / 3600), Long.valueOf((j2 % 3600) / 60));
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            String str;
            String str2;
            String str3;
            int i;
            char c;
            String str4;
            int i2;
            String str5;
            float f;
            float f2;
            String str6;
            float f3;
            float f4;
            String str7;
            float f5;
            int i3;
            String str8;
            int i4;
            float f6;
            char c2;
            Path path;
            String str9;
            Path path2;
            int i5;
            Paint paint;
            String str10;
            String str11;
            String str12;
            String str13;
            String str14;
            int i6;
            CandleChart candleChart = this;
            Canvas canvas2 = canvas;
            super.onDraw(canvas);
            JSONArray jSONArray = candleChart.candles;
            if (jSONArray == null || jSONArray.length() < 2) {
                return;
            }
            int length = candleChart.candles.length();
            int iMax = Math.max(20, Math.min(60, Math.min(candleChart.visible, length)));
            candleChart.visible = iMax;
            int iMax2 = Math.max(0, Math.min(Math.max(0, length - iMax), candleChart.pan));
            candleChart.pan = iMax2;
            int i7 = length - iMax2;
            int iMax3 = Math.max(0, i7 - candleChart.visible);
            int i8 = i7 - iMax3;
            float fDp = MainActivity.this.dp(58);
            float fDp2 = MainActivity.this.dp(22);
            float fDp3 = MainActivity.this.dp(24);
            float width = (getWidth() - fDp) - MainActivity.this.dp(6);
            float height = (getHeight() - fDp3) - fDp2;
            double dMin = Double.MAX_VALUE;
            double dMax = -1.7976931348623157E308d;
            int i9 = iMax3;
            while (true) {
                str = "h";
                str2 = "l";
                str3 = "ema50";
                i = iMax3;
                if (i9 >= i7) {
                    break;
                }
                int i10 = i7;
                JSONObject jSONObjectOptJSONObject = candleChart.candles.optJSONObject(i9);
                if (jSONObjectOptJSONObject == null) {
                    i6 = i8;
                } else {
                    i6 = i8;
                    dMin = Math.min(dMin, jSONObjectOptJSONObject.optDouble("l"));
                    dMax = Math.max(dMax, jSONObjectOptJSONObject.optDouble("h"));
                    if (!jSONObjectOptJSONObject.isNull("ema21")) {
                        dMin = Math.min(dMin, jSONObjectOptJSONObject.optDouble("ema21"));
                        dMax = Math.max(dMax, jSONObjectOptJSONObject.optDouble("ema21"));
                    }
                    if (!jSONObjectOptJSONObject.isNull("ema50")) {
                        dMin = Math.min(dMin, jSONObjectOptJSONObject.optDouble("ema50"));
                        dMax = Math.max(dMax, jSONObjectOptJSONObject.optDouble("ema50"));
                    }
                }
                i9++;
                iMax3 = i;
                i7 = i10;
                i8 = i6;
            }
            int i11 = i7;
            int i12 = i8;
            String str15 = "tp";
            double d = dMin;
            String str16 = "sl";
            String str17 = "open_price";
            if (candleChart.positions != null) {
                int i13 = 0;
                while (i13 < candleChart.positions.length()) {
                    JSONObject jSONObjectOptJSONObject2 = candleChart.positions.optJSONObject(i13);
                    if (jSONObjectOptJSONObject2 == null) {
                        str10 = str17;
                        str11 = str16;
                        str13 = str3;
                        str14 = str;
                        str12 = str15;
                    } else {
                        String[] strArr = {str17, str16, str15};
                        str10 = str17;
                        str11 = str16;
                        str12 = str15;
                        double dMin2 = d;
                        int i14 = 0;
                        while (true) {
                            str13 = str3;
                            if (i14 >= 3) {
                                break;
                            }
                            String str18 = str;
                            double dOptDouble = jSONObjectOptJSONObject2.optDouble(strArr[i14]);
                            if (dOptDouble > 0.0d) {
                                dMin2 = Math.min(dMin2, dOptDouble);
                                dMax = Math.max(dMax, dOptDouble);
                            }
                            i14++;
                            str3 = str13;
                            str = str18;
                        }
                        str14 = str;
                        d = dMin2;
                    }
                    i13++;
                    str16 = str11;
                    str17 = str10;
                    str15 = str12;
                    str3 = str13;
                    str = str14;
                }
            }
            String str19 = str17;
            String str20 = str16;
            String str21 = str3;
            String str22 = str;
            String str23 = str15;
            double dMin3 = d;
            double d2 = candleChart.bid;
            if (d2 > 0.0d) {
                dMin3 = Math.min(dMin3, d2);
                dMax = Math.max(dMax, candleChart.bid);
            }
            double dMax2 = Math.max(0.35d, (dMax - dMin3) * 0.08d);
            double d3 = dMin3 - dMax2;
            double d4 = dMax + dMax2;
            Paint paint2 = new Paint(1);
            paint2.setColor(MainActivity.LINE);
            paint2.setStrokeWidth(1.0f);
            Paint paint3 = new Paint(1);
            paint3.setColor(MainActivity.MUT);
            paint3.setTextSize(MainActivity.this.dp(10));
            int i15 = 0;
            while (true) {
                c = 4;
                if (i15 > 4) {
                    break;
                }
                double d5 = d4 - d3;
                double d6 = d3 + ((i15 * d5) / 4.0d);
                float f7 = fDp3 + ((float) (((d4 - d6) / d5) * height));
                canvas.drawLine(0.0f, f7, width, f7, paint2);
                paint3.setTextAlign(Paint.Align.LEFT);
                canvas2.drawText(String.format(Locale.US, "%.2f", Double.valueOf(d6)), MainActivity.this.dp(5) + width, f7 + MainActivity.this.dp(3), paint3);
                i15++;
                str20 = str20;
                str19 = str19;
                height = height;
            }
            float f8 = height;
            String str24 = str20;
            String str25 = str19;
            int i16 = i12;
            float f9 = width / i16;
            float fMax = Math.max(MainActivity.this.dp(2), 0.62f * f9);
            Path path3 = new Path();
            Path path4 = new Path();
            int i17 = i;
            boolean z = false;
            boolean z2 = false;
            while (true) {
                int i18 = i11;
                if (i17 >= i18) {
                    break;
                }
                JSONObject jSONObjectOptJSONObject3 = candleChart.candles.optJSONObject(i17);
                if (jSONObjectOptJSONObject3 == null) {
                    c2 = c;
                    f4 = f9;
                    paint = paint3;
                    i3 = i16;
                    str7 = str2;
                    f5 = width;
                    str8 = str22;
                    f6 = f8;
                    i4 = i18;
                    path2 = path4;
                    str9 = str21;
                    i5 = i17;
                    path = path3;
                } else {
                    int i19 = i17 - i;
                    float f10 = (i19 + 0.5f) * f9;
                    f4 = f9;
                    Paint paint4 = paint3;
                    double dOptDouble2 = jSONObjectOptJSONObject3.optDouble("o");
                    double dOptDouble3 = jSONObjectOptJSONObject3.optDouble(str22);
                    double dOptDouble4 = jSONObjectOptJSONObject3.optDouble(str2);
                    str7 = str2;
                    f5 = width;
                    double dOptDouble5 = jSONObjectOptJSONObject3.optDouble("c");
                    int i20 = dOptDouble5 >= dOptDouble2 ? MainActivity.GREEN : MainActivity.RED;
                    Path path5 = path3;
                    Paint paint5 = new Paint(1);
                    paint5.setColor(i20);
                    int i21 = i20;
                    paint5.setStrokeWidth(Math.max(1, MainActivity.this.dp(1)));
                    double d7 = d4 - dOptDouble3;
                    double d8 = d4 - d3;
                    float f11 = f8;
                    double d9 = f11;
                    float f12 = fDp3 + ((float) (((d4 - dOptDouble4) / d8) * d9));
                    i3 = i16;
                    str8 = str22;
                    i4 = i18;
                    f6 = f11;
                    int i22 = i17;
                    Path path6 = path4;
                    c2 = 4;
                    canvas.drawLine(f10, fDp3 + ((float) ((d7 / d8) * d9)), f10, f12, paint5);
                    float fMax2 = ((float) (((d4 - Math.max(dOptDouble2, dOptDouble5)) / d8) * d9)) + fDp3;
                    float fMin = ((float) (((d4 - Math.min(dOptDouble2, dOptDouble5)) / d8) * d9)) + fDp3;
                    Paint paint6 = new Paint(1);
                    paint6.setColor(i21);
                    float f13 = fMax / 2.0f;
                    candleChart = this;
                    canvas2 = canvas;
                    canvas2.drawRoundRect(new RectF(f10 - f13, fMax2, f13 + f10, Math.max(fMin, MainActivity.this.dp(2) + fMax2)), MainActivity.this.dp(1), MainActivity.this.dp(1), paint6);
                    if (!jSONObjectOptJSONObject3.isNull("ema21")) {
                        float fOptDouble = ((float) (((d4 - jSONObjectOptJSONObject3.optDouble("ema21")) / d8) * d9)) + fDp3;
                        if (z) {
                            path = path5;
                            path.lineTo(f10, fOptDouble);
                        } else {
                            path = path5;
                            path.moveTo(f10, fOptDouble);
                            z = true;
                        }
                    } else {
                        path = path5;
                    }
                    str9 = str21;
                    if (!jSONObjectOptJSONObject3.isNull(str9)) {
                        float fOptDouble2 = ((float) (((d4 - jSONObjectOptJSONObject3.optDouble(str9)) / d8) * d9)) + fDp3;
                        if (z2) {
                            path2 = path6;
                            path2.lineTo(f10, fOptDouble2);
                        } else {
                            path2 = path6;
                            path2.moveTo(f10, fOptDouble2);
                            z2 = true;
                        }
                    } else {
                        path2 = path6;
                    }
                    if (i19 % Math.max(1, i3 / 4) != 0) {
                        i5 = i22;
                        if (i5 != i4 - 1) {
                            paint = paint4;
                        }
                    } else {
                        i5 = i22;
                    }
                    paint = paint4;
                    paint.setTextAlign(Paint.Align.CENTER);
                    canvas2.drawText(candleChart.tehranHm(jSONObjectOptJSONObject3.optLong("t")), Math.max(MainActivity.this.dp(18), Math.min(f5 - MainActivity.this.dp(18), f10)), getHeight() - MainActivity.this.dp(6), paint);
                }
                int i23 = i5 + 1;
                str21 = str9;
                path3 = path;
                path4 = path2;
                paint3 = paint;
                i11 = i4;
                c = c2;
                f8 = f6;
                f9 = f4;
                i16 = i3;
                str22 = str8;
                width = f5;
                str2 = str7;
                i17 = i23;
            }
            float f14 = width;
            float f15 = f8;
            Paint paint7 = new Paint(1);
            paint7.setColor(MainActivity.GOLD);
            paint7.setStyle(Paint.Style.STROKE);
            paint7.setStrokeWidth(MainActivity.this.dp(2));
            canvas2.drawPath(path3, paint7);
            Paint paint8 = new Paint(1);
            paint8.setColor(MainActivity.TEAL);
            paint8.setStyle(Paint.Style.STROKE);
            paint8.setStrokeWidth(MainActivity.this.dp(2));
            canvas2.drawPath(path4, paint8);
            if (candleChart.positions != null) {
                int i24 = 0;
                while (i24 < candleChart.positions.length()) {
                    JSONObject jSONObjectOptJSONObject4 = candleChart.positions.optJSONObject(i24);
                    if (jSONObjectOptJSONObject4 == null) {
                        i2 = i24;
                        f3 = fDp3;
                        str5 = str23;
                        f = f15;
                        str6 = str24;
                        str4 = str25;
                        f2 = f14;
                    } else {
                        String str26 = str25;
                        float f16 = fDp3;
                        str4 = str26;
                        i2 = i24;
                        str5 = str23;
                        f = f15;
                        f2 = f14;
                        level(canvas, f14, f16, f15, d3, d4, jSONObjectOptJSONObject4.optDouble(str26), MainActivity.GOLD, jSONObjectOptJSONObject4.optString("type") + " " + MainActivity.this.fmt(jSONObjectOptJSONObject4.optDouble("volume")) + " @ " + MainActivity.this.fmt(jSONObjectOptJSONObject4.optDouble(str26)));
                        String str27 = str24;
                        str6 = str27;
                        f3 = fDp3;
                        level(canvas, f2, f16, f, d3, d4, jSONObjectOptJSONObject4.optDouble(str27), MainActivity.RED, "SL " + MainActivity.this.fmt(jSONObjectOptJSONObject4.optDouble(str27)));
                        level(canvas, f2, f3, f, d3, d4, jSONObjectOptJSONObject4.optDouble(str5), MainActivity.GREEN, "TP " + MainActivity.this.fmt(jSONObjectOptJSONObject4.optDouble(str5)));
                    }
                    i24 = i2 + 1;
                    str23 = str5;
                    f14 = f2;
                    fDp3 = f3;
                    str24 = str6;
                    str25 = str4;
                    f15 = f;
                }
            }
            float f17 = fDp3;
            float f18 = f15;
            float f19 = f14;
            double d10 = candleChart.bid;
            if (d10 > 0.0d) {
                level(canvas, f19, f17, f18, d3, d4, d10, MainActivity.TXT, MainActivity.this.fmt(d10));
            }
            Paint paint9 = new Paint(1);
            paint9.setTextSize(MainActivity.this.dp(11));
            paint9.setTypeface(Typeface.DEFAULT_BOLD);
            paint9.setTextAlign(Paint.Align.LEFT);
            paint9.setColor(MainActivity.GOLD);
            canvas.drawText("EMA21", 0.0f, MainActivity.this.dp(14), paint9);
            paint9.setColor(MainActivity.TEAL);
            canvas.drawText("EMA50", MainActivity.this.dp(52), MainActivity.this.dp(14), paint9);
            paint9.setColor(candleChart.floating >= 0.0d ? MainActivity.GREEN : MainActivity.RED);
            paint9.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText("شناور " + MainActivity.this.signed(candleChart.floating), f19, MainActivity.this.dp(14), paint9);
        }

        void level(Canvas canvas, float f, float f2, float f3, double d, double d2, double d3, int i, String str) {
            if (d3 <= 0.0d || d3 < d || d3 > d2) {
                return;
            }
            float f4 = f2 + ((float) (((d2 - d3) / (d2 - d)) * f3));
            Paint paint = new Paint(1);
            paint.setColor(i);
            paint.setStrokeWidth(MainActivity.this.dp(1));
            paint.setPathEffect(new DashPathEffect(new float[]{MainActivity.this.dp(6), MainActivity.this.dp(5)}, 0.0f));
            canvas.drawLine(0.0f, f4, f, f4, paint);
            Paint paint2 = new Paint(1);
            paint2.setColor(i);
            paint2.setTextSize(MainActivity.this.dp(10));
            paint2.setTypeface(Typeface.DEFAULT_BOLD);
            paint2.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(str, f - MainActivity.this.dp(4), f4 - MainActivity.this.dp(3), paint2);
        }
    }

    class Gauge extends View {
        String center;
        int color;
        double frac;

        Gauge(double d, int i, String str) {
            super(MainActivity.this);
            this.frac = Math.max(0.0d, Math.min(1.0d, d));
            this.color = i;
            this.center = str;
            setLayoutParams(new LinearLayout.LayoutParams(MainActivity.this.dp(92), MainActivity.this.dp(92)));
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            float fMin = Math.min(getWidth(), getHeight());
            float fDp = MainActivity.this.dp(9);
            float f = fMin - fDp;
            RectF rectF = new RectF(fDp, fDp, f, f);
            Paint paint = new Paint(1);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(MainActivity.this.dp(9));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(MainActivity.PANEL2);
            canvas.drawArc(rectF, 135.0f, 270.0f, false, paint);
            Paint paint2 = new Paint(1);
            paint2.setStyle(Paint.Style.STROKE);
            paint2.setStrokeWidth(MainActivity.this.dp(9));
            paint2.setStrokeCap(Paint.Cap.ROUND);
            paint2.setColor(this.color);
            double d = this.frac;
            if (d > 0.005d) {
                canvas.drawArc(rectF, 135.0f, (float) (d * 270.0d), false, paint2);
            }
            Paint paint3 = new Paint(1);
            paint3.setColor(MainActivity.TXT);
            paint3.setTextSize(MainActivity.this.dp(17));
            paint3.setTypeface(Typeface.DEFAULT_BOLD);
            paint3.setTextAlign(Paint.Align.CENTER);
            float f2 = fMin / 2.0f;
            canvas.drawText(this.center, f2, MainActivity.this.dp(6) + f2, paint3);
        }
    }

    class Timeline extends View {
        Timeline() {
            super(MainActivity.this);
            setLayoutParams(new LinearLayout.LayoutParams(-1, MainActivity.this.dp(46)));
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            int i = IranTime.offsetMin + 600;
            int i2 = IranTime.offsetMin + 1320;
            float width = getWidth();
            float fDp = MainActivity.this.dp(20);
            float fDp2 = MainActivity.this.dp(10);
            Paint paint = new Paint(1);
            paint.setColor(MainActivity.PANEL2);
            float f = fDp + fDp2;
            float f2 = fDp2 / 2.0f;
            canvas.drawRoundRect(new RectF(0.0f, fDp, width, f), f2, f2, paint);
            seg(canvas, i, i2, i, i2, MainActivity.PANEL2, fDp, fDp2);
            seg(canvas, IranTime.offsetMin + 600, IranTime.offsetMin + 720, i, i2, MainActivity.TEAL, fDp, fDp2);
            seg(canvas, IranTime.offsetMin + 900, IranTime.offsetMin + 1140, i, i2, MainActivity.GOLD, fDp, fDp2);
            LocalDateTime localDateTimeNow = LocalDateTime.now(IranTime.TEHRAN);
            int hour = (localDateTimeNow.getHour() * 60) + localDateTimeNow.getMinute();
            Paint paint2 = new Paint(1);
            paint2.setColor(MainActivity.MUT);
            paint2.setTextSize(MainActivity.this.dp(11));
            paint2.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(IranTime.hm(600), MainActivity.this.dp(20), MainActivity.this.dp(12), paint2);
            canvas.drawText(IranTime.hm(1320), width - MainActivity.this.dp(20), MainActivity.this.dp(12), paint2);
            if (hour >= i && hour <= i2) {
                float f3 = ((hour - i) * width) / (i2 - i);
                Paint paint3 = new Paint(1);
                paint3.setColor(MainActivity.TXT);
                canvas.drawCircle(f3, fDp + f2, MainActivity.this.dp(6), paint3);
                paint2.setColor(MainActivity.GOLD);
                paint2.setTypeface(Typeface.DEFAULT_BOLD);
                canvas.drawText(IranTime.nowHms().substring(0, 5), Math.max(MainActivity.this.dp(22), Math.min(width - MainActivity.this.dp(22), f3)), f + MainActivity.this.dp(16), paint2);
            }
        }

        void seg(Canvas canvas, int i, int i2, int i3, int i4, int i5, float f, float f2) {
            float width = getWidth();
            float f3 = i4 - i3;
            float f4 = ((i - i3) * width) / f3;
            float f5 = (width * (i2 - i3)) / f3;
            Paint paint = new Paint(1);
            paint.setColor(i5);
            RectF rectF = new RectF(f4, f, f5, f + f2);
            float f6 = f2 / 2.0f;
            canvas.drawRoundRect(rectF, f6, f6, paint);
        }
    }

    GradientDrawable round(int i, int i2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(i2));
        return gradientDrawable;
    }

    GradientDrawable glass(int i) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(GLASS);
        gradientDrawable.setCornerRadius(dp(20));
        gradientDrawable.setStroke(dp(1), LINE);
        return gradientDrawable;
    }

    GradientDrawable goldGrad(int i) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(GOLD);
        gradientDrawable.setCornerRadius(dp(12));
        return gradientDrawable;
    }

    GradientDrawable tintGrad(int i, int i2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(PANEL2);
        gradientDrawable.setCornerRadius(dp(12));
        return gradientDrawable;
    }

    LinearLayout heroCard(int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(glass(18));
        linearLayout.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, 0, 0, dp(10));
        linearLayout.setLayoutParams(layoutParams);
        return linearLayout;
    }

    TextView avatar(String str, int i) {
        TextView textViewTv = tv(str, 15, TXT, true);
        textViewTv.setGravity(17);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(PANEL2);
        gradientDrawable.setShape(1);
        textViewTv.setBackground(gradientDrawable);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(46), dp(46));
        layoutParams.setMargins(0, 0, dp(12), 0);
        textViewTv.setLayoutParams(layoutParams);
        return textViewTv;
    }

    TextView tv(String str, int i, int i2, boolean z) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(i * 0.92f);
        textView.setTextColor(i2);
        if (z) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }
        textView.setLineSpacing(dp(2), 1.0f);
        return textView;
    }

    LinearLayout row() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    TextView pill(String str, int i) {
        TextView textViewTv = tv(str, 11, i, true);
        textViewTv.setBackground(round(PANEL2, 999));
        textViewTv.setPadding(dp(11), dp(5), dp(11), dp(5));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.setMargins(dp(3), 0, dp(3), 0);
        textViewTv.setLayoutParams(layoutParams);
        return textViewTv;
    }

    LinearLayout card() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(glass(18));
        linearLayout.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, 0, 0, dp(10));
        linearLayout.setLayoutParams(layoutParams);
        return linearLayout;
    }

    void addC(View view) {
        this.content.addView(view);
        if (this.animateNext) {
            view.setAlpha(0.0f);
            view.setTranslationY(dp(26));
            view.animate().alpha(1.0f).translationY(0.0f).setDuration(430L).setStartDelay(Math.min(this.animIdx, 8) * 65).start();
            this.animIdx++;
        }
    }

    LinearLayout sectionHead(String str, String str2) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(2), dp(8), dp(2), dp(10));
        linearLayout.addView(tv(str2, 22, TXT, true));
        return linearLayout;
    }

    LinearLayout kpi(String str, String str2, int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(tintGrad(14, i));
        linearLayout.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(dp(3), dp(3), dp(3), dp(3));
        linearLayout.setLayoutParams(layoutParams);
        linearLayout.addView(tv(str, 11, MUT, false));
        linearLayout.addView(tv(str2, 15, i, true));
        return linearLayout;
    }

    View divider() {
        View view = new View(this);
        view.setBackgroundColor(LINE);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(1));
        layoutParams.setMargins(0, dp(12), 0, dp(12));
        view.setLayoutParams(layoutParams);
        return view;
    }

    EditText input(String str, String str2) {
        EditText editText = new EditText(this);
        editText.setHint(str);
        editText.setText(str2);
        editText.setTextColor(TXT);
        editText.setHintTextColor(MUT);
        editText.setBackground(round(PANEL2, 10));
        editText.setPadding(dp(14), dp(12), dp(14), dp(12));
        editText.setInputType(12290);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, dp(6), 0, dp(6));
        editText.setLayoutParams(layoutParams);
        return editText;
    }

    void pressable(View view) {
        view.setOnTouchListener(new View.OnTouchListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view2, MotionEvent motionEvent) {
                return MainActivity.lambda$pressable$20(view2, motionEvent);
            }
        });
    }

    static /* synthetic */ boolean lambda$pressable$20(View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() != 0) {
            if (motionEvent.getAction() == 1 || motionEvent.getAction() == 3) {
                view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(140L).start();
                return false;
            }
            return false;
        }
        view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90L).start();
        return false;
    }

    Button btn(String str, boolean z) {
        Button button = new Button(this);
        button.setText(str);
        button.setTextSize(15.0f);
        button.setTextColor(z ? -1 : GOLD);
        button.setBackground(z ? goldGrad(12) : round(SEGTRACK, 12));
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(54));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, dp(10), 0, 0);
        button.setLayoutParams(layoutParams);
        pressable(button);
        return button;
    }

    double num(EditText editText, double d) {
        try {
            return Double.parseDouble(editText.getText().toString().trim());
        } catch (Exception e) {
            return d;
        }
    }

    String fmt(double d) {
        return String.format(Locale.US, "%,.2f", Double.valueOf(d));
    }

    String signed(double d) {
        return (d >= 0.0d ? "+$" : "-$") + fmt(Math.abs(d));
    }

    LinearLayout bar(String str, double d) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, dp(10), 0, 0);
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.addView(tv(str, 12, MUT, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
        String str2 = fmt(Math.min(999.0d, 100.0d * d)) + "٪";
        int i = GOLD;
        linearLayoutRow.addView(tv(str2, 12, d > 0.8d ? RED : d > 0.5d ? GOLD : GREEN, true));
        linearLayout.addView(linearLayoutRow);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setBackground(round(PANEL2, 8));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(9));
        layoutParams.setMargins(0, dp(6), 0, 0);
        linearLayout2.setLayoutParams(layoutParams);
        View view = new View(this);
        if (d > 0.8d) {
            i = RED;
        } else if (d <= 0.5d) {
            i = GREEN;
        }
        view.setBackground(round(i, 8));
        linearLayout2.addView(view, new LinearLayout.LayoutParams(0, -1, (float) Math.max(0.02d, Math.min(1.0d, d))));
        linearLayout2.addView(new View(this), new LinearLayout.LayoutParams(0, -1, (float) Math.max(0.001d, 1.0d - Math.min(1.0d, d))));
        linearLayout.addView(linearLayout2);
        return linearLayout;
    }

    LinearLayout gaugeBox(double d, int i, String str, String str2) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(1);
        linearLayout.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(new Gauge(d, i, str));
        TextView textViewTv = tv(str2, 11, MUT, false);
        textViewTv.setGravity(17);
        linearLayout.addView(textViewTv);
        return linearLayout;
    }

    void buildTop() {
        this.topHolder.removeAllViews();
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.setPadding(dp(16), dp(14), dp(16), dp(8));
        TextView textViewTv = tv("EA", 16, -1, true);
        textViewTv.setGravity(17);
        textViewTv.setBackground(goldGrad(14));
        linearLayoutRow.addView(textViewTv, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(12), 0, dp(12), 0);
        linearLayout.addView(tv("مدیریت EA اسکلپر", 28, TXT, true));
        linearLayout.addView(tv("طلا XAUUSD · ۶ حساب · EA ۳٫۵۳", 12, MUT, false));
        linearLayoutRow.addView(linearLayout, new LinearLayout.LayoutParams(0, -2, 1.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setGravity(8388613);
        boolean z = this.liveAt > 0 && System.currentTimeMillis() - this.liveAt > 30000;
        String str = z ? "قدیمی" : this.live != null ? "زنده" : this.liveError != null ? "قطع" : "در حال اتصال";
        int i = RED;
        if (!z) {
            if (this.live != null) {
                i = GREEN;
            } else if (this.liveError == null) {
                i = GOLD;
            }
        }
        linearLayout2.addView(pill(str, i));
        linearLayoutRow.addView(linearLayout2);
        this.topHolder.addView(linearLayoutRow);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(dp(16), 0, dp(16), dp(6));
        TextView textViewTv2 = tv("", 11, MUT, false);
        this.refreshLine = textViewTv2;
        textViewTv2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildTop$21(view);
            }
        });
        linearLayout3.addView(this.refreshLine);
        this.refreshBarFill = null;
        this.topHolder.addView(linearLayout3);
        updateRefreshLine();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTop$21(View view) {
        refreshNow();
    }

    void buildNav() {
        this.navHolder.removeAllViews();
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.setBackground(glass(24));
        linearLayoutRow.setPadding(dp(4), dp(6), dp(4), dp(6));
        String[][] strArr = {new String[]{"home", "⌂", "خانه"}, new String[]{"manual", "⇅", "دستی"}, new String[]{"check", "✓", "چک\u200cلیست"}, new String[]{"market", "◈", "بازار"}, new String[]{"log", "◷", "سشن\u200cها"}, new String[]{"calc", "∑", "حسابگر"}, new String[]{"rules", "⚖", "قوانین"}};
        for (int i = 0; i < 7; i++) {
            final String[] strArr2 = strArr[i];
            boolean zEquals = this.tab.equals(strArr2[0]);
            Button button = new Button(this);
            button.setText(strArr2[1] + "\n" + strArr2[2]);
            button.setTextSize(10.0f);
            button.setMinHeight(dp(52));
            button.setPadding(dp(2), dp(6), dp(2), dp(6));
            button.setTextColor(zEquals ? GOLD : MUT);
            button.setBackground(round(0, 12));
            if (zEquals) {
                button.setTypeface(Typeface.DEFAULT_BOLD);
            }
            button.setContentDescription(strArr2[2]);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda53
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) throws NumberFormatException {
                    MainActivity.this.lambda$buildNav$23(strArr2, view);
                }
            });
            pressable(button);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.setMargins(dp(2), 0, dp(2), 0);
            linearLayoutRow.addView(button, layoutParams);
        }
        this.navHolder.addView(linearLayoutRow);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildNav$23(String[] strArr, View view) throws NumberFormatException {
        if (this.tab.equals(strArr[0])) {
            return;
        }
        this.tab = strArr[0];
        this.sp.edit().putString("tab", this.tab).apply();
        this.animateNext = true;
        lambda$checkUpdate$10();
        this.scroll.post(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildNav$22();
            }
        });
        refreshNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildNav$22() {
        this.scroll.scrollTo(0, 0);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: show, reason: merged with bridge method [inline-methods] */
    public void lambda$checkUpdate$10() throws NumberFormatException {
        ScrollView scrollView = this.scroll;
        final int scrollY = scrollView != null ? scrollView.getScrollY() : 0;
        buildTop();
        buildNav();
        this.animIdx = 0;
        this.content.removeAllViews();
        if (this.tab.equals("manual")) {
            manualTab();
        } else if (this.tab.equals("home")) {
            home();
        } else if (this.tab.equals("check")) {
            checklistTab();
        } else if (this.tab.equals("market")) {
            market();
        } else if (this.tab.equals("log")) {
            logTab();
        } else if (this.tab.equals("calc")) {
            calc();
        } else {
            rules();
        }
        this.animateNext = false;
        if (scrollY > 0) {
            this.scroll.post(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda36
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$show$24(scrollY);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$show$24(int i) {
        this.scroll.scrollTo(0, i);
    }

    JSONObject firstAccount() {
        JSONArray jSONArrayOptJSONArray;
        JSONObject jSONObject = this.live;
        if (jSONObject != null && (jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts")) != null) {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null && !jSONObjectOptJSONObject.has("error")) {
                    return jSONObjectOptJSONObject;
                }
            }
        }
        return null;
    }

    boolean isShadowLabel(String str) {
        return str.contains("Shadow") || str.contains("Ichi");
    }

    boolean acctVisible(String str) {
        return this.selAcct == 1 ? isShadowLabel(str) : !isShadowLabel(str);
    }

    String displayLabel(String str) {
        if (str.contains("Shadow-Trend")) {
            return "سایه روند (پژوهشی)";
        }
        if (str.contains("Shadow-Range")) {
            return "سایه رنج (پژوهشی)";
        }
        if (str.contains("Shadow-Breakout")) {
            return "سایه شکست (پژوهشی)";
        }
        if (str.contains("fxOva")) {
            return "سایه fxOva (پژوهشی)";
        }
        if (str.contains("Shadow") || str.contains("Ichi")) {
            return "سایه پژوهشی";
        }
        return str;
    }

    LinearLayout segmented() {
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.setBackground(round(SEGTRACK, 10));
        linearLayoutRow.setPadding(dp(3), dp(3), dp(3), dp(3));
        String[] strArr = {"اصلی\u200cها (۲)", "سایه\u200cها (۴)"};
        int i = 0;
        while (i < 2) {
            boolean z = this.selAcct == i;
            Button button = new Button(this);
            button.setText(strArr[i]);
            button.setTextSize(13.0f);
            button.setMinHeight(dp(40));
            button.setTextColor(z ? TXT : MUT);
            if (z) {
                GradientDrawable thumb = round(-1, 8);
                thumb.setStroke(dp(1), LINE);
                button.setBackground(thumb);
                button.setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                button.setBackground(round(0, 8));
            }
            final int iFinal = i;
            button.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda13
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) throws NumberFormatException {
                    MainActivity.this.lambda$segmented$25(iFinal, view);
                }
            });
            pressable(button);
            linearLayoutRow.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
            i++;
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, 0, 0, dp(14));
        linearLayoutRow.setLayoutParams(layoutParams);
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$segmented$25(int i, View view) throws NumberFormatException {
        if (this.selAcct != i) {
            this.selAcct = i;
            this.sp.edit().putInt("sel_acct", this.selAcct).apply();
            this.animateNext = true;
            lambda$checkUpdate$10();
        }
    }

    void heroGold() {
        int i;
        int i2;
        double[] dArr;
        JSONArray jSONArrayOptJSONArray;
        LinearLayout linearLayoutHeroCard = heroCard(GOLD);
        JSONObject jSONObjectFirstAccount = firstAccount();
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.addView(tv("طلای جهانی XAUUSD", 13, GOLD2, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (jSONObjectFirstAccount != null) {
            linearLayoutRow.addView(pill(jSONObjectFirstAccount.optBoolean("session_open") ? "سشن باز" : "سشن بسته", jSONObjectFirstAccount.optBoolean("session_open") ? GREEN : GOLD));
            linearLayoutRow.addView(pill(jSONObjectFirstAccount.optBoolean("news_blocked") ? "خبر مسدود" : "خبر آزاد", jSONObjectFirstAccount.optBoolean("news_blocked") ? RED : TEAL));
        }
        linearLayoutHeroCard.addView(linearLayoutRow);
        if (jSONObjectFirstAccount != null) {
            TextView textViewTv = tv(fmt(jSONObjectFirstAccount.optDouble("bid")), 50, TXT, true);
            textViewTv.setPadding(0, dp(4), 0, 0);
            linearLayoutHeroCard.addView(textViewTv);
            linearLayoutHeroCard.addView(tv("ask " + fmt(jSONObjectFirstAccount.optDouble("ask")) + "  اسپرد " + fmt(jSONObjectFirstAccount.optDouble("spread_points")) + (jSONObjectFirstAccount.has("spread_cap_points") ? "/سقف " + fmt(jSONObjectFirstAccount.optDouble("spread_cap_points")) : "") + " پوینت  روند " + jSONObjectFirstAccount.optString("trend") + "  RSI " + fmt(jSONObjectFirstAccount.optDouble("rsi")) + "  ADX " + fmt(jSONObjectFirstAccount.optDouble("adx")), 12, MUT, false));
            List<Double> list = priceHist;
            synchronized (list) {
                if (list.size() >= 2) {
                    int size = list.size();
                    double[] dArr2 = new double[size];
                    for (int i3 = 0; i3 < size; i3++) {
                        dArr2[i3] = priceHist.get(i3).doubleValue();
                    }
                    dArr = dArr2;
                } else {
                    dArr = new double[]{jSONObjectFirstAccount.optDouble("bid"), jSONObjectFirstAccount.optDouble("bid")};
                }
            }
            JSONArray jSONArrayOptJSONArray2 = jSONObjectFirstAccount.optJSONArray("candles");
            if (jSONArrayOptJSONArray2 == null || jSONArrayOptJSONArray2.length() < 2) {
                i = MUT;
                i2 = 11;
                linearLayoutHeroCard.addView(new Spark(dArr, (dArr[dArr.length - 1] > dArr[0] ? 1 : (dArr[dArr.length - 1] == dArr[0] ? 0 : -1)) >= 0 ? GREEN : RED, 84, this.animateNext));
                linearLayoutHeroCard.addView(tv("چارت کندلی بعد از استقرار امن اکسپرت ۳٫۳۷ فعال می\u200cشود", 11, GOLD, false));
            } else {
                JSONArray jSONArray = new JSONArray();
                JSONObject jSONObject = this.live;
                double dOptDouble = 0.0d;
                if (jSONObject != null && (jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts")) != null) {
                    for (int i4 = 0; i4 < jSONArrayOptJSONArray.length(); i4++) {
                        JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i4);
                        if (jSONObjectOptJSONObject != null && !jSONObjectOptJSONObject.has("error")) {
                            dOptDouble += jSONObjectOptJSONObject.optDouble("floating_pl");
                            JSONArray jSONArrayOptJSONArray3 = jSONObjectOptJSONObject.optJSONArray("positions");
                            if (jSONArrayOptJSONArray3 != null) {
                                for (int i5 = 0; i5 < jSONArrayOptJSONArray3.length(); i5++) {
                                    jSONArray.put(jSONArrayOptJSONArray3.optJSONObject(i5));
                                }
                            }
                        }
                    }
                }
                double dOptDouble2 = jSONObjectFirstAccount.optDouble("bid");
                i = MUT;
                i2 = 11;
                linearLayoutHeroCard.addView(new CandleChart(jSONArrayOptJSONArray2, jSONArray, dOptDouble2, dOptDouble));
                linearLayoutHeroCard.addView(tv("چارت واقعی M5  " + jSONArrayOptJSONArray2.length() + " کندل  با دو انگشت زوم، با کشیدن جابه\u200cجایی، دوبار لمس بازنشانی  ساعت\u200cها تهران", 11, i, false));
            }
        } else {
            i = MUT;
            i2 = 11;
            String str = this.liveError;
            linearLayoutHeroCard.addView(tv(str != null ? "خطای اتصال: " + str : "در حال اتصال به سرور…", 16, GOLD, true));
        }
        linearLayoutHeroCard.addView(divider());
        linearLayoutHeroCard.addView(tv("سشن اکسپرت به وقت ایران", 12, i, true));
        linearLayoutHeroCard.addView(new Timeline());
        LinearLayout linearLayoutRow2 = row();
        linearLayoutRow2.addView(tv("لندن " + IranTime.londonWindow(), i2, TEAL, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textViewTv2 = tv("نیویورک " + IranTime.newYorkWindow() + " تهران", i2, GOLD, true);
        textViewTv2.setGravity(8388613);
        linearLayoutRow2.addView(textViewTv2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutHeroCard.addView(linearLayoutRow2);
        linearLayoutHeroCard.addView(tv("سشن " + IranTime.sessionWindow() + " تهران", 12, i, false));
        addC(linearLayoutHeroCard);
    }

    void heroPl() {
        int iOptInt;
        int iOptInt2;
        int iOptInt3;
        double d;
        double dOptDouble;
        double dOptDouble2;
        double dOptDouble3;
        String strSigned;
        String strSigned2;
        String strSigned3;
        JSONArray jSONArrayOptJSONArray;
        addC(segmented());
        JSONObject jSONObject = this.live;
        int i = 0;
        if (jSONObject == null || (jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts")) == null) {
            iOptInt = 0;
            iOptInt2 = 0;
            iOptInt3 = 0;
            d = 0.0d;
            dOptDouble = 0.0d;
            dOptDouble2 = 0.0d;
            dOptDouble3 = 0.0d;
        } else {
            int i2 = 0;
            iOptInt = 0;
            iOptInt2 = 0;
            iOptInt3 = 0;
            dOptDouble = 0.0d;
            dOptDouble2 = 0.0d;
            dOptDouble3 = 0.0d;
            double dOptDouble4 = 0.0d;
            while (i < jSONArrayOptJSONArray.length()) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null && !jSONObjectOptJSONObject.has("error") && acctVisible(jSONObjectOptJSONObject.optString("label", ""))) {
                    dOptDouble += jSONObjectOptJSONObject.optDouble("day_pl");
                    dOptDouble2 += jSONObjectOptJSONObject.optDouble("equity");
                    dOptDouble3 += jSONObjectOptJSONObject.optDouble("equity") - jSONObjectOptJSONObject.optDouble("start_balance");
                    dOptDouble4 += jSONObjectOptJSONObject.optDouble("floating_pl");
                    iOptInt += jSONObjectOptJSONObject.optInt("trades_today");
                    iOptInt2 += jSONObjectOptJSONObject.optInt("wins_today");
                    iOptInt3 += jSONObjectOptJSONObject.optInt("losses_today");
                    i2 = 1;
                }
                i++;
            }
            i = i2;
            d = dOptDouble4;
        }
        LinearLayout linearLayoutHeroCard = heroCard(dOptDouble >= 0.0d ? GREEN : RED);
        int i3 = iOptInt3;
        int i4 = iOptInt2;
        int i5 = iOptInt;
        linearLayoutHeroCard.addView(tv(this.selAcct == 1 ? "سود و ضرر امروز — سایه\u200cها (۵)" : "سود و ضرر امروز — اصلی\u200cها (۳)", 12, GOLD2, true));
        if (i != 0) {
            strSigned = signed(dOptDouble);
        } else {
            strSigned = "—";
        }
        linearLayoutHeroCard.addView(tv(strSigned, 46, dOptDouble >= 0.0d ? GREEN : RED, true));
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.addView(kpi("اکوئیتی", i != 0 ? "$" + fmt(dOptDouble2) : "—", TXT));
        if (i != 0) {
            strSigned2 = signed(dOptDouble3);
        } else {
            strSigned2 = "—";
        }
        linearLayoutRow.addView(kpi("تجمعی از شروع", strSigned2, dOptDouble3 >= 0.0d ? GREEN : RED));
        linearLayoutHeroCard.addView(linearLayoutRow);
        LinearLayout linearLayoutRow2 = row();
        if (i != 0) {
            strSigned3 = signed(d);
        } else {
            strSigned3 = "—";
        }
        linearLayoutRow2.addView(kpi("شناور", strSigned3, d >= 0.0d ? GREEN : RED));
        linearLayoutRow2.addView(kpi("معامله امروز", i != 0 ? String.valueOf(i5) : "—", TXT));
        linearLayoutRow2.addView(kpi("برد / باخت", i != 0 ? i4 + " / " + i3 : "—", TXT));
        linearLayoutHeroCard.addView(linearLayoutRow2);
        addC(linearLayoutHeroCard);
    }

    /* JADX WARN: Type inference failed for: r5v4, types: [com.molido.eamanager.MainActivity$3] */
    void nightlyCard() {
        String string = this.sp.getString("nightly_text", null);
        LinearLayout linearLayoutCard = card();
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.addView(tv("سود و ضرر شبانه", 17, GOLD, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(pill("۲۳:۳۵ تهران", GOLD));
        linearLayoutCard.addView(linearLayoutRow);
        if (string == null) {
            linearLayoutCard.addView(tv("هر شب ساعت ۲۳:۳۵ تهران (بعد از پایان سشن ساعت " + IranTime.hm(1320) + " تهران) سود و ضرر هر شش حساب (۲ اصلی و ۴ سایه) اینجا و با اعلان اعلام می\u200cشود.", 13, MUT, false));
        } else {
            long j = this.sp.getLong("nightly_at_ms", 0L);
            String str = "";
            String string2 = this.sp.getString("nightly_date", "");
            if (j > 0) {
                str = "  " + new SimpleDateFormat("HH:mm", Locale.US) { // from class: com.molido.eamanager.MainActivity.3
                    {
                        setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));
                    }
                }.format(new Date(j)) + " تهران";
            }
            linearLayoutCard.addView(tv("آخرین اعلام: " + string2 + str, 12, MUT, false));
            linearLayoutCard.addView(tv(string, 14, TXT, false));
        }
        addC(linearLayoutCard);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:44:0x00ce  */
    /* JADX WARN: Removed duplicated region for block: B:45:0x00d1  */
    /* JADX WARN: Removed duplicated region for block: B:65:0x0132  */
    /* JADX WARN: Removed duplicated region for block: B:66:0x0135  */
    /* JADX WARN: Removed duplicated region for block: B:69:0x013c  */
    /* JADX WARN: Removed duplicated region for block: B:70:0x0140  */
    /* JADX WARN: Removed duplicated region for block: B:73:0x0150  */
    /* JADX WARN: Removed duplicated region for block: B:74:0x0153  */
    /* JADX WARN: Removed duplicated region for block: B:77:0x015d  */
    /* JADX WARN: Removed duplicated region for block: B:78:0x0161  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x0176  */
    /* JADX WARN: Removed duplicated region for block: B:82:0x019f  */
    /* JADX WARN: Type inference failed for: r13v0 */
    /* JADX WARN: Type inference failed for: r13v1, types: [boolean, int] */
    /* JADX WARN: Type inference failed for: r13v20 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
void liveCards() {
        JSONObject liveObj = this.live;
        if (liveObj == null) {
            LinearLayout c = card();
            c.addView(tv(this.liveError != null ? "داده زنده در دسترس نیست: " + this.liveError : "در حال دریافت داده زنده از سرور…", 14, GOLD, true));
            addC(c);
            return;
        }
        JSONArray accounts = liveObj.optJSONArray("accounts");
        if (accounts == null) {
            return;
        }
        TextView head = tv(this.selAcct == 1 ? "حساب‌های سایه پژوهشی — جدا از اصلی‌ها" : "حساب‌های اصلی تست", 16, GOLD, true);
        head.setPadding(0, dp(4), 0, dp(10));
        addC(head);
        for (int idx = 0; idx < accounts.length(); idx++) {
            JSONObject a = accounts.optJSONObject(idx);
            if (a == null) {
                continue;
            }
            String label = a.optString("label", "?");
            if (!acctVisible(label)) {
                continue;
            }
            boolean shadow = isShadowLabel(label);
            boolean stale = a.optInt("file_age_sec", 9999) > 30 || a.has("error");
            int color = label.contains("FTMO") ? VIOLET : shadow ? TEAL : GOLD;
            String avatarText = label.contains("FTMO") ? "F" : label.contains("Trend") ? "رو" : label.contains("Range") ? "رن" : label.contains("Breakout") ? "شک" : label.contains("fxOva") ? "fx" : shadow ? "ای" : "R";
            LinearLayout card = card();
            LinearLayout headerRow = row();
            headerRow.addView(avatar(avatarText, color));
            headerRow.addView(tv(displayLabel(label), 19, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
            headerRow.addView(pill(stale ? "قدیمی/قطع" : "زنده", stale ? RED : GREEN));
            boolean sessionOpen = a.optBoolean("session_open");
            headerRow.addView(pill(sessionOpen ? "سشن باز" : "سشن بسته", sessionOpen ? GREEN : GOLD));
            card.addView(headerRow);
            if (a.has("error")) {
                card.addView(tv("داده این حساب در دسترس نیست: " + a.optString("error"), 13, RED, false));
                addC(card);
                continue;
            }
            if (a.has("account_trade_expert") && !a.optBoolean("account_trade_expert", true)) {
                card.addView(tv("⚠️ هشدار گارد: معامله اکسپرت از سمت سرور/حساب بسته است؛ ورودهای EA مسدود شده‌اند.", 14, RED, true));
            }
            double floating = a.optDouble("floating_pl");
            double dayPl = a.optDouble("day_pl");
            card.addView(tv("اکوئیتی", 11, MUT, false));
            card.addView(tv("$" + fmt(a.optDouble("equity")), 32, TXT, true));
            card.addView(tv("بالانس $" + fmt(a.optDouble("balance")) + "  شروع $" + fmt(a.optDouble("start_balance")), 12, MUT, false));
            String version = a.optString("version", "");
            card.addView(tv("نسخه EA: " + (version.isEmpty() ? "۳٫۵۳" : version) + "  ریسک هر معامله: " + (label.contains("FTMO") ? "۰٫۱۵٪" : "۰٫۳۰٪") + "  ترمزها: سقف ضرر روزانه ۱٪، توقف بعد از ۲ ضرر پیاپی، کول‌داون هم‌جهت ۲۴۰ دقیقه", 12, MUT, false));
            LinearLayout kpiRow = row();
            kpiRow.addView(kpi("امروز", signed(dayPl), dayPl >= 0.0d ? GREEN : RED));
            kpiRow.addView(kpi("شناور", signed(floating), floating >= 0.0d ? GREEN : RED));
            kpiRow.addView(kpi("معامله", String.valueOf(a.optInt("trades_today")), TXT));
            kpiRow.addView(kpi("برد / باخت", a.optInt("wins_today") + " / " + a.optInt("losses_today"), TXT));
            card.addView(kpiRow);
            double dailyHeadroom = a.optDouble("prop_daily_headroom_pct");
            double totalHeadroom = a.optDouble("prop_total_headroom_pct");
            double startBalance = a.optDouble("start_balance");
            double progress = startBalance > 0.0d ? (a.optDouble("equity") - startBalance) / (startBalance * 0.1d) : 0.0d;
            if (shadow) {
                card.addView(tv(label.contains("Shadow-") ? "سبک سایه پژوهشی برای سیستم یکپارچه  معیار ارتقا: حداقل ۳۰ معامله بسته، PF بالای ۱٫۱، افت زیر ۵٪  محصول جدا نیست" : "تست سایه فوروارد ایچیموکو H1  شروع $100,000  معیار موفقیت: حداقل ۳۰ معامله بسته، PF بالای ۱٫۱، افت زیر ۵٪", 12, GOLD, true));
            } else {
                LinearLayout gaugeRow = row();
                gaugeRow.setPadding(0, dp(10), 0, dp(2));
                gaugeRow.addView(gaugeBox(dailyHeadroom / 5.0d, dailyHeadroom > 2.5d ? GREEN : dailyHeadroom > 1.25d ? GOLD : RED, fmt(dailyHeadroom) + "٪", "فاصله سقف روزانه ۵٪"));
                gaugeRow.addView(gaugeBox(totalHeadroom / 10.0d, totalHeadroom > 5.0d ? GREEN : totalHeadroom > 2.5d ? GOLD : RED, fmt(totalHeadroom) + "٪", "فاصله سقف کلی ۱۰٪"));
                gaugeRow.addView(gaugeBox(Math.max(0.0d, Math.min(1.0d, progress)), progress >= 0.0d ? GOLD : RED, fmt(100.0d * progress) + "٪", "پیشرفت هدف ۱۰٪"));
                card.addView(gaugeRow);
            }
            JSONArray recent = a.optJSONArray("recent_trades");
            if (recent != null && recent.length() > 0) {
                double[] curve = new double[recent.length() + 1];
                curve[0] = 0.0d;
                double acc = 0.0d;
                for (int i = 0; i < recent.length(); i++) {
                    JSONObject t = recent.optJSONObject(recent.length() - 1 - i);
                    acc += t != null ? t.optDouble("profit") : 0.0d;
                    curve[i + 1] = acc;
                }
                card.addView(tv("منحنی سود معاملات اخیر", 11, MUT, false));
                card.addView(new Spark(curve, acc >= 0.0d ? GREEN : RED, 56, this.animateNext));
            }
            JSONArray positions = a.optJSONArray("positions");
            if (positions != null && positions.length() > 0) {
                LinearLayout posBox = new LinearLayout(this);
                posBox.setOrientation(1);
                posBox.setBackground(round(PANEL2, 14));
                posBox.setPadding(dp(14), dp(10), dp(14), dp(10));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.setMargins(0, dp(8), 0, dp(4));
                posBox.setLayoutParams(lp);
                for (int i = 0; i < positions.length(); i++) {
                    JSONObject p = positions.optJSONObject(i);
                    if (p == null) {
                        continue;
                    }
                    posBox.addView(tv("پوزیشن باز: " + p.optString("type") + " " + fmt(p.optDouble("volume")) + " لات @ " + fmt(p.optDouble("open_price")) + "  فعلی " + fmt(p.optDouble("current_price")) + "  سود $" + fmt(p.optDouble("profit")), 13, GOLD, true));
                    posBox.addView(tv("حد ضرر " + fmt(p.optDouble("sl")) + "  حد سود " + fmt(p.optDouble("tp")) + "  بازشده " + IranTime.serverToTehran(p.optString("open_time")) + " تهران", 12, MUT, false));
                }
                card.addView(posBox);
            }
            card.addView(divider());
            card.addView(tv("اسپرد " + fmt(a.optDouble("spread_points")) + (a.has("spread_cap_points") ? "/سقف " + fmt(a.optDouble("spread_cap_points")) : "") + " پوینت  روند " + a.optString("trend") + "  RSI " + fmt(a.optDouble("rsi")) + "  ADX " + fmt(a.optDouble("adx")) + "  ATR " + fmt(a.optDouble("atr_points")) + " پوینت", 13, MUT, false));
            if (a.has("topdown_direction") || a.has("topdown_d1") || a.has("topdown_h4")) {
                card.addView(tv("فیلتر روند بالا (زنده): D1 " + a.optString("topdown_d1", "—") + "  H4 " + a.optString("topdown_h4", "—") + (a.optBoolean("topdown_blocking") ? "  ورود خلاف روند مسدود است" : ""), 12, MUT, false));
            }
            if (a.has("dxy_shadow_direction")) {
                String dir = a.optString("dxy_shadow_direction");
                card.addView(tv("شاخص دلار DXY: " + ("UP".equals(dir) ? "صعودی ↑" : "DOWN".equals(dir) ? "نزولی ↓" : "FLAT".equals(dir) ? "خنثی" : "نامشخص") + "  قیمت " + fmt(a.optDouble("dxy_shadow_price")) + "  EMA21 " + fmt(a.optDouble("dxy_shadow_ema21")) + "  EMA50 " + fmt(a.optDouble("dxy_shadow_ema50")) + ("UNKNOWN".equals(dir) ? " — فید کهنه/نامشخص، مسدود نمی‌کند" : " — فیلتر زنده با داده تازه"), 12, "UNKNOWN".equals(dir) ? GOLD : MUT, false));
            }
            if (a.has("shadow_session_bucket")) {
                card.addView(tv("سایه ساعت/نقدینگی (فقط ثبت): سشن " + a.optString("shadow_session_bucket") + "  نزدیک‌ترین سطح " + a.optString("shadow_liquidity_nearest") + " " + fmt(a.optDouble("shadow_liquidity_price")) + "  فاصله " + fmt(a.optDouble("shadow_liquidity_dist_atr")) + " ATR  همگرایی " + a.optInt("shadow_liquidity_convergence") + " سطح" + (a.optBoolean("shadow_liquidity_near_zone") ? "  داخل ناحیه" : "  خارج ناحیه") + " — جلوی ورود را نمی‌گیرد", 12, MUT, false));
            }
            card.addView(tv("روز معاملاتی (۳۰ روز اخیر): " + a.optInt("trading_days_30d") + " از حداقل ۴  سود ناخالص امروز $" + fmt(a.optDouble("gross_win_today")) + "  ضرر ناخالص $" + fmt(a.optDouble("gross_loss_today")), 13, MUT, false));
            if (a.has("expectancy_usd")) {
                double exp = a.optDouble("expectancy_usd");
                card.addView(tv("امید ریاضی هر معامله: " + signed(exp) + " دلار (" + fmt(a.optDouble("expectancy_r")) + "R)  برد " + fmt(a.optDouble("win_rate_pct")) + "٪ از " + a.optInt("expectancy_trades") + " پوزیشن بسته  سود متوسط $" + fmt(a.optDouble("avg_win")) + "  ضرر متوسط $" + fmt(a.optDouble("avg_loss")) + " — فقط سنجش، فیلتر ورود نیست", 13, exp >= 0.0d ? GREEN : RED, true));
                JSONObject splits = a.optJSONObject("splits");
                if (splits != null) {
                    String[][] keys = {{"buy", "خرید"}, {"sell", "فروش"}, {"pullback", "پولبک"}, {"breakout", "شکست"}};
                    StringBuilder sb = new StringBuilder("تفکیک امید ریاضی: ");
                    for (int i = 0; i < keys.length; i++) {
                        JSONObject sp = splits.optJSONObject(keys[i][0]);
                        if (sp == null) {
                            continue;
                        }
                        if (i > 0) {
                            sb.append("  ");
                        }
                        sb.append(keys[i][1]).append(" ").append(signed(sp.optDouble("expectancy_usd"))).append("$ (برد ").append(fmt(sp.optDouble("win_rate_pct"))).append("٪، ").append(sp.optInt("trades")).append(" معامله، PF ").append(sp.isNull("profit_factor") ? "—" : fmt(sp.optDouble("profit_factor"))).append(")");
                    }
                    card.addView(tv(sb.toString(), 12, MUT, false));
                }
                if (a.has("exp_brake_active")) {
                    boolean brake = a.optBoolean("exp_brake_active");
                    String qMode = a.optString("quality_filter_mode");
                    card.addView(tv("ترمز امید ریاضی: " + (brake ? "فعال — ورود متوقف تا بررسی" : "غیرفعال") + " (بعد از " + a.optInt("exp_brake_min_trades") + " پوزیشن بسته)  فیلتر کیفیت: " + ("live".equals(qMode) ? "زنده" : "log_only".equals(qMode) ? "سایه (فقط ثبت)" : "خاموش") + "  " + a.optString("quality_reason"), 12, brake ? RED : MUT, brake));
                }
            }
            card.addView(tv("مارجین $" + fmt(a.optDouble("margin")) + "  آزاد $" + fmt(a.optDouble("margin_free")) + "  لوریج ۱:" + a.optInt("leverage"), 13, MUT, false));
            if (recent != null && recent.length() > 0) {
                card.addView(tv("معاملات بسته اخیر", 13, TXT, true));
                for (int i = 0; i < Math.min(10, recent.length()); i++) {
                    JSONObject t = recent.optJSONObject(i);
                    if (t == null) {
                        continue;
                    }
                    double profit = t.optDouble("profit");
                    LinearLayout tradeRow = row();
                    tradeRow.setPadding(0, dp(5), 0, dp(5));
                    tradeRow.addView(tv(IranTime.serverToTehran(t.optString("time")) + " تهران  " + t.optString("type") + " " + fmt(t.optDouble("volume")) + " لات @ " + fmt(t.optDouble("price")), 12, MUT, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
                    tradeRow.addView(tv(signed(profit), 13, profit >= 0.0d ? GREEN : RED, true));
                    card.addView(tradeRow);
                }
            } else {
                card.addView(tv("معامله بسته‌ای در ۳۰ روز اخیر نیست", 12, MUT, false));
            }
            card.addView(tv("خبر " + (a.optBoolean("news_blocked") ? "مسدود" : "آزاد") + "  " + a.optString("status"), 12, MUT, false));
            addC(card);
        }
    }

    void accountCard(String str, String str2, String str3) {
        LinearLayout linearLayoutCard = card();
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.addView(tv(str + "  ", 17, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        int i = GREEN;
        linearLayoutRow.addView(pill("RUNNING", GREEN));
        linearLayoutCard.addView(linearLayoutRow);
        linearLayoutCard.addView(tv("سرور: " + str2, 13, MUT, false));
        boolean zContains = str.contains("سایه");
        linearLayoutCard.addView(tv(zContains ? "سبک سایه پژوهشی  ریسک ۰٫۳۰٪  تست فوروارد جدا از اصلی\u200cها" : str.contains("FTMO") ? "پریست: XAUUSD_FTMO  ریسک ۰٫۱۵٪ (نصف)  EA نسخه ۳٫۵۳  سشن " + IranTime.sessionWindow() + " تهران (۸:۳۰ تا ۲۲ سرور)" : "پریست: XAUUSD_FTMO  ریسک ۰٫۳۰٪  EA نسخه ۳٫۵۳  سشن " + IranTime.sessionWindow() + " تهران (۸:۳۰ تا ۲۲ سرور)", 13, MUT, false));
        String str4 = str.contains("FTMO") ? "ftmo" : str.contains("روند") ? "shadow_trend" : str.contains("رنج") ? "shadow_range" : str.contains("شکست") ? "shadow_breakout" : str.contains("fxOva") ? "shadow_fxova" : zContains ? "shadow" : "robo";
        SessionLog.Totals totals = SessionLog.totals(this, str4);
        double dFallbackStart = this.sp.getFloat(str4 + "_start", 0.0f);
        if (dFallbackStart <= 0.0d) {
            dFallbackStart = SessionLog.fallbackStart(str4);
        }
        double d = totals.days > 0 ? totals.dayPl : totalPl(str4);
        double d2 = dFallbackStart;
        String str5 = "موجودی شروع: $" + fmt(dFallbackStart) + "  سود/ضرر ثبت خودکار: $" + fmt(d) + " (" + fmt((d / dFallbackStart) * 100.0d) + "٪)  " + totals.days + " روز در دفتر سشن\u200cها";
        if (d < 0.0d) {
            i = RED;
        }
        linearLayoutCard.addView(tv(str5, 14, i, true));
        if (d2 > 0.0d && !zContains) {
            linearLayoutCard.addView(bar("مصرف سقف روزانه FTMO \u200f۵٪", Math.max(0.0d, -worstDay(str4)) / (0.05d * d2)));
            linearLayoutCard.addView(bar("مصرف سقف کلی FTMO \u200f۱۰٪", Math.max(0.0d, -d) / (d2 * 0.1d)));
        }
        addC(linearLayoutCard);
    }

    void home() {
        JSONObject jSONObjectOptJSONObject;
        heroGold();
        heroPl();
        addC(sectionHead("حساب\u200cها", "وضعیت زنده"));
        liveCards();
        nightlyCard();
        LinearLayout linearLayoutCard = card();
        linearLayoutCard.addView(tv("تست فوروارد ۱۴ روزه", 17, TXT, true));
        linearLayoutCard.addView(tv("شروع: دوشنبه ۲۱ دسامبر ۲۰۲۶  داوری نهایی: ۳ ژانویه ۲۰۲۷", 13, MUT, false));
        linearLayoutCard.addView(tv("معیار قبولی: فاکتور سود بالای ۱٫۱، افت زیر ۵٪، بدترین روز بهتر از \u200e-۳٫۵٪، حداقل ۵۰ معامله", 13, MUT, false));
        SessionLog.Totals totals = SessionLog.totals(this, null);
        linearLayoutCard.addView(tv("◷ ثبت سشن کاملاً خودکار است — روز " + SessionLog.testDayNumber() + " از ۱۴  " + totals.days + " روز در دفتر  مجموع ثبت\u200cشده " + signed(totals.dayPl) + " (تب سشن\u200cها)", 13, GOLD, true));
        addC(linearLayoutCard);
        accountCard("RoboForex دمو", "RoboForex-ECN", "");
        accountCard("FTMO فری تریال", "FTMO-Demo", "");
        accountCard("سایه روند (پژوهشی)", "RoboForex-ECN", "");
        accountCard("سایه رنج (پژوهشی)", "RoboForex-ECN", "");
        accountCard("سایه شکست (پژوهشی)", "RoboForex-ECN", "");
        accountCard("سایه fxOva (پژوهشی)", "RoboForex-ECN", "");
        checklistSummaryCard();
        JSONObject jSONObject = this.live;
        if (jSONObject != null && (jSONObjectOptJSONObject = jSONObject.optJSONObject("health")) != null && !jSONObjectOptJSONObject.has("error")) {
            LinearLayout linearLayoutCard2 = card();
            linearLayoutCard2.addView(tv("سلامت سرور VPS", 16, TXT, true));
            linearLayoutCard2.addView(tv("پردازنده " + jSONObjectOptJSONObject.optInt("cpu_pct") + "٪  RAM آزاد " + jSONObjectOptJSONObject.optInt("ram_free_mb") + " از " + jSONObjectOptJSONObject.optInt("ram_total_mb") + " مگابایت", 13, MUT, false));
            linearLayoutCard2.addView(tv("دیسک آزاد " + fmt(jSONObjectOptJSONObject.optDouble("disk_free_gb")) + " گیگابایت  آپتایم " + fmt(jSONObjectOptJSONObject.optDouble("uptime_h")) + " ساعت", 13, MUT, false));
            addC(linearLayoutCard2);
        }
    }

    List<String[]> logs(String str) {
        ArrayList arrayList = new ArrayList();
        String string = this.sp.getString(str + "_logs", "");
        if (!string.isEmpty()) {
            for (String str2 : string.split("\n")) {
                arrayList.add(str2.split("\\|"));
            }
        }
        return arrayList;
    }

    double totalPl(String str) {
        double d = 0.0d;
        for (String[] strArr : logs(str)) {
            if (strArr.length > 1) {
                try {
                    d += Double.parseDouble(strArr[1]);
                } catch (Exception e) {
                }
            }
        }
        return d;
    }

    double worstDay(String str) {
        double dMin = 0.0d;
        for (String[] strArr : logs(str)) {
            if (strArr.length > 1) {
                try {
                    dMin = Math.min(dMin, Double.parseDouble(strArr[1]));
                } catch (Exception e) {
                }
            }
        }
        return dMin;
    }

    static class Chk {
        String detail;
        String group;
        String manualKey;
        int status;
        String title;
        String value;

        Chk(String str, String str2, int i, String str3, String str4) {
            this.group = str;
            this.title = str2;
            this.status = i;
            this.value = str3;
            this.detail = str4;
        }
    }

    String tehranToday() {
        return LocalDate.now(IranTime.TEHRAN).toString();
    }

    List<JSONObject> accountsList() {
        JSONArray jSONArrayOptJSONArray;
        ArrayList arrayList = new ArrayList();
        JSONObject jSONObject = this.live;
        if (jSONObject != null && (jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts")) != null) {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    arrayList.add(jSONObjectOptJSONObject);
                }
            }
        }
        return arrayList;
    }

    /*  JADX ERROR: JadxRuntimeException in pass: ModVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't remove SSA var: r15v4 com.molido.eamanager.MainActivity$Chk, still in use, count: 2, list:
          (r15v4 com.molido.eamanager.MainActivity$Chk) from 0x086e: MOVE (r21v2 com.molido.eamanager.MainActivity$Chk) = (r15v4 com.molido.eamanager.MainActivity$Chk)
          (r15v4 com.molido.eamanager.MainActivity$Chk) from 0x086b: MOVE (r21v4 com.molido.eamanager.MainActivity$Chk) = (r15v4 com.molido.eamanager.MainActivity$Chk)
        	at jadx.core.utils.InsnRemover.removeSsaVar(InsnRemover.java:162)
        	at jadx.core.utils.InsnRemover.unbindResult(InsnRemover.java:127)
        	at jadx.core.utils.InsnRemover.unbindInsn(InsnRemover.java:91)
        	at jadx.core.utils.InsnRemover.addAndUnbind(InsnRemover.java:57)
        	at jadx.core.dex.visitors.ModVisitor.removeStep(ModVisitor.java:463)
        	at jadx.core.dex.visitors.ModVisitor.visit(ModVisitor.java:97)
        */
    /* JADX WARN: Type inference failed for: r2v36, types: [com.molido.eamanager.MainActivity$4] */
   List<Chk> buildChecklist() {
      ArrayList var32 = new ArrayList();
      List var25 = this.accountsList();
      String var24 = "ریسک و حاشیه امن FTMO";
      String var26 = "بازار و سشن (وقت ایران)";
      if (this.live == null) {
         String var22 = this.liveError;
         byte var13;
         if (var22 != null) {
            var13 = 2;
         } else {
            var13 = 4;
         }

         String var21;
         if (var22 != null) {
            var21 = "قطع";
         } else {
            var21 = "در حال اتصال…";
         }

         if (var22 != null) {
            var22 = "داده زنده نمی\u200cرسد: " + var22 + ". اینترنت گوشی و سرور VPS را بررسی کن؛ هشدار قطعی هم خودکار می\u200cآید.";
         } else {
            var22 = "در حال دریافت اولین داده از سرور.";
         }

         var32.add(new Chk("سرور و ترمینال\u200cها", "اتصال به سرور وضعیت", var13, var21, var22));
      } else {
         long var19;
         if (this.liveAt > 0L) {
            var19 = (System.currentTimeMillis() - this.liveAt) / 1000L;
         } else {
            var19 = 0L;
         }

         long var238;
         int var14 = (var238 = var19 - 30L) == 0L ? 0 : (var238 < 0L ? -1 : 1);
         byte var61;
         if (var14 <= 0) {
            var61 = 0;
         } else {
            var61 = 1;
         }

         String var116;
         if (var14 <= 0) {
            var116 = "متصل و زنده";
         } else {
            var116 = "داده قدیمی";
         }

         var32.add(
            new Chk(
               "سرور و ترمینال\u200cها",
               "اتصال به سرور وضعیت",
               var61,
               var116,
               "وضعیت هر شش حساب (دو اصلی و چهار سایه) به\u200cصورت زنده از VPS می\u200cرسد. قدیمی\u200cشدن داده یعنی اتصال گوشی یا سرور مشکل دارد."
            )
         );
         JSONObject var117 = this.live.optJSONObject("health");
         if (var117 != null && !var117.has("error")) {
            int var15 = var117.optInt("cpu_pct");
            var14 = var117.optInt("ram_free_mb");
            if (var15 >= 90 || var14 < 300) {
               var61 = 2;
            } else if (var15 < 70 && var14 >= 700) {
               var61 = 0;
            } else {
               var61 = 1;
            }

            var116 = this.fmt(var117.optDouble("disk_free_gb"));
            var32.add(
               new Chk(
                  "سرور و ترمینال\u200cها",
                  "سلامت سرور VPS",
                  var61,
                  "پردازنده " + var15 + "٪  RAM آزاد " + var14 + " مگابایت  دیسک آزاد " + var116 + " گیگابایت",
                  "سرور سبک نگه داشته شده تا ترمینال\u200cها کند نشوند. پردازنده بالای ۹۰٪ یا RAM آزاد زیر ۳۰۰ مگابایت یعنی خطر کندی/قطعی ترمینال."
               )
            );
         }
      }

      String var119 = "error";
      Iterator var23 = var25.iterator();

      while (true) {
         boolean var17 = var23.hasNext();
         String var28 = "label";
         if (!var17) {
            String var165 = "";
            String var198 = " تهران";
            Iterator var206 = var25.iterator();
            String var138 = var119;
            var119 = var165;
            String var166 = var28;
            Iterator var201 = var206;

            while (var201.hasNext()) {
               JSONObject var228 = (JSONObject)var201.next();
               if (!var228.has(var138) && !var228.optString(var166).contains("Shadow")) {
                  String var220 = var228.optString(var166, "?");
                  double var35 = var228.optDouble("prop_daily_headroom_pct");
                  double var46 = var228.optDouble("prop_total_headroom_pct");
                  String var233 = "فاصله تا سقف ضرر روزانه — " + var220;
                  byte var69;
                  if (var35 > 2.5) {
                     var69 = 0;
                  } else if (var35 > 1.25) {
                     var69 = 1;
                  } else {
                     var69 = 2;
                  }

                  String var207 = this.fmt(var35);
                  var32.add(
                     new Chk(
                        var24,
                        var233,
                        var69,
                        var207 + "٪ از سقف ۵٪",
                        "توقف ورود داخلی اکسپرت در ضرر روزانه ۳٫۵٪ و توقف سخت در ۴٪ است؛ سقف FTMO پنج درصد است. زیر ۲٪ هشدار گوشی می\u200cآید."
                     )
                  );
                  var233 = "فاصله تا سقف ضرر کلی — " + var220;
                  if (var46 > 5.0) {
                     var69 = 0;
                  } else if (var46 > 2.5) {
                     var69 = 1;
                  } else {
                     var69 = 2;
                  }

                  String var208 = this.fmt(var46);
                  var32.add(
                     new Chk(var24, var233, var69, var208 + "٪ از سقف ۱۰٪", "کف داخلی اکسپرت ۸٪ و سقف کلی FTMO ده درصد ثابت از سرمایه اولیه است.")
                  );
                  int var92 = var228.optInt("consecutive_losses");
                  String var209 = "ضررهای پیاپی — " + var220;
                  if (var92 < 2) {
                     var69 = 0;
                  } else if (var92 == 2) {
                     var69 = 1;
                  } else {
                     var69 = 2;
                  }

                  var32.add(
                     new Chk(
                        var24, var209, var69, var92 + " از سقف ۳", "بعد از ۳ ضرر پیاپی اکسپرت متوقف و ۳۰ دقیقه استراحت می\u200cکند تا از روز بد جلوگیری شود."
                     )
                  );
                  var92 = var228.optInt("trades_today");
                  String var34 = "معامله\u200cهای امروز — " + var220;
                  if (var92 < 6) {
                     var69 = 0;
                  } else {
                     var69 = 1;
                  }

                  var233 = var92 + " از سقف ۸";
                  String var210;
                  if (var92 >= 8) {
                     var210 = "سقف روزانه ۸ معامله پر شده؛ امروز ورود تازه\u200cای نیست (محافظ سقف درخواست سرور FTMO).";
                  } else {
                     var210 = "سقف روزانه ۸ معامله است؛ نزدیک\u200cشدن به آن یعنی روز پرمعامله\u200cای بوده.";
                  }

                  var32.add(new Chk(var24, var34, var69, var233, var210));
                  var92 = var228.optInt("positions_count");
                  var233 = "پوزیشن باز — " + var220;
                  if (var92 <= 1) {
                     var69 = 0;
                  } else {
                     var69 = 2;
                  }

                  String var212;
                  if (var92 > 0) {
                     String var211 = this.signed(var228.optDouble("floating_pl"));
                     var212 = "  شناور " + var211;
                  } else {
                     var212 = var119;
                  }

                  var32.add(
                     new Chk(
                        var24,
                        var233,
                        var69,
                        var92 + " پوزیشن" + var212,
                        "حداکثر ۱ پوزیشن هم\u200cزمان مجاز است؛ بیشتر از آن یعنی خطای جدی و باید فوراً بررسی شود."
                     )
                  );
                  var35 = var228.optDouble("balance");
                  var46 = var228.optDouble("day_pl");
                  var35 -= var46;
                  if (var35 > 0.0) {
                     var35 = var46 / var35 * 100.0;
                  } else {
                     var35 = 0.0;
                  }

                  var220 = "سود/ضرر امروز — " + var220;
                  if (var35 > -1.0) {
                     var69 = 0;
                  } else if (var35 > -2.5) {
                     var69 = 1;
                  } else {
                     var69 = 2;
                  }

                  String var229 = this.signed(var46);
                  String var213 = this.fmt(var35);
                  var32.add(
                     new Chk(
                        var24,
                        var220,
                        var69,
                        var229 + " (" + var213 + "٪)",
                        "عبور ضرر روزانه از \u200e-۱٪/\u200e-۲٪/\u200e-۳٪ هشدار گوشی دارد. معیار داوری تست: هیچ روزی بدتر از \u200e-۳٫۵٪ نباشد."
                     )
                  );
               }
            }

            var28 = var166;
            LocalDateTime var139 = LocalDateTime.now(IranTime.TEHRAN);
            int var103 = var139.getHour() * 60 + var139.getMinute();
            int var95 = IranTime.offsetMin;
            int var16 = IranTime.offsetMin;
            DayOfWeek var140 = var139.getDayOfWeek();
            boolean var75;
            if (var140 != DayOfWeek.SATURDAY && var140 != DayOfWeek.SUNDAY) {
               var75 = true;
            } else {
               var75 = false;
            }

            byte var96;
            if (var75 && var103 >= var95 + 600 && var103 < var16 + 1320) {
               var96 = 1;
            } else {
               var96 = 0;
            }

            var138 = IranTime.sessionWindow();
            String var167 = IranTime.nowHms().substring(0, 5);
            String var168 = var138 + " تهران  الان " + var167;
            var138 = IranTime.countdown();
            var32.add(new Chk(var26, "پنجره سشن اکسپرت", var96 ^ 1, var168, var138 + ". بیرون این پنجره معامله\u200cای انجام نمی\u200cشود."));
            boolean var97b;
            int var97 = 0;
            if (var75 && var103 >= IranTime.offsetMin + 600 && var103 < IranTime.offsetMin + 720) {
               var97b = true;
            } else {
               var97b = false;
            }

            if (var75 && var103 >= IranTime.offsetMin + 900 && var103 < IranTime.offsetMin + 1140) {
               var75 = true;
            } else {
               var75 = false;
            }

            int var104;
            if (!var97b && !var75) {
               var104 = 1;
            } else {
               var104 = 0;
            }

            String var169 = IranTime.londonWindow();
            var24 = IranTime.newYorkWindow();
            if (var97b) {
               var138 = "  الان لندن فعال";
            } else if (var75) {
               var138 = "  الان نیویورک فعال";
            } else {
               var138 = "  الان هیچ\u200cکدام";
            }

            var32.add(
               new Chk(
                  var26,
                  "پنجره\u200cهای فعال بازار",
                  var104,
                  "لندن " + var169 + "  نیویورک " + var24 + var198 + var138,
                  "بهترین نقدینگی طلا در بازشدن لندن و هم\u200cپوشانی لندن–نیویورک است. سشن آسیا برای این اسکلپر مناسب نیست."
               )
            );
            JSONObject var144 = this.intel;
            double var39 = 999.0;
            String var171;
            if (var144 != null) {
               JSONObject var180 = var144.optJSONObject("sources");
               JSONObject var145 = this.intel.optJSONObject("summary_fa");
               String var170;
               if (var145 != null) {
                  var170 = var145.optString("risk_fa");
                  var138 = var145.optString("risk_level");
               } else {
                  var138 = null;
                  var170 = null;
               }

               JSONObject var181;
               if (var180 != null) {
                  var181 = var180.optJSONObject("calendar");
               } else {
                  var181 = null;
               }

               JSONArray var222;
               if (var181 != null) {
                  var222 = var181.optJSONArray("events");
               } else {
                  var222 = null;
               }

               if (var222 != null) {
                  int var75i = 0;
                  var24 = null;

                  while (var75i < var222.length()) {
                     JSONObject var237 = var222.optJSONObject(var75i);
                     double var48;
                     String var230;
                     if (var237 != null) {
                        if (!"High".equals(var237.optString("impact"))) {
                           var48 = var39;
                           var230 = var24;
                        } else {
                           double var53 = var237.optDouble("in_hours", 999.0);
                           var48 = var39;
                           var230 = var24;
                           if (var53 >= -0.5) {
                              var48 = var39;
                              var230 = var24;
                              if (var53 < var39) {
                                 var24 = var237.optString("title");
                                 var230 = IranTime.utcToTehran(var237.optString("time_utc"));
                                 var230 = var24 + " — " + var230 + var198;
                                 var48 = var53;
                              }
                           }
                        }
                     } else {
                        var230 = var24;
                        var48 = var39;
                     }

                     var75i++;
                     var39 = var48;
                     var24 = var230;
                  }

                  var138 = var170;
                  var171 = var138;
               } else {
                  var138 = var170;
                  Object var224 = null;
                  var171 = var138;
                  var24 = (String)var224;
               }
            } else {
               var138 = null;
               var171 = null;
               var24 = null;
            }

            if (this.intel == null) {
               if (this.intelError != null) {
                  var138 = "اطلاعات بازار در دسترس نیست";
               } else {
                  var138 = "در حال دریافت…";
               }

               var32.add(
                  new Chk(
                     var26, "خبر پراثر بعدی و ریسک بازار", 4, var138, "تقویم خبر و ریسک بازار از سرور گرفته می\u200cشود؛ تب بازار جزئیات کامل دارد."
                  )
               );
            } else {
               byte var78;
               if (var24 != null && var39 <= 2.0) {
                  var78 = 1;
               } else {
                  var78 = 0;
               }

               if (var24 == null) {
                  var24 = "در ۴۸ ساعت آینده نیست";
               } else {
                  String var225 = this.fmt(Math.max(0.0, var39));
                  var24 = var24 + " (حدود " + var225 + " ساعت دیگر)";
               }

               MainActivity.Chk var186 = new Chk(
                  var26, "خبر پراثر بعدی", var78, var24, "ورود اکسپرت ۳۰ دقیقه قبل/بعد خبر پراثر دلاری متوقف و پوزیشن ۵ دقیقه قبل بسته می\u200cشود."
               );
               var32.add(var186);
               if (var138 != null && !var138.isEmpty()) {
                  var32.add(
                     new Chk(
                        var26,
                        "سطح ریسک خبر بازار",
                        "high".equals(var171) ? 1 : 0,
                        "ریسک " + var138,
                        "ارزیابی مشورتی سیستم هوش بازار است و روی اکسپرت در دوره تست اثری ندارد؛ جزئیات در تب بازار."
                     )
                  );
               }
            }

            LocalDate var149 = LocalDate.of(2026, 12, 21);
            LocalDate var172 = LocalDate.now(IranTime.TEHRAN);
            long var112 = ChronoUnit.DAYS.between(var149, var172) + 1L;
            long var239;
            var97 = (var239 = var112 - 1L) == 0L ? 0 : (var239 < 0L ? -1 : 1);
            int var79;
            if (var97 >= 0 && var112 <= 14L) {
               var79 = 0;
            } else {
               var79 = 1;
            }

            if (var97 < 0) {
               var138 = "هنوز شروع نشده";
            } else {
               var112 = Math.min(var112, 14L);
               var138 = "روز " + var112 + " از ۱۴";
            }

            var32.add(
               new Chk(
                  "پیشرفت تست ۱۴ روزه",
                  "روز تست",
                  var79,
                  var138,
                  "تست فوروارد از دوشنبه ۲۱ دسامبر ۲۰۲۶ تا داوری نهایی ۳ ژانویه ۲۰۲۷ است؛ تنظیمات در این دوره عوض نمی\u200cشود."
               )
            );
            Iterator var151 = var25.iterator();
            double var54 = 0.0;
            var79 = 0;
            var97 = 0;
            var39 = 0.0;
            double var49 = 0.0;
            String var173 = var138;

            while (var151.hasNext()) {
               JSONObject var195 = (JSONObject)var151.next();
               if (!var195.has(var173) && !var195.optString(var28).contains("Shadow")) {
                  var79 = Math.max(var79, var195.optInt("trading_days_30d"));
                  JSONArray var187 = var195.optJSONArray("recent_trades");
                  double var56;
                  if (var187 == null) {
                     var56 = var49;
                     var49 = var39;
                  } else {
                     var104 = var97 + var187.length();
                     var97 = 0;
                     var39 = var49;

                     for (var49 = var39; var97 < var187.length(); var97++) {
                        JSONObject var215 = var187.optJSONObject(var97);
                        if (var215 != null) {
                           var56 = var215.optDouble("profit");
                           if (var56 >= 0.0) {
                              var39 += var56;
                           } else {
                              var49 += -var56;
                           }
                        }
                     }

                     var97 = var104;
                     var56 = var39;
                  }

                  double var11 = var195.optDouble("start_balance");
                  double var9 = var195.optDouble("equity");
                  var39 = var54;
                  if (var11 > 0.0) {
                     var39 = Math.max(var54, Math.max(0.0, (var11 - var9) / var11 * 100.0));
                  }

                  var54 = var39;
                  var39 = var49;
                  var49 = var56;
               }
            }

            int var106;
            if (var79 >= 4) {
               var106 = 0;
            } else {
               var106 = 1;
            }

            var32.add(
               new Chk(
                  "پیشرفت تست ۱۴ روزه",
                  "روزهای معاملاتی",
                  var106,
                  var79 + " روز (حداقل لازم هر مرحله FTMO: \u200f۴)",
                  "حداقل ۴ روز معاملاتی برای هر مرحله چالش لازم است؛ این عدد از معاملات واقعی ۳۰ روز اخیر حساب می\u200cشود."
               )
            );
            byte var81;
            if (var97 >= 50) {
               var81 = 0;
            } else {
               var81 = 1;
            }

            var32.add(
               new Chk(
                  "پیشرفت تست ۱۴ روزه",
                  "تعداد معامله برای داوری",
                  var81,
                  var97 + " معامله بسته اخیر از حداقل ۵۰",
                  "معیار قبولی تست حداقل ۵۰ معامله است تا نتیجه از نظر آماری معنا داشته باشد. عدد دقیق نهایی در گزارش داوری می\u200cآید."
               )
            );
            if (var97 >= 5 && var39 > 0.0) {
               var39 = var49 / var39;
               if (var39 > 1.1) {
                  var81 = 0;
               } else if (var39 >= 0.95) {
                  var81 = 1;
               } else {
                  var81 = 2;
               }

               var138 = this.fmt(var39);
               var24 = var138 + " (معیار قبولی: بالای ۱٫۱)";
               if (var97 < 20) {
                  var138 = "نمونه هنوز کوچک است؛ این عدد تا رسیدن به ۵۰ معامله فقط نشانه اولیه است، نه حکم نهایی.";
               } else {
                  var138 = "فاکتور سود = سود ناخالص ÷ ضرر ناخالص معاملات بسته اخیر هر حساب.";
               }

               var32.add(new Chk("پیشرفت تست ۱۴ روزه", "فاکتور سود (معاملات اخیر)", var81, var24, var138));
            } else {
               var32.add(
                  new Chk(
                     "پیشرفت تست ۱۴ روزه",
                     "فاکتور سود (معاملات اخیر)",
                     4,
                     "نمونه کافی نیست (" + var97 + " معامله)",
                     "برای قضاوت فاکتور سود حداقل چند معامله بسته لازم است؛ معیار قبولی بالای ۱٫۱ است."
                  )
               );
            }

            Iterator var154 = var25.iterator();
            byte var83 = 0;
            double var59 = 0.0;
            var97 = 0;
            double var57 = 0.0;
            var49 = 0.0;
            var39 = 0.0;
            var24 = var28;

            while (var154.hasNext()) {
               JSONObject var193 = (JSONObject)var154.next();
               if (!var193.has(var173) && !var193.optString(var24).contains("Shadow") && var193.has("expectancy_trades")) {
                  var97 += var193.optInt("expectancy_trades");
                  var59 += var193.optInt("expectancy_wins");
                  var49 += var193.optInt("expectancy_losses");
                  var57 += var193.optDouble("gross_win_all");
                  var39 += var193.optDouble("gross_loss_all");
                  var83 = 1;
               }
            }

            if (var83 != 0 && var97 > 0) {
               double var60 = var59 / var97;
               if (var59 > 0.0) {
                  var57 /= var59;
               } else {
                  var57 = 0.0;
               }

               if (var49 > 0.0) {
                  var39 /= var49;
               } else {
                  var39 = 0.0;
               }

               var49 = var60 * var57 - (1.0 - var60) * var39;
               if (var97 < 20) {
                  var83 = 1;
               } else if (var49 > 0.0) {
                  var83 = 0;
               } else {
                  var83 = 2;
               }

               String var174 = this.signed(var49);
               var24 = this.fmt(var60 * 100.0);
               var138 = this.fmt(var57);
               String var194 = this.fmt(var39);
               var32.add(
                  new Chk(
                     "پیشرفت تست ۱۴ روزه",
                     "امید ریاضی هر معامله",
                     var83,
                     var174 + " دلار  برد " + var24 + "٪  سود متوسط $" + var138 + "  ضرر متوسط $" + var194 + " (" + var97 + " پوزیشن)",
                     "فرمول: درصد برد × سود متوسط − درصد باخت × ضرر متوسط. مثبت یعنی سیستم در بلندمدت سودده است. پارشال\u200cها جزو همان پوزیشن حساب می\u200cشوند. فعلاً فقط سنجش است و فیلتر ورود نیست؛ تا ۵۰ معامله حکم نهایی نیست."
                  )
               );
            } else {
               var32.add(
                  new Chk(
                     "پیشرفت تست ۱۴ روزه",
                     "امید ریاضی هر معامله",
                     4,
                     "هنوز داده\u200cای نیست",
                     "بعد از بسته\u200cشدن پوزیشن\u200cها با نسخه ۳٫۳۴ اکسپرت این عدد از فرمول درصد برد × سود متوسط − درصد باخت × ضرر متوسط حساب می\u200cشود."
                  )
               );
            }

            if (var54 < 2.5) {
               var83 = 0;
            } else if (var54 < 5.0) {
               var83 = 1;
            } else {
               var83 = 2;
            }

            var138 = this.fmt(var54);
            var32.add(
               new Chk(
                  "پیشرفت تست ۱۴ روزه",
                  "افت از سرمایه شروع",
                  var83,
                  var138 + "٪ (معیار قبولی: زیر ۵٪)",
                  "بدترین افت اکوئیتی نسبت به موجودی شروع تست در دو حساب. داوری نهایی با افت واقعی کل دوره انجام می\u200cشود."
               )
            );
            var17 = AlertEngine.notificationsAllowed(this);
            if (var17) {
               var83 = 0;
            } else {
               var83 = 2;
            }

            if (var17) {
               var138 = "داده شده";
            } else {
               var138 = "داده نشده";
            }

            String var175;
            if (var17) {
               var175 = "هشدارها و اعلام شبانه روی گوشی نمایش داده می\u200cشوند.";
            } else {
               var175 = "بدون اجازه اعلان هیچ هشداری نمی\u200cبینی؛ از تب قوانین اجازه را بده.";
            }

            var32.add(new Chk("اپ و هشدارها", "اجازه اعلان گوشی", var83, var138, var175));
            var17 = AlertEngine.enabled(this);
            var112 = this.sp.getLong("alert_last_check_ms", 0L);
            if (var17) {
               if (var112 > 0L) {
                  SimpleDateFormat sdf138 = new SimpleDateFormat("HH:mm", Locale.US);
                  sdf138.setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));
                  var138 = sdf138.format(new Date(var112));
                  var138 = "  آخرین بررسی " + var138 + var198;
               } else {
                  var138 = var119;
               }

               var138 = "روشن" + var138;
            } else {
               var138 = "خاموش";
            }

            var32.add(
               new Chk(
                  "اپ و هشدارها",
                  "هشدار خودکار",
                  var17 ? 0 : 1,
                  var138,
                  "هر حدود ۵ دقیقه: باز/بسته\u200cشدن پوزیشن، ضرر روزانه، فاصله FTMO، قطعی داده و خبر پراثر. از تب قوانین روشن/خاموش می\u200cشود."
               )
            );
            var17 = AlertEngine.nightlyEnabled(this);
            if (var17) {
               var138 = "مسلح — هر شب ۲۳:۳۵ تهران";
            } else {
               var138 = "خاموش";
            }

            var32.add(
               new Chk(
                  "اپ و هشدارها",
                  "اعلام سود و ضرر شبانه",
                  var17 ? 0 : 1,
                  var138,
                  "بعد از پایان سشن، سود و ضرر هر شش حساب با اعلان و کارت صفحه خانه اعلام می\u200cشود."
               )
            );
            SessionLog.Totals var162 = SessionLog.totals(this, null);
            JSONObject var176 = SessionLog.find(this, this.tehranToday(), "robo");
            if (var162.days > 0) {
               var83 = 0;
            } else {
               var83 = 1;
            }

            if (var162.days > 0) {
               var97 = var162.days;
               var106 = var162.finalizedDays;
               if (var176 != null) {
                  var119 = "، امروز در حال ثبت";
               }

               var119 = "فعال — " + var97 + " روز ثبت\u200cشده، " + var106 + " روز نهایی" + var119;
            } else {
               var119 = "فعال — با اولین داده زنده سشن شروع می\u200cشود";
            }

            var32.add(
               new Chk(
                  "اپ و هشدارها",
                  "ثبت خودکار سشن",
                  var83,
                  var119,
                  "بدون هیچ ورود دستی از داده زنده ثبت می\u200cشود و ساعت ۲۳:۳۵ تهران نهایی می\u200cشود. روزی که داده\u200cاش نرسد صادقانه «ثبت نشده» علامت می\u200cخورد و عددی ساخته نمی\u200cشود. دفتر کامل در تب سشن\u200cها است."
               )
            );
            if (this.updCode > this.myVersionCode()) {
               var119 = this.updName;
               var32.add(
                  new Chk(
                     "اپ و هشدارها",
                     "آپدیت اپ",
                     1,
                     "نسخه " + var119 + " آماده است",
                     "برای نصب از تب قوانین «بررسی آپدیت» را بزن؛ دانلود و هش فایل خودکار بررسی می\u200cشود."
                  )
               );
            } else {
               var112 = this.updCheckedAt;
               if (var112 > 0L) {
                  var83 = 0;
               } else {
                  var83 = 4;
               }

               if (var112 > 0L) {
                  var119 = this.myVersionName();
                  var119 = "آخرین نسخه نصب است (" + var119 + ")";
               } else {
                  var119 = "هنوز بررسی نشده";
               }

               var32.add(
                  new Chk("اپ و هشدارها", "آپدیت اپ", var83, var119, "اپ هنگام بازشدن و با دکمه تب قوانین نسخه تازه را از سرور چک می\u200cکند.")
               );
            }

            var119 = IranTime.hm(1260);
            var119 = "جمعه: بستن همه پوزیشن\u200cها ساعت " + var119 + " تهران را چک می\u200cکنم";
            String var177 = IranTime.hm(1200);
            var138 = IranTime.hm(1260);
            String[] var127 = new String[]{
               "friday",
               var119,
               "قانون فاندد FTMO: قبل از وقفه آخر هفته پوزیشن باز نمی\u200cماند؛ اکسپرت جمعه "
                  + var177
                  + " تهران ورود را متوقف و "
                  + var138
                  + " تهران همه را می\u200cبندد."
            };

            for (int var89 = 0; var89 < 4; var89++) {
               String[] var191 = new String[][]{
                  {
                        "no_manual",
                        "روی حساب\u200cهای تست معامله دستی یا اکسپرت دیگر نمی\u200cزنم",
                        "مبنای ضرر روزانه اکسپرت معاملات خودش است؛ معامله دستی محاسبه و داوری تست را خراب می\u200cکند."
                  },
                  {
                        "review",
                        "گزارش امروز را بررسی کردم",
                        "گزارش سشن و سود/ضرر شبانه را ببین؛ خطای فنی همان روز اصلاح می\u200cشود، استراتژی وسط تست عوض نمی\u200cشود."
                  },
                  var127,
                  {
                        "news_check",
                        "خبر پراثر امروز را در تب بازار دیدم",
                        "لحظه خبر بدترین زمان اسکلپ است؛ اکسپرت خودش حول خبر متوقف می\u200cشود، فقط از زمانش باخبر باش."
                  }
               }[var89];
               MainActivity.Chk var164 = new Chk("موارد دستی امروز", var191[1], 3, "دستی", var191[2]);
               String var178 = this.tehranToday();
               var24 = var191[0];
               var164.manualKey = "chk_manual_" + var178 + "_" + var24;
               var32.add(var164);
            }

            return var32;
         }

         JSONObject var27 = (JSONObject)var23.next();
         var28 = var27.optString("label", "?");
         if (var27.has(var119)) {
            String var137 = "ترمینال " + var28;
            String var197 = var27.optString(var119);
            var32.add(
               new Chk(
                  "سرور و ترمینال\u200cها", var137, 2, "خطای داده", "داده این حساب نمی\u200cرسد: " + var197 + ". ترمینال یا اکسپرت روی سرور را بررسی کن."
               )
            );
         } else {
            int var91 = var27.optInt("file_age_sec", 9999);
            String var29 = "تازگی داده " + var28;
            byte var63;
            if (var91 <= 30) {
               var63 = 0;
            } else if (var91 <= 300) {
               var63 = 1;
            } else {
               var63 = 2;
            }

            String var129;
            if (var91 <= 30) {
               var129 = "تازه و زنده";
            } else if (var91 <= 300) {
               var129 = "در حال کهنه\u200cشدن";
            } else {
               var129 = "قدیمی";
            }

            var32.add(
               new Chk(
                  "سرور و ترمینال\u200cها",
                  var29,
                  var63,
                  var129,
                  "داده اکسپرت به\u200cصورت زنده به اپ می\u200cرسد. قدیمی\u200cشدن آن یعنی ترمینال یا اکسپرت احتمالاً متوقف شده؛ هشدار گوشی هم می\u200cآید."
               )
            );
            if (var28.contains("Trend")) {
               var129 = "M15";
            } else if (var28.contains("Ichi")) {
               var129 = "H1";
            } else {
               var129 = "M5";
            }

            int var64;
            if (var27.optString("symbol").equals("XAUUSD") && var27.optString("timeframe").contains(var129) && !var27.optString("version").isEmpty()) {
               var64 = 1;
            } else {
               var64 = 0;
            }

            var29 = "اکسپرت روی چارت " + var28;
            if (var64 != 0) {
               var64 = 0;
            } else {
               var64 = 2;
            }

            String var31 = var27.optString("version");
            String var30 = var27.optString("symbol");
            String var33 = var27.optString("timeframe").replace("PERIOD_", "");
            var31 = "نسخه " + var31 + "  " + var30 + " " + var33;
            var30 = var27.optString("status");
            var32.add(
               new Chk(
                  "سرور و ترمینال\u200cها", var29, var64, var31, "اکسپرت باید روی XAUUSD تایم\u200cفریم " + var129 + " لود باشد. وضعیت فعلی اکسپرت: " + var30
               )
            );
            boolean var108 = var27.optBoolean("session_open");
            boolean var18 = var27.optBoolean("paused");
            var29 = "سشن و آمادگی ورود " + var28;
            if (var18) {
               var64 = 2;
            } else {
               var64 = 0;
            }

            if (var18) {
               var129 = "متوقف (paused)";
            } else if (var108) {
               var129 = "سشن باز — آماده ورود";
            } else {
               var129 = IranTime.hm(600);
               var129 = "سشن بسته — منتظر " + var129 + " تهران";
            }

            var30 = IranTime.sessionWindow();
            var32.add(
               new Chk(
                  "سرور و ترمینال\u200cها",
                  var29,
                  var64,
                  var129,
                  "سشن اکسپرت " + var30 + " تهران است (۸:۳۰ تا ۲۲ ساعت سرور). بیرون سشن ورود نمی\u200cگیرد و این طبیعی است."
               )
            );
            double var1 = var27.optDouble("spread_points");
            double var3 = var27.optDouble("atr_points");
            double var5 = SessionLog.spreadCap(var3);
            var29 = "اسپرد " + var28;
            if (var1 <= 50.0) {
               var64 = 0;
            } else if (var1 <= 60.0) {
               var64 = 1;
            } else {
               var64 = 2;
            }

            var30 = this.fmt(var1);
            var129 = this.fmt(var5);
            var33 = var30 + " پوینت (سقف ورود فعلی " + var129 + " پوینت)";
            var30 = this.fmt(var3);
            var31 = this.fmt(var5);
            if (var1 <= var5) {
               var129 = "اسپرد زیر سقف فعلی است و ورود ممکن است.";
            } else {
               var129 = this.fmt(var5);
               var129 = "اسپرد بالای سقف فعلی است؛ اکسپرت تا پایین\u200cآمدن اسپرد زیر "
                  + var129
                  + " پوینت ورود نمی\u200cگیرد. این محافظ هزینه معامله است، نه خطا.";
            }

            var32.add(
               new Chk(
                  "سرور و ترمینال\u200cها",
                  var29,
                  var64,
                  var33,
                  "سقف اسپرد در نسخه ۳٫۳۲ اکسپرت نسبی است: کمینه ۵۰ و بیشینه ۶۰ پوینت، و بین این دو برابر ۱۲٪ ATR (الان ATR "
                     + var30
                     + " پوینت، پس سقف دقیق الان "
                     + var31
                     + " پوینت است). "
                     + var129
                     + " این سقف برای حساب دمو تنظیم شده (اسپرد دمو FTMO حدود ۳۹ تا ۴۸ پوینت است، درحالی\u200cکه حساب واقعی/چلنج حدود ۱۲ تا ۲۵ پوینت) و برای چلنج باید دوباره بازبینی شود."
               )
            );
            var64 = var27.optBoolean("news_blocked") ? 1 : 0;
            var28 = "وضعیت خبر " + var28;
            if (var64 != 0) {
               var129 = "ورود حول خبر متوقف";
            } else {
               var129 = "خبر آزاد";
            }

            String var196;
            if (var64 != 0) {
               var196 = "خبر پراثر دلاری نزدیک است؛ ورود ۳۰ دقیقه قبل/بعد متوقف و پوزیشن ۵ دقیقه قبل بسته می\u200cشود (قانون فاندد FTMO).";
            } else {
               var196 = "خبر پراثر در پنجره مسدود نیست؛ ورود طبق سیگنال ممکن است.";
            }

            var32.add(new Chk("سرور و ترمینال\u200cها", var28, var64, var129, var196));
         }
      }
   }

    int chkColor(int i) {
        return i == 0 ? GREEN : i == 1 ? GOLD : i == 2 ? RED : MUT;
    }

    String chkIcon(int i) {
        return i == 0 ? "✓" : i == 1 ? "!" : i == 2 ? "✕" : i == 3 ? "✎" : "…";
    }

    double chkScore(List<Chk> list, int[] iArr) {
        int i = 0;
        double d = 0.0d;
        for (Chk chk : list) {
            int i2 = chk.status;
            iArr[i2] = iArr[i2] + 1;
            if (chk.status != 3) {
                i++;
                d += chk.status == 0 ? 1.0d : chk.status == 1 ? 0.5d : 0.0d;
            }
        }
        if (i > 0) {
            return d / i;
        }
        return 0.0d;
    }

    void checklistSummaryCard() {
        int i;
        int i2;
        int[] iArr = new int[5];
        double dChkScore = chkScore(buildChecklist(), iArr);
        LinearLayout linearLayoutCard = card();
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.addView(tv("✓ چک\u200cلیست هوشمند", 17, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        int i3 = iArr[2];
        String str = i3 > 0 ? "نیازمند توجه" : iArr[1] > 0 ? "چند هشدار" : "همه سالم";
        if (i3 > 0) {
            i = RED;
        } else {
            i = iArr[1] > 0 ? GOLD : GREEN;
        }
        linearLayoutRow.addView(pill(str, i));
        linearLayoutCard.addView(linearLayoutRow);
        LinearLayout linearLayoutRow2 = row();
        linearLayoutRow2.setPadding(0, dp(8), 0, dp(2));
        if (dChkScore >= 0.85d) {
            i2 = GREEN;
        } else {
            i2 = dChkScore >= 0.6d ? GOLD : RED;
        }
        linearLayoutRow2.addView(gaugeBox(dChkScore, i2, fmt(dChkScore * 100.0d) + "٪", "آمادگی کلی"));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(12), 0, 0, 0);
        linearLayout.addView(tv("✓ سالم: " + iArr[0] + "   ! هشدار: " + iArr[1] + "   ✕ خطا: " + iArr[2], 14, TXT, true));
        linearLayout.addView(tv("از داده زنده هر شش حساب، بازار و وضعیت اپ خودکار سنجیده می\u200cشود؛ موارد دستی جدا هستند.", 12, MUT, false));
        Button buttonBtn = btn("بازکردن چک\u200cلیست کامل", true);
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda57
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) throws NumberFormatException {
                MainActivity.this.lambda$checklistSummaryCard$27(view);
            }
        });
        linearLayout.addView(buttonBtn);
        linearLayoutRow2.addView(linearLayout, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutCard.addView(linearLayoutRow2);
        addC(linearLayoutCard);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checklistSummaryCard$27(View view) throws NumberFormatException {
        this.tab = "check";
        this.sp.edit().putString("tab", this.tab).apply();
        this.animateNext = true;
        lambda$checkUpdate$10();
        this.scroll.post(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$checklistSummaryCard$26();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checklistSummaryCard$26() {
        this.scroll.scrollTo(0, 0);
    }

    JSONObject accountByLabel(String str) {
        JSONArray jSONArrayOptJSONArray;
        JSONObject jSONObject = this.live;
        if (jSONObject != null && (jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts")) != null) {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null && str.equals(jSONObjectOptJSONObject.optString("label"))) {
                    return jSONObjectOptJSONObject;
                }
            }
        }
        return null;
    }

    String httpPost(String str, String str2, String str3) throws Exception {
        String str4 = this.goodBase;
        if (str4 == null) {
            str4 = "https://152.228.145.31";
        }
        String str5 = str4.equals("https://152.228.145.31") ? "http://152.228.145.31:18741" : "https://152.228.145.31";
        try {
            String strHttpPostBase = httpPostBase(str4, str, str2, str3);
            this.goodBase = str4;
            return strHttpPostBase;
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().startsWith("HTTP")) {
                throw e;
            }
            String strHttpPostBase2 = httpPostBase(str5, str, str2, str3);
            this.goodBase = str5;
            return strHttpPostBase2;
        }
    }

    String httpPostBase(String str, String str2, String str3, String str4) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str + str2).openConnection();
        httpURLConnection.setConnectTimeout(3000);
        httpURLConnection.setReadTimeout(6000);
        httpURLConnection.setRequestMethod("POST");
        httpURLConnection.setDoOutput(true);
        httpURLConnection.setRequestProperty("Authorization", "Bearer a72YRtT5sKLjdNHweqS4Kk5qG5BI0P2MjqVjm9Qlvk");
        httpURLConnection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (str4 != null) {
            httpURLConnection.setRequestProperty("X-Trade-Pin", str4);
        }
        OutputStream outputStream = httpURLConnection.getOutputStream();
        outputStream.write(str3.getBytes("UTF-8"));
        outputStream.close();
        int responseCode = httpURLConnection.getResponseCode();
        InputStream inputStream = responseCode == 200 ? httpURLConnection.getInputStream() : httpURLConnection.getErrorStream();
        StringBuilder sb = new StringBuilder();
        byte[] bArr = new byte[8192];
        if (inputStream != null) {
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                sb.append(new String(bArr, 0, i, "UTF-8"));
            }
            inputStream.close();
        }
        if (responseCode != 200) {
            String string = sb.toString();
            try {
                JSONObject jSONObject = new JSONObject(string);
                string = jSONObject.optString("message", jSONObject.optString("error", string));
            } catch (Exception e) {
            }
            throw new Exception("HTTP " + responseCode + ": " + string);
        }
        return sb.toString();
    }

    void manualTab() {
        float f;
        addC(sectionHead("معامله دستی", "خرید و فروش مستقیم روی متا"));
        LinearLayout linearLayoutCard = card();
        linearLayoutCard.addView(tv("فقط RoboForex و FTMO؛ سایه\u200cها برای معامله دستی بسته\u200cاند. حد ضرر اجباری است، سقف حجم ۰٫۲۰ لات و هم\u200cزمان فقط یک پوزیشن دستی. تا پوزیشن دستی باز است ورود تازه EA متوقف می\u200cشود.", 12, RED, true));
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.setBackground(round(SEGTRACK, 10));
        linearLayoutRow.setPadding(dp(3), dp(3), dp(3), dp(3));
        String[][] strArr = {new String[]{"robo", "RoboForex"}, new String[]{"ftmo", "FTMO"}};
        int i = 0;
        int i2 = 0;
        while (true) {
            f = 1.0f;
            int i3 = MUT;
            if (i2 >= 2) {
                break;
            }
            final String[] strArr2 = strArr[i2];
            boolean zEquals = this.manualAcct.equals(strArr2[0]);
            Button button = new Button(this);
            button.setText(strArr2[1]);
            button.setTextSize(14.0f);
            button.setMinHeight(dp(48));
            if (zEquals) {
                i3 = TXT;
            }
            button.setTextColor(i3);
            if (zEquals) {
                GradientDrawable thumb2 = round(-1, 8);
                thumb2.setStroke(dp(1), LINE);
                button.setBackground(thumb2);
                button.setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                button.setBackground(round(0, 8));
            }
            button.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda5
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) throws NumberFormatException {
                    MainActivity.this.lambda$manualTab$28(strArr2, view);
                }
            });
            pressable(button);
            linearLayoutRow.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
            i2++;
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, dp(12), 0, dp(4));
        linearLayoutRow.setLayoutParams(layoutParams);
        linearLayoutCard.addView(linearLayoutRow);
        int i4 = TXT;
        TextView textViewTv = tv("در حال اتصال…", 14, TXT, true);
        this.manualLive = textViewTv;
        linearLayoutCard.addView(textViewTv);
        TextView textViewTv2 = tv("", 13, MUT, false);
        this.manualPosLine = textViewTv2;
        linearLayoutCard.addView(textViewTv2);
        linearLayoutCard.addView(tv("حجم (لات)", 12, MUT, true));
        EditText editTextInput = input("0.01", this.sp.getString("manual_vol", "0.01"));
        this.manualVol = editTextInput;
        linearLayoutCard.addView(editTextInput);
        LinearLayout linearLayoutRow2 = row();
        String[] strArr3 = {"0.01", "0.02", "0.05", "0.10", "0.20"};
        int i5 = 0;
        while (i5 < 5) {
            final String str = strArr3[i5];
            Button button2 = new Button(this);
            button2.setText(str);
            button2.setTextSize(12.0f);
            button2.setTextColor(i4);
            button2.setBackground(round(PANEL2, 12));
            button2.setMinHeight(dp(42));
            button2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda6
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$manualTab$29(str, view);
                }
            });
            pressable(button2);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(i, -2, f);
            layoutParams2.setMargins(dp(2), dp(2), dp(2), dp(2));
            linearLayoutRow2.addView(button2, layoutParams2);
            i5++;
            i4 = TXT;
            i = 0;
            f = 1.0f;
        }
        linearLayoutCard.addView(linearLayoutRow2);
        linearLayoutCard.addView(tv("حد ضرر (پوینت) — اجباری، مثلاً ۵۰۰ یعنی ۵ دلار حرکت طلا", 12, MUT, true));
        EditText editTextInput2 = input("500", this.sp.getString("manual_sl", "500"));
        this.manualSl = editTextInput2;
        linearLayoutCard.addView(editTextInput2);
        linearLayoutCard.addView(tv("حد سود (پوینت) — ۰ یعنی بدون حد سود", 12, MUT, true));
        EditText editTextInput3 = input("1000", this.sp.getString("manual_tp", "1000"));
        this.manualTp = editTextInput3;
        linearLayoutCard.addView(editTextInput3);
        LinearLayout linearLayoutRow3 = row();
        Button button3 = new Button(this);
        button3.setText("خرید ▲");
        button3.setTextSize(19.0f);
        button3.setTextColor(-16373734);
        button3.setTypeface(Typeface.DEFAULT_BOLD);
        button3.setMinHeight(dp(66));
        button3.setBackground(round(GREEN, 16));
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$manualTab$30(view);
            }
        });
        pressable(button3);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams3.setMargins(dp(4), dp(14), dp(4), 0);
        linearLayoutRow3.addView(button3, layoutParams3);
        Button button4 = new Button(this);
        button4.setText("فروش ▼");
        button4.setTextSize(19.0f);
        button4.setTextColor(-14023155);
        button4.setTypeface(Typeface.DEFAULT_BOLD);
        button4.setMinHeight(dp(66));
        button4.setBackground(round(RED, 16));
        button4.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$manualTab$31(view);
            }
        });
        pressable(button4);
        linearLayoutRow3.addView(button4, layoutParams3);
        linearLayoutCard.addView(linearLayoutRow3);
        Button buttonBtn = btn("بستن پوزیشن دستی", false);
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$manualTab$32(view);
            }
        });
        linearLayoutCard.addView(buttonBtn);
        Button buttonBtn2 = btn(this.tradePin != null ? "قفل\u200cکردن PIN معامله" : "PIN معامله هنوز وارد نشده", false);
        buttonBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) throws NumberFormatException {
                MainActivity.this.lambda$manualTab$33(view);
            }
        });
        linearLayoutCard.addView(buttonBtn2);
        TextView textViewTv3 = tv("", 13, TEAL, true);
        this.manualMsg = textViewTv3;
        linearLayoutCard.addView(textViewTv3);
        addC(linearLayoutCard);
        updateManualLive();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$manualTab$28(String[] strArr, View view) throws NumberFormatException {
        this.manualAcct = strArr[0];
        this.sp.edit().putString("manual_acct", this.manualAcct).apply();
        lambda$checkUpdate$10();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$manualTab$29(String str, View view) {
        EditText editText = this.manualVol;
        if (editText != null) {
            editText.setText(str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$manualTab$30(View view) {
        confirmManual("buy");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$manualTab$31(View view) {
        confirmManual("sell");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$manualTab$32(View view) {
        confirmManual("close");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$manualTab$33(View view) throws NumberFormatException {
        this.tradePin = null;
        this.tradePinAt = 0L;
        lambda$checkUpdate$10();
    }

    void updateManualLive() {
        if (this.manualLive == null || !this.tab.equals("manual")) {
            return;
        }
        JSONObject jSONObjectAccountByLabel = accountByLabel(this.manualAcct.equals("ftmo") ? "FTMO" : "RoboForex");
        if (jSONObjectAccountByLabel == null) {
            this.manualLive.setText("در حال اتصال به سرور…");
            return;
        }
        this.manualLive.setText(String.format(Locale.US, "XAUUSD  bid %.2f  ask %.2f  اسپرد %.0f پوینت\nموجودی %s$  اکوئیتی %s$  شناور %+.2f$", Double.valueOf(jSONObjectAccountByLabel.optDouble("bid")), Double.valueOf(jSONObjectAccountByLabel.optDouble("ask")), Double.valueOf(jSONObjectAccountByLabel.optDouble("spread_points")), fmt(jSONObjectAccountByLabel.optDouble("balance")), fmt(jSONObjectAccountByLabel.optDouble("equity")), Double.valueOf(jSONObjectAccountByLabel.optDouble("floating_pl"))));
        JSONArray jSONArrayOptJSONArray = jSONObjectAccountByLabel.optJSONArray("manual_positions");
        if (jSONArrayOptJSONArray == null || jSONArrayOptJSONArray.length() <= 0) {
            if (jSONObjectAccountByLabel.optInt("positions_count", 0) > 0) {
                this.manualPosLine.setText("پوزیشن EA باز است؛ معامله دستی تا بسته\u200cشدن آن رد می\u200cشود.");
                this.manualPosLine.setTextColor(GOLD);
                return;
            } else {
                this.manualPosLine.setText(jSONObjectAccountByLabel.optBoolean("manual_enabled") ? "بدون پوزیشن — آماده معامله دستی" : "پل دستی روی این ترمینال فعال نیست");
                this.manualPosLine.setTextColor(MUT);
                return;
            }
        }
        JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(0);
        this.manualPosLine.setText(String.format(Locale.US, "پوزیشن دستی باز: %s %.2f لات @ %.2f  SL %.2f  TP %.2f  سود %+.2f$", jSONObjectOptJSONObject.optString("type"), Double.valueOf(jSONObjectOptJSONObject.optDouble("volume")), Double.valueOf(jSONObjectOptJSONObject.optDouble("open_price")), Double.valueOf(jSONObjectOptJSONObject.optDouble("sl")), Double.valueOf(jSONObjectOptJSONObject.optDouble("tp")), Double.valueOf(jSONObjectOptJSONObject.optDouble("profit"))));
        this.manualPosLine.setTextColor(jSONObjectOptJSONObject.optDouble("profit") >= 0.0d ? GREEN : RED);
    }

    void confirmManual(final String str) {
        double dOptDouble;
        String str2;
        String str3;
        final double dNum = num(this.manualVol, 0.0d);
        final double dNum2 = num(this.manualSl, 0.0d);
        final double dNum3 = num(this.manualTp, 0.0d);
        if (!str.equals("close")) {
            if (dNum < 0.01d || dNum > 0.2d) {
                toastManual("حجم باید ۰٫۰۱ تا ۰٫۲۰ لات باشد");
                return;
            }
            if (dNum2 < 100.0d || dNum2 > 10000.0d) {
                toastManual("حد ضرر اجباری است: ۱۰۰ تا ۱۰۰۰۰ پوینت");
                return;
            } else {
                if (dNum3 != 0.0d && (dNum3 < 100.0d || dNum3 > 20000.0d)) {
                    toastManual("حد سود ۰ یا ۱۰۰ تا ۲۰۰۰۰ پوینت");
                    return;
                }
                this.sp.edit().putString("manual_vol", this.manualVol.getText().toString()).putString("manual_sl", this.manualSl.getText().toString()).putString("manual_tp", this.manualTp.getText().toString()).apply();
            }
        }
        JSONObject jSONObjectAccountByLabel = accountByLabel(this.manualAcct.equals("ftmo") ? "FTMO" : "RoboForex");
        if (jSONObjectAccountByLabel != null) {
            dOptDouble = jSONObjectAccountByLabel.optDouble(str.equals("buy") ? "ask" : "bid");
        } else {
            dOptDouble = 0.0d;
        }
        if (str.equals("close")) {
            str2 = "بستن پوزیشن دستی؟";
        } else {
            str2 = str.equals("buy") ? "خرید طلا؟" : "فروش طلا؟";
        }
        String str4 = this.manualAcct.equals("ftmo") ? "FTMO" : "RoboForex";
        if (str.equals("close")) {
            str3 = "";
        } else {
            str3 = "\nحجم: " + dNum + " لات  قیمت حدود " + fmt(dOptDouble) + "\nحد ضرر: " + ((int) dNum2) + " پوینت (ریسک حدود " + fmt(dNum * dNum2) + "$)\nحد سود: " + (dNum3 == 0.0d ? "ندارد" : ((int) dNum3) + " پوینت (سود حدود " + fmt(dNum * dNum3) + "$)");
        }
        new AlertDialog.Builder(this).setTitle(str2).setMessage("حساب: " + str4 + str3).setPositiveButton("تأیید و ارسال", new DialogInterface.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$confirmManual$34(str, dNum, dNum2, dNum3, dialogInterface, i);
            }
        }).setNegativeButton("لغو", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmManual$34(String str, double d, double d2, double d3, DialogInterface dialogInterface, int i) {
        ensurePinThenSend(str, d, d2, d3);
    }

    void toastManual(String str) {
        TextView textView = this.manualMsg;
        if (textView != null) {
            textView.setText(str);
            this.manualMsg.setTextColor(RED);
        }
        Toast.makeText(this, str, 1).show();
    }

    void ensurePinThenSend(final String str, final double d, final double d2, final double d3) {
        if (this.tradePin != null && System.currentTimeMillis() - this.tradePinAt < 300000) {
            sendManual(str, d, d2, d3);
        } else {
            this.tradePin = null;
            new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda44
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$ensurePinThenSend$40(str, d, d2, d3);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensurePinThenSend$40(final String str, final double d, final double d2, final double d3) {
        String message;
        boolean zOptBoolean;
        try {
            zOptBoolean = new JSONObject(httpGet("/trade-pin-status")).optBoolean("pin_set", true);
            message = null;
        } catch (Exception e) {
            message = e.getMessage();
            zOptBoolean = true;
        }
        final String messageFinal = message;
        final boolean zOptBooleanFinal = zOptBoolean;
        runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda39
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$ensurePinThenSend$39(messageFinal, zOptBooleanFinal, str, d, d2, d3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensurePinThenSend$39(String str, final boolean z, final String str2, final double d, final double d2, final double d3) {
        if (str != null) {
            toastManual("خطای اتصال: " + str);
            return;
        }
        final EditText editText = new EditText(this);
        editText.setInputType(18);
        editText.setHint("PIN شش\u200cرقمی");
        new AlertDialog.Builder(this).setTitle(z ? "PIN معامله" : "ساخت PIN معامله (۶ رقم)").setMessage(z ? "PIN فقط در حافظه گوشی می\u200cماند و بعد از ۵ دقیقه قفل می\u200cشود." : "این PIN روی سرور به\u200cصورت هش ذخیره می\u200cشود؛ بدون آن هیچ معامله\u200cای ارسال نمی\u200cشود. آن را جایی یادداشت کن.").setView(editText).setPositiveButton(z ? "ارسال" : "ساخت PIN و ارسال", new DialogInterface.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda21
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$ensurePinThenSend$38(editText, z, str2, d, d2, d3, dialogInterface, i);
            }
        }).setNegativeButton("لغو", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensurePinThenSend$38(EditText editText, boolean z, final String str, final double d, final double d2, final double d3, DialogInterface dialogInterface, int i) {
        final String strTrim = editText.getText().toString().trim();
        if (!strTrim.matches("[0-9]{6}")) {
            toastManual("PIN باید دقیقاً ۶ رقم باشد");
        } else {
            if (z) {
                this.tradePin = strTrim;
                this.tradePinAt = System.currentTimeMillis();
                sendManual(str, d, d2, d3);
                return;
            }
            new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda42
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$ensurePinThenSend$37(strTrim, str, d, d2, d3);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensurePinThenSend$37(final String str, final String str2, final double d, final double d2, final double d3) {
        try {
            httpPost("/trade-pin-set", "{\"pin\":\"" + str + "\"}", null);
            runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda55
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$ensurePinThenSend$35(str, str2, d, d2, d3);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda56
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$ensurePinThenSend$36(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensurePinThenSend$35(String str, String str2, double d, double d2, double d3) {
        this.tradePin = str;
        this.tradePinAt = System.currentTimeMillis();
        sendManual(str2, d, d2, d3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensurePinThenSend$36(Exception exc) {
        toastManual("ساخت PIN ناموفق: " + exc.getMessage());
    }

    void sendManual(String str, double d, double d2, double d3) {
        final String string = UUID.randomUUID().toString();
        final String str2 = "{\"id\":\"" + string + "\",\"account\":\"" + this.manualAcct + "\",\"action\":\"" + str + "\",\"volume\":" + d + ",\"sl_points\":" + ((int) d2) + ",\"tp_points\":" + ((int) d3) + ",\"ticket\":0}";
        TextView textView = this.manualMsg;
        if (textView != null) {
            textView.setText("در حال ارسال دستور…");
            this.manualMsg.setTextColor(GOLD);
        }
        new Thread(new Runnable() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda60
            @Override // java.lang.Runnable
            public final void run() {
                try { MainActivity.this.lambda$sendManual$43(str2, string); } catch (Exception e) { }
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r7v10, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r7v11, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r7v12 */
    /* JADX WARN: Type inference failed for: r7v13, types: [int] */
    /* JADX WARN: Type inference failed for: r7v16 */
    /* JADX WARN: Type inference failed for: r7v18 */
    /* JADX WARN: Type inference failed for: r7v19 */
    /* JADX WARN: Type inference failed for: r7v20 */
    /* JADX WARN: Type inference failed for: r7v6 */
    /* JADX WARN: Type inference failed for: r7v7 */
    /* JADX WARN: Type inference failed for: r7v8 */
    /* JADX WARN: Type inference failed for: r7v9 */
    public /* synthetic */ void lambda$sendManual$43(String str, String str2) throws InterruptedException {
        try {
            httpPost("/trade", str, this.tradePin);
            String result = null;
            for (int i = 0; i < 16 && result == null; i++) {
                Thread.sleep(500L);
                try {
                    JSONObject jSONObject = new JSONObject(httpPost("/trade-result", "{\"account\":\"" + this.manualAcct + "\"}", this.tradePin));
                    if (str2.equals(jSONObject.optString("id"))) {
                        result = (jSONObject.optBoolean("ok") ? "✅ انجام شد: " : "❌ رد شد: ") + jSONObject.optString("message");
                    }
                } catch (Exception e) {
                }
            }
            if (result == null) {
                result = "دستور ارسال شد؛ نتیجه را در وضعیت زنده ببین";
            }
            final String finalResult = result;
            runOnUiThread(new Runnable() {
                @Override
                public final void run() {
                    MainActivity.this.lambda$sendManual$41(finalResult);
                }
            });
        } catch (Exception e2) {
            String message = e2.getMessage();
            if (message != null && message.contains("bad_pin")) {
                this.tradePin = null;
                this.tradePinAt = 0L;
                message = "PIN اشتباه است";
            }
            final String finalMessage = message;
            runOnUiThread(new Runnable() {
                @Override
                public final void run() {
                    MainActivity.this.lambda$sendManual$42(finalMessage);
                }
            });
        }
    }
    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendManual$41(String str) {
        TextView textView = this.manualMsg;
        if (textView != null) {
            textView.setText(str);
            this.manualMsg.setTextColor(str.startsWith("✅") ? GREEN : GOLD);
        }
        refreshNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendManual$42(String str) {
        toastManual("ارسال ناموفق: " + str);
    }

    void checklistTab() {
        char c;
        int i;
        if (this.intel == null && this.intelError == null) {
            fetchIntel();
        }
        addC(sectionHead("چک\u200cلیست هوشمند", "آمادگی لحظه\u200cای سیستم"));
        List<Chk> listBuildChecklist = buildChecklist();
        int[] iArr = new int[5];
        double dChkScore = chkScore(listBuildChecklist, iArr);
        LinearLayout linearLayoutCard = card();
        LinearLayout linearLayoutRow = row();
        int i2 = RED;
        int i3 = GOLD;
        linearLayoutRow.addView(gaugeBox(dChkScore, dChkScore >= 0.85d ? GREEN : dChkScore >= 0.6d ? GOLD : RED, fmt(100.0d * dChkScore) + "٪", "آمادگی کلی"));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(12), 0, 0, 0);
        int i4 = iArr[2];
        String str = i4 > 0 ? "✕ نیازمند توجه فوری" : iArr[1] > 0 ? "! چند مورد هشدار" : "✓ همه\u200cچیز سالم";
        if (i4 <= 0) {
            i2 = iArr[1] > 0 ? GOLD : GREEN;
        }
        linearLayout.addView(pill(str, i2));
        int i5 = 3;
        linearLayout.addView(tv("✓ " + iArr[0] + " سالم  ! " + iArr[1] + " هشدار  ✕ " + iArr[2] + " خطا  ✎ " + iArr[3] + " دستی", 14, TXT, true));
        int i6 = MUT;
        linearLayout.addView(tv("خودکار از داده زنده به\u200cروز می\u200cشود  روی هر مورد بزن تا توضیح و اقدام لازم را ببینی.", 12, MUT, false));
        linearLayoutRow.addView(linearLayout, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutCard.addView(linearLayoutRow);
        addC(linearLayoutCard);
        String str2 = null;
        LinearLayout linearLayoutCard2 = null;
        for (final Chk chk : listBuildChecklist) {
            if (!chk.group.equals(str2)) {
                str2 = chk.group;
                linearLayoutCard2 = card();
                linearLayoutCard2.addView(tv(str2, 16, i3, true));
                addC(linearLayoutCard2);
            }
            if (chk.status == i5) {
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(chk.title);
                checkBox.setTextColor(TXT);
                checkBox.setTextSize(14.0f);
                checkBox.setMinHeight(dp(52));
                checkBox.setButtonTintList(ColorStateList.valueOf(i3));
                checkBox.setChecked(this.sp.getBoolean(chk.manualKey, false));
                checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda45
                    @Override // android.widget.CompoundButton.OnCheckedChangeListener
                    public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                        MainActivity.this.lambda$checklistTab$44(chk, compoundButton, z);
                    }
                });
                checkBox.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda46
                    @Override // android.view.View.OnLongClickListener
                    public final boolean onLongClick(View view) {
                        return MainActivity.this.lambda$checklistTab$45(chk, view);
                    }
                });
                linearLayoutCard2.addView(checkBox);
                TextView textViewTv = tv("نگه\u200cدار تا توضیح را ببینی", 11, i6, false);
                textViewTv.setPadding(dp(36), 0, 0, dp(6));
                linearLayoutCard2.addView(textViewTv);
                i = i6;
                c = 0;
            } else {
                LinearLayout linearLayoutRow2 = row();
                linearLayoutRow2.setPadding(0, dp(8), 0, dp(8));
                TextView textViewTv2 = tv(chkIcon(chk.status), 16, chkColor(chk.status), true);
                textViewTv2.setGravity(17);
                textViewTv2.setBackground(round(PANEL2, 12));
                linearLayoutRow2.addView(textViewTv2, new LinearLayout.LayoutParams(dp(40), dp(40)));
                LinearLayout linearLayout2 = new LinearLayout(this);
                linearLayout2.setOrientation(1);
                linearLayout2.setPadding(dp(10), 0, dp(6), 0);
                linearLayout2.addView(tv(chk.title, 14, TXT, true));
                linearLayout2.addView(tv(chk.value, 12, chkColor(chk.status), false));
                c = 0;
                linearLayoutRow2.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                i = MUT;
                linearLayoutRow2.addView(tv("›", 20, MUT, true));
                linearLayoutRow2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda47
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.lambda$checklistTab$46(chk, view);
                    }
                });
                pressable(linearLayoutRow2);
                linearLayoutCard2.addView(linearLayoutRow2);
            }
            i6 = i;
            i5 = 3;
            i3 = GOLD;
        }
        Button buttonBtn = btn("به\u200cروزرسانی فوری چک\u200cلیست", true);
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda48
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$checklistTab$47(view);
            }
        });
        addC(buttonBtn);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checklistTab$44(Chk chk, CompoundButton compoundButton, boolean z) {
        this.sp.edit().putBoolean(chk.manualKey, z).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$checklistTab$45(Chk chk, View view) {
        showChkDetail(chk);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checklistTab$46(Chk chk, View view) {
        showChkDetail(chk);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checklistTab$47(View view) {
        fetchLive();
        fetchIntel();
        checkUpdate(false);
        Toast.makeText(this, "در حال به\u200cروزرسانی…", 0).show();
    }

    void showChkDetail(Chk chk) {
        String str;
        if (chk.status == 0) {
            str = "✓ سالم";
        } else if (chk.status == 1) {
            str = "! هشدار";
        } else if (chk.status == 2) {
            str = "✕ خطا";
        } else {
            str = chk.status == 3 ? "✎ مورد دستی" : "… نامشخص";
        }
        new AlertDialog.Builder(this).setTitle(chk.title).setMessage(str + "\n" + chk.value + "\n\n" + chk.detail).setPositiveButton("فهمیدم", (DialogInterface.OnClickListener) null).show();
    }

    String srcLine(JSONObject jSONObject) {
        String str;
        if (jSONObject == null) {
            return "نامشخص";
        }
        String strOptString = jSONObject.optString("status", "?");
        String str2 = "";
        if (jSONObject.has("fetched_utc")) {
            str = "  " + IranTime.utcToTehran(jSONObject.optString("fetched_utc")) + " تهران";
        } else {
            str = "";
        }
        if (jSONObject.has("error")) {
            str2 = "  " + jSONObject.optString("error");
        }
        return strOptString + str + str2;
    }

    /* JADX WARN: Removed duplicated region for block: B:106:0x05c9  */
    /* JADX WARN: Removed duplicated region for block: B:109:0x0620  */
    /* JADX WARN: Removed duplicated region for block: B:110:0x0625  */
    /* JADX WARN: Removed duplicated region for block: B:112:0x0628  */
    /* JADX WARN: Removed duplicated region for block: B:67:0x02c9  */
    /* JADX WARN: Removed duplicated region for block: B:68:0x02ce  */
    /* JADX WARN: Removed duplicated region for block: B:71:0x02d2  */
    /* JADX WARN: Removed duplicated region for block: B:83:0x049b  */
    /* JADX WARN: Removed duplicated region for block: B:86:0x04b5  */
    /* JADX WARN: Removed duplicated region for block: B:89:0x050c  */
    /* JADX WARN: Removed duplicated region for block: B:90:0x0511  */
    /* JADX WARN: Removed duplicated region for block: B:92:0x0514  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    void market() {
        String str;
        JSONArray jSONArrayOptJSONArray = null;
        JSONObject jSONObjectOptJSONObject;
        LinearLayout linearLayoutCard;
        JSONObject jSONObjectOptJSONObject2;
        JSONArray jSONArrayOptJSONArray2 = null;
        JSONObject jSONObjectOptJSONObject3;
        JSONArray jSONArrayOptJSONArray3 = null;
        String str2;
        String str3;
        addC(sectionHead("هوش بازار", "خبر، بانک\u200cها و نهادی\u200cها"));
        JSONObject jSONObject = this.intel;
        int i = 1;
        if (jSONObject == null) {
            if (this.intelError == null) {
                fetchIntel();
            }
            LinearLayout linearLayoutCard2 = card();
            String str4 = this.intelError;
            linearLayoutCard2.addView(tv(str4 != null ? "دریافت اطلاعات بازار ناموفق: " + str4 : "در حال دریافت اطلاعات بازار از سرور…", 14, GOLD, true));
            addC(linearLayoutCard2);
            return;
        }
        JSONObject jSONObjectOptJSONObject4 = jSONObject.optJSONObject("sources");
        JSONObject jSONObjectOptJSONObject5 = this.intel.optJSONObject("summary_fa");
        LinearLayout linearLayoutCard3 = card();
        LinearLayout linearLayoutRow = row();
        int i2 = TXT;
        int i3 = 0;
        linearLayoutRow.addView(tv("خلاصه بازار (مشورتی)", 17, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (jSONObjectOptJSONObject5 != null) {
            String strOptString = jSONObjectOptJSONObject5.optString("risk_level");
            linearLayoutRow.addView(pill("ریسک خبر: " + jSONObjectOptJSONObject5.optString("risk_fa"), "high".equals(strOptString) ? RED : "medium".equals(strOptString) ? GOLD : GREEN));
        }
        linearLayoutCard3.addView(linearLayoutRow);
        linearLayoutCard3.addView(tv("اطلاعات بازار به\u200cصورت زنده از سرور می\u200cرسد", 12, MUT, false));
        String str5 = " تهران";
        if (jSONObjectOptJSONObject5 != null) {
            JSONArray jSONArrayOptJSONArray4 = jSONObjectOptJSONObject5.optJSONArray("notes");
            if (jSONArrayOptJSONArray4 != null) {
                int i4 = 0;
                while (i4 < jSONArrayOptJSONArray4.length()) {
                    String strOptString2 = jSONArrayOptJSONArray4.optString(i4);
                    Matcher matcher = Pattern.compile("UTC (\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2})").matcher(strOptString2);
                    if (matcher.find()) {
                        strOptString2 = strOptString2.replace(matcher.group(0), IranTime.utcToTehran(matcher.group(i)) + " تهران");
                    }
                    linearLayoutCard3.addView(tv("• " + strOptString2, 13, TXT, false));
                    i4++;
                    i = 1;
                }
            }
            linearLayoutCard3.addView(tv(jSONObjectOptJSONObject5.optString("disclaimer"), 12, MUT, false));
        }
        addC(linearLayoutCard3);
        if (jSONObjectOptJSONObject4 == null) {
            return;
        }
        JSONObject jSONObjectOptJSONObject6 = jSONObjectOptJSONObject4.optJSONObject("calendar");
        LinearLayout linearLayoutCard4 = card();
        linearLayoutCard4.addView(tv("تقویم خبرهای دلاری (۴۸ ساعت)", 16, TXT, true));
        linearLayoutCard4.addView(tv(srcLine(jSONObjectOptJSONObject6), 11, MUT, false));
        JSONArray jSONArrayOptJSONArray5 = jSONObjectOptJSONObject6 != null ? jSONObjectOptJSONObject6.optJSONArray("events") : null;
        if (jSONArrayOptJSONArray5 == null || jSONArrayOptJSONArray5.length() == 0) {
            str = " تهران";
            linearLayoutCard4.addView(tv("خبر متوسط/پراثر دلاری در ۴۸ ساعت آینده نیست", 13, MUT, false));
            addC(linearLayoutCard4);
            JSONObject jSONObjectOptJSONObject7 = jSONObjectOptJSONObject4.optJSONObject("banks");
            LinearLayout linearLayoutCard5 = card();
            linearLayoutCard5.addView(tv("بانک\u200cهای مرکزی و نرخ بهره", 16, TXT, true));
            linearLayoutCard5.addView(tv(srcLine(jSONObjectOptJSONObject7), 11, MUT, false));
            jSONArrayOptJSONArray = jSONObjectOptJSONObject7 == null ? jSONObjectOptJSONObject7.optJSONArray("items") : null;
            int i5 = 6;
            if (jSONArrayOptJSONArray != null) {
                for (int i6 = 0; i6 < jSONArrayOptJSONArray.length(); i6++) {
                    JSONObject jSONObjectOptJSONObject8 = jSONArrayOptJSONArray.optJSONObject(i6);
                    LinearLayout linearLayoutRow2 = row();
                    linearLayoutRow2.setPadding(0, dp(6), 0, dp(6));
                    LinearLayout linearLayout = new LinearLayout(this);
                    linearLayout.setOrientation(1);
                    linearLayout.addView(tv(jSONObjectOptJSONObject8.optString("bank"), 14, TXT, true));
                    linearLayout.addView(tv("تاریخ داده: " + jSONObjectOptJSONObject8.optString("date") + "  منبع: " + jSONObjectOptJSONObject8.optString("source"), 11, MUT, false));
                    linearLayoutRow2.addView(linearLayout, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    linearLayoutRow2.addView(pill(jSONObjectOptJSONObject8.optString("rate"), GOLD));
                    linearLayoutCard5.addView(linearLayoutRow2);
                    if (!jSONObjectOptJSONObject8.optString("detail").isEmpty()) {
                        linearLayoutCard5.addView(tv(jSONObjectOptJSONObject8.optString("detail"), 12, MUT, false));
                    }
                }
            }
            addC(linearLayoutCard5);
            jSONObjectOptJSONObject = jSONObjectOptJSONObject4.optJSONObject("cot");
            linearLayoutCard = card();
            linearLayoutCard.addView(tv("خریداران و فروشندگان نهادی طلا (COT)", 16, TXT, true));
            linearLayoutCard.addView(tv(srcLine(jSONObjectOptJSONObject), 11, MUT, false));
            if (jSONObjectOptJSONObject != null || !"ok".equals(jSONObjectOptJSONObject.optString("status"))) {
                linearLayoutCard.addView(tv("داده COT در دسترس نیست", 13, RED, false));
            } else {
                linearLayoutCard.addView(tv("گزارش: " + jSONObjectOptJSONObject.optString("report_date") + "  منبع: CFTC", 12, MUT, false));
                LinearLayout linearLayoutRow3 = row();
                linearLayoutRow3.addView(kpi("خرید نهادی", fmt(jSONObjectOptJSONObject.optDouble("managed_long")), GREEN));
                linearLayoutRow3.addView(kpi("فروش نهادی", fmt(jSONObjectOptJSONObject.optDouble("managed_short")), RED));
                linearLayoutCard.addView(linearLayoutRow3);
                linearLayoutCard.addView(tv("خالص: " + fmt(jSONObjectOptJSONObject.optDouble("managed_net")) + " (" + fmt(jSONObjectOptJSONObject.optDouble("net_pct_oi")) + "٪ بهره باز)  تغییر هفتگی " + fmt(jSONObjectOptJSONObject.optDouble("net_change_week")), 14, TXT, true));
                linearLayoutCard.addView(tv("بهره باز کل: " + fmt(jSONObjectOptJSONObject.optDouble("open_interest")), 13, MUT, false));
            }
            jSONObjectOptJSONObject2 = jSONObjectOptJSONObject4.optJSONObject("retail_sentiment");
            if (jSONObjectOptJSONObject2 != null) {
                linearLayoutCard.addView(tv("احساسات خرده\u200cفروشی: " + jSONObjectOptJSONObject2.optString("note", "نامشخص"), 12, MUT, false));
            }
            addC(linearLayoutCard);
            JSONObject jSONObjectOptJSONObject9 = jSONObjectOptJSONObject4.optJSONObject("drivers");
            LinearLayout linearLayoutCard6 = card();
            linearLayoutCard6.addView(tv("محرک\u200cهای بازار", 16, TXT, true));
            linearLayoutCard6.addView(tv(srcLine(jSONObjectOptJSONObject9), 11, MUT, false));
            jSONArrayOptJSONArray2 = jSONObjectOptJSONObject9 == null ? jSONObjectOptJSONObject9.optJSONArray("items") : null;
            if (jSONArrayOptJSONArray2 != null) {
                int i7 = 0;
                while (i7 < jSONArrayOptJSONArray2.length()) {
                    JSONObject jSONObjectOptJSONObject10 = jSONArrayOptJSONArray2.optJSONObject(i7);
                    double dOptDouble = jSONObjectOptJSONObject10.optDouble("change_pct");
                    LinearLayout linearLayoutRow4 = row();
                    linearLayoutRow4.setPadding(0, dp(i5), 0, dp(i5));
                    JSONArray jSONArray = jSONArrayOptJSONArray2;
                    linearLayoutRow4.addView(tv(jSONObjectOptJSONObject10.optString("name"), 14, TXT, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
                    linearLayoutRow4.addView(tv(fmt(jSONObjectOptJSONObject10.optDouble("price")) + "  ", 14, TXT, true));
                    linearLayoutRow4.addView(pill((dOptDouble >= 0.0d ? "+" : "") + fmt(dOptDouble) + "٪", dOptDouble >= 0.0d ? GREEN : RED));
                    linearLayoutCard6.addView(linearLayoutRow4);
                    i7++;
                    jSONArrayOptJSONArray2 = jSONArray;
                    i5 = 6;
                }
            }
            jSONObjectOptJSONObject3 = jSONObjectOptJSONObject4.optJSONObject("etf");
            if (jSONObjectOptJSONObject3 != null) {
                linearLayoutCard6.addView(tv("ذخایر ETF طلا (GLD): " + jSONObjectOptJSONObject3.optString("note", "نامشخص"), 12, MUT, false));
            }
            addC(linearLayoutCard6);
            JSONObject jSONObjectOptJSONObject11 = jSONObjectOptJSONObject4.optJSONObject("headlines");
            LinearLayout linearLayoutCard7 = card();
            linearLayoutCard7.addView(tv("تیترهای مهم طلا و فدرال رزرو", 16, TXT, true));
            linearLayoutCard7.addView(tv(srcLine(jSONObjectOptJSONObject11), 11, MUT, false));
            jSONArrayOptJSONArray3 = jSONObjectOptJSONObject11 == null ? jSONObjectOptJSONObject11.optJSONArray("items") : null;
            if (jSONArrayOptJSONArray3 != null) {
                for (int i8 = 0; i8 < jSONArrayOptJSONArray3.length(); i8++) {
                    JSONObject jSONObjectOptJSONObject12 = jSONArrayOptJSONArray3.optJSONObject(i8);
                    linearLayoutCard7.addView(tv("• " + jSONObjectOptJSONObject12.optString("title"), 13, TXT, false));
                    linearLayoutCard7.addView(tv(jSONObjectOptJSONObject12.optString("source") + "  " + IranTime.rfcToTehran(jSONObjectOptJSONObject12.optString("time")) + str, 11, MUT, false));
                }
            }
            addC(linearLayoutCard7);
            Button buttonBtn = btn("به\u200cروزرسانی اطلاعات بازار", true);
            buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda33
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$market$48(view);
                }
            });
            addC(buttonBtn);
        }
        int i9 = 0;
        while (i9 < jSONArrayOptJSONArray5.length()) {
            JSONObject jSONObjectOptJSONObject13 = jSONArrayOptJSONArray5.optJSONObject(i9);
            LinearLayout linearLayoutRow5 = row();
            linearLayoutRow5.setPadding(i3, dp(7), i3, dp(7));
            boolean zEquals = "High".equals(jSONObjectOptJSONObject13.optString("impact"));
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.addView(tv(jSONObjectOptJSONObject13.optString("title"), 14, i2, true));
            String strUtcToTehran = IranTime.utcToTehran(jSONObjectOptJSONObject13.optString("time_utc"));
            String strFmt = fmt(jSONObjectOptJSONObject13.optDouble("in_hours"));
            String strOptString3 = jSONObjectOptJSONObject13.optString("forecast");
            String strOptString4 = jSONObjectOptJSONObject13.optString("previous");
            JSONArray jSONArray2 = jSONArrayOptJSONArray5;
            if (jSONObjectOptJSONObject13.optString("actual").isEmpty()) {
                str3 = "";
                str2 = str5;
            } else {
                str2 = str5;
                str3 = "  واقعی " + jSONObjectOptJSONObject13.optString("actual");
            }
            linearLayout2.addView(tv(strUtcToTehran + " تهران  تا " + strFmt + " ساعت  پیش\u200cبینی " + strOptString3 + "  قبلی " + strOptString4 + str3, 12, MUT, false));
            linearLayoutRow5.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayoutRow5.addView(pill(zEquals ? "پراثر" : "متوسط", zEquals ? RED : GOLD));
            linearLayoutCard4.addView(linearLayoutRow5);
            i9++;
            jSONArrayOptJSONArray5 = jSONArray2;
            str5 = str2;
            i2 = TXT;
            i3 = 0;
        }
        str = str5;
        addC(linearLayoutCard4);
        JSONObject jSONObjectOptJSONObject72 = jSONObjectOptJSONObject4.optJSONObject("banks");
        LinearLayout linearLayoutCard52 = card();
        linearLayoutCard52.addView(tv("بانک\u200cهای مرکزی و نرخ بهره", 16, TXT, true));
        linearLayoutCard52.addView(tv(srcLine(jSONObjectOptJSONObject72), 11, MUT, false));
        if (jSONObjectOptJSONObject72 == null) {
        }
        int i52 = 6;
        if (jSONArrayOptJSONArray != null) {
        }
        addC(linearLayoutCard52);
        jSONObjectOptJSONObject = jSONObjectOptJSONObject4.optJSONObject("cot");
        linearLayoutCard = card();
        linearLayoutCard.addView(tv("خریداران و فروشندگان نهادی طلا (COT)", 16, TXT, true));
        linearLayoutCard.addView(tv(srcLine(jSONObjectOptJSONObject), 11, MUT, false));
        if (jSONObjectOptJSONObject != null) {
            linearLayoutCard.addView(tv("داده COT در دسترس نیست", 13, RED, false));
        }
        jSONObjectOptJSONObject2 = jSONObjectOptJSONObject4.optJSONObject("retail_sentiment");
        if (jSONObjectOptJSONObject2 != null) {
        }
        addC(linearLayoutCard);
        JSONObject jSONObjectOptJSONObject92 = jSONObjectOptJSONObject4.optJSONObject("drivers");
        LinearLayout linearLayoutCard62 = card();
        linearLayoutCard62.addView(tv("محرک\u200cهای بازار", 16, TXT, true));
        linearLayoutCard62.addView(tv(srcLine(jSONObjectOptJSONObject92), 11, MUT, false));
        if (jSONObjectOptJSONObject92 == null) {
        }
        if (jSONArrayOptJSONArray2 != null) {
        }
        jSONObjectOptJSONObject3 = jSONObjectOptJSONObject4.optJSONObject("etf");
        if (jSONObjectOptJSONObject3 != null) {
        }
        addC(linearLayoutCard62);
        JSONObject jSONObjectOptJSONObject112 = jSONObjectOptJSONObject4.optJSONObject("headlines");
        LinearLayout linearLayoutCard72 = card();
        linearLayoutCard72.addView(tv("تیترهای مهم طلا و فدرال رزرو", 16, TXT, true));
        linearLayoutCard72.addView(tv(srcLine(jSONObjectOptJSONObject112), 11, MUT, false));
        if (jSONObjectOptJSONObject112 == null) {
        }
        if (jSONArrayOptJSONArray3 != null) {
        }
        addC(linearLayoutCard72);
        Button buttonBtn2 = btn("به\u200cروزرسانی اطلاعات بازار", true);
        buttonBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$market$48(view);
            }
        });
        addC(buttonBtn2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$market$48(View view) {
        fetchIntel();
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r9v0 */
    /* JADX WARN: Type inference failed for: r9v1, types: [boolean] */
    /* JADX WARN: Type inference failed for: r9v49 */
    void logTab() throws NumberFormatException {
        double d;
        String str;
        Iterator<JSONObject> it;
        String str2;
        JSONObject jSONObject;
        LinearLayout linearLayoutCard;
        String str3;
        LinearLayout linearLayout;
        LinearLayout linearLayout2;
        String str4;
        String str5;
        String str6;
        boolean z;
        int i;
        String str7;
        String str8;
        String str9;
        addC(sectionHead("دفتر ثبت خودکار", "سشن\u200cها — بدون ورود دستی"));
        SessionLog.Totals totals = SessionLog.totals(this, null);
        int iTestDayNumber = SessionLog.testDayNumber();
        LinearLayout linearLayoutCard2 = card();
        LinearLayout linearLayoutRow = row();
        int r9 = 1;
        int i2 = 0;
        linearLayoutRow.addView(tv("◷ ثبت خودکار فعال است", 17, GOLD, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(pill("روز " + iTestDayNumber + " از ۱۴", GOLD));
        linearLayoutCard2.addView(linearLayoutRow);
        linearLayoutCard2.addView(tv("هر سشن از داده زنده هر شش حساب خودش ثبت می\u200cشود و ساعت ۲۳:۳۵ تهران (بعد از بستن سشن " + IranTime.hm(1320) + " تهران) نهایی می\u200cشود. نیازی به واردکردن هیچ عددی نیست؛ فقط اگر خواستی روی هر رکورد یادداشت بگذار.", 13, MUT, false));
        linearLayoutCard2.addView(tv("یادداشت روز اول: ۲۱ دسامبر ۲۰۲۶ دوپاره بود — بیشتر روز نسخه ۳٫۱۵ اکسپرت، بعد نسخه ۳٫۳۱ و سپس ۳٫۳۲؛ نتیجه روز اول را جدا از بقیه روزها داوری کن.", 12, GOLD, false));
        linearLayoutCard2.addView(bar("پیشرفت تست ۱۴ روزه", iTestDayNumber / 14.0d));
        LinearLayout linearLayoutRow2 = row();
        linearLayoutRow2.addView(kpi("مجموع ثبت\u200cشده", signed(totals.dayPl), totals.dayPl >= 0.0d ? GREEN : RED));
        linearLayoutRow2.addView(kpi("روز ثبت\u200cشده", String.valueOf(totals.days), TXT));
        linearLayoutRow2.addView(kpi("معامله", totals.trades + " از ۵۰", TXT));
        linearLayoutCard2.addView(linearLayoutRow2);
        LinearLayout linearLayoutRow3 = row();
        linearLayoutRow3.addView(kpi("برد / باخت", totals.wins + " / " + totals.losses, TXT));
        linearLayoutRow3.addView(kpi("فاکتور سود", totals.grossLoss > 0.0d ? fmt(totals.grossWin / totals.grossLoss) : "—", (totals.grossLoss <= 0.0d || totals.grossWin / totals.grossLoss <= 1.1d) ? GOLD : GREEN));
        linearLayoutRow3.addView(kpi("بدترین روز", signed(totals.worstDay), totals.worstDay >= -0.001d ? GREEN : RED));
        linearLayoutCard2.addView(linearLayoutRow3);
        if (totals.missedDays > 0) {
            linearLayoutCard2.addView(tv("⚠️ " + totals.missedDays + " رکورد «داده ثبت نشده» هست (اپ/گوشی خاموش یا قطعی)؛ برای آن روزها عددی ساخته نشده است.", 12, GOLD, false));
        }
        Button buttonBtn = btn("اشتراک\u200cگذاری خلاصه دفتر سشن\u200cها", true);
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$logTab$49(view);
            }
        });
        linearLayoutCard2.addView(buttonBtn);
        addC(linearLayoutCard2);
        String str10 = "robo";
        String[][] strArr = {new String[]{"robo", "RoboForex دمو"}, new String[]{"ftmo", "FTMO فری تریال"}, new String[]{"shadow_trend", "سایه روند (پژوهشی)"}, new String[]{"shadow_range", "سایه رنج (پژوهشی)"}, new String[]{"shadow_breakout", "سایه شکست (پژوهشی)"}, new String[]{"shadow_fxova", "سایه fxOva (پژوهشی)"}};
        int i3 = 0;
        while (i3 < 6) {
            String[] strArr2 = strArr[i3];
            SessionLog.Totals totals2 = SessionLog.totals(this, strArr2[i2]);
            LinearLayout linearLayoutCard3 = card();
            LinearLayout linearLayoutRow4 = row();
            linearLayoutRow4.addView(tv(strArr2[r9], 16, TXT, true), new LinearLayout.LayoutParams(i2, -2, 1.0f));
            linearLayoutRow4.addView(tv(signed(totals2.dayPl), 16, totals2.dayPl >= 0.0d ? GREEN : RED, true));
            linearLayoutCard3.addView(linearLayoutRow4);
            linearLayoutCard3.addView(tv(totals2.days + " روز ثبت\u200cشده (" + totals2.finalizedDays + " نهایی)  " + totals2.trades + " معامله  برد " + totals2.wins + " / باخت " + totals2.losses + "  سود ناخالص $" + fmt(totals2.grossWin) + "  ضرر ناخالص $" + fmt(totals2.grossLoss), 12, MUT, false));
            addC(linearLayoutCard3);
            i3++;
            r9 = 1;
            i2 = 0;
        }
        String str11 = " / باخت ";
        String str12 = " معامله  برد ";
        int i4 = 16;
        List<JSONObject> listRecords = SessionLog.records(this);
        if (listRecords.isEmpty()) {
            LinearLayout linearLayoutCard4 = card();
            linearLayoutCard4.addView(tv("هنوز سشنی ثبت نشده است", 16, TXT, true));
            linearLayoutCard4.addView(tv(this.live != null ? "داده زنده وصل است؛ به محض شروع سشن (" + IranTime.hm(600) + " تهران) ثبت خودکار آغاز می\u200cشود و همین\u200cجا می\u200cنشیند." : "در حال اتصال به سرور؛ با اولین داده زنده سشن، ثبت خودکار شروع می\u200cشود.", 13, MUT, false));
            addC(linearLayoutCard4);
        }
        Iterator<JSONObject> it2 = listRecords.iterator();
        String str13 = null;
        LinearLayout linearLayout3 = null;
        while (it2.hasNext()) {
            JSONObject next = it2.next();
            String strOptString = next.optString("date");
            if (strOptString.equals(str13)) {
                str = strOptString;
                it = it2;
                str2 = str12;
                jSONObject = next;
                linearLayoutCard = linearLayout3;
            } else {
                str2 = str12;
                double dOptDouble = 0.0d;
                for (JSONObject jSONObject2 : listRecords) {
                    if (strOptString.equals(jSONObject2.optString("date")) && !jSONObject2.optBoolean("missed")) {
                        dOptDouble += jSONObject2.optDouble("day_pl");
                    }
                }
                linearLayoutCard = card();
                LinearLayout linearLayoutRow5 = row();
                str = strOptString;
                it = it2;
                jSONObject = next;
                linearLayoutRow5.addView(tv(strOptString + "    تهران", i4, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
                linearLayoutRow5.addView(tv(signed(dOptDouble), 15, dOptDouble >= 0.0d ? GREEN : RED, true));
                linearLayoutCard.addView(linearLayoutRow5);
                addC(linearLayoutCard);
                str13 = str;
            }
            LinearLayout linearLayout4 = new LinearLayout(this);
            linearLayout4.setOrientation(1);
            GradientDrawable gradientDrawableRound = round(PANEL2, 14);
            if (jSONObject.optBoolean("missed")) {
                gradientDrawableRound.setStroke(dp(1), 1727185230);
            }
            linearLayout4.setBackground(gradientDrawableRound);
            linearLayout4.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.setMargins(0, dp(8), 0, dp(2));
            linearLayout4.setLayoutParams(layoutParams);
            LinearLayout linearLayoutRow6 = row();
            linearLayoutRow6.addView(tv(jSONObject.optString("label"), 14, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
            if (jSONObject.optBoolean("missed")) {
                linearLayoutRow6.addView(pill("داده ثبت نشده", GOLD));
                str3 = str10;
                linearLayout = linearLayoutCard;
            } else {
                double dOptDouble2 = jSONObject.optDouble("day_pl");
                str3 = str10;
                linearLayout = linearLayoutCard;
                linearLayoutRow6.addView(tv(signed(dOptDouble2) + " (" + fmt(jSONObject.optDouble("day_pct")) + "٪)", 14, dOptDouble2 >= 0.0d ? GREEN : RED, true));
                linearLayoutRow6.addView(pill(jSONObject.optBoolean("finalized") ? "نهایی ✓" : "درون\u200cسشن…", jSONObject.optBoolean("finalized") ? GREEN : TEAL));
            }
            linearLayout4.addView(linearLayoutRow6);
            if (!jSONObject.optBoolean("missed")) {
                str6 = str2;
                str5 = str;
                linearLayout4.addView(tv(jSONObject.optInt("trades") + str6 + jSONObject.optInt("wins") + str11 + jSONObject.optInt("losses") + "  سود ناخالص $" + fmt(jSONObject.optDouble("gross_win")) + "  ضرر ناخالص $" + fmt(jSONObject.optDouble("gross_loss")), 12, MUT, false));
                str4 = str13;
                linearLayout2 = linearLayout4;
                str7 = str11;
                linearLayout2.addView(tv("بالانس $" + fmt(jSONObject.optDouble("balance")) + "  اکوئیتی $" + fmt(jSONObject.optDouble("equity")) + "  تجمعی از شروع " + signed(jSONObject.optDouble("cumulative")) + " (" + fmt(jSONObject.optDouble("cumulative_pct")) + "٪)", 12, MUT, false));
                String strFmt = fmt(jSONObject.optDouble("daily_headroom_pct"));
                String strFmt2 = fmt(jSONObject.optDouble("total_headroom_pct"));
                int iOptInt = jSONObject.optInt("positions_left");
                if (jSONObject.optInt("positions_left") > 0) {
                    str8 = strFmt2;
                    str9 = " (شناور " + signed(jSONObject.optDouble("floating_pl")) + ")";
                } else {
                    str8 = strFmt2;
                    str9 = "";
                }
                String str14 = "فاصله FTMO: روزانه " + strFmt + "٪  کلی " + str8 + "٪  پوزیشن مانده: " + iOptInt + str9;
                z = false;
                i = MUT;
                linearLayout2.addView(tv(str14, 12, MUT, false));
            } else {
                linearLayout2 = linearLayout4;
                str4 = str13;
                str5 = str;
                str6 = str2;
                z = false;
                i = MUT;
                str7 = str11;
            }
            linearLayout2.addView(tv(jSONObject.optString("note"), 11, i, z));
            final String strOptString2 = jSONObject.optString("user_note");
            if (!strOptString2.isEmpty()) {
                linearLayout2.addView(tv("✎ یادداشت تو: " + strOptString2, 12, GOLD, false));
            }
            final String strOptString3 = jSONObject.optString("account");
            final String str5Final = str5;
            linearLayout2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda50
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$logTab$50(str5Final, strOptString3, strOptString2, view);
                }
            });
            pressable(linearLayout2);
            LinearLayout linearLayout5 = linearLayout;
            linearLayout5.addView(linearLayout2);
            linearLayout3 = linearLayout5;
            str11 = str7;
            str12 = str6;
            it2 = it;
            str10 = str3;
            i4 = 16;
            str13 = str4;
        }
        String str15 = str10;
        if (!listRecords.isEmpty()) {
            LinearLayout linearLayoutCard5 = card();
            linearLayoutCard5.addView(tv("روی هر رکورد بزن تا فقط یادداشت اختیاری اضافه یا ویرایش کنی؛ اعداد سشن همیشه خودکار از سرور می\u200cآیند و دستی تغییر نمی\u200cکنند.", 12, MUT, false));
            addC(linearLayoutCard5);
        }
        String[][] strArr3 = {new String[]{str15, "RoboForex"}, new String[]{"ftmo", "FTMO"}};
        boolean z2 = false;
        for (int i5 = 0; i5 < 2; i5++) {
            if (!logs(strArr3[i5][0]).isEmpty()) {
                z2 = true;
            }
        }
        if (z2) {
            LinearLayout linearLayoutCard6 = card();
            LinearLayout linearLayoutRow7 = row();
            linearLayoutRow7.addView(tv("رکوردهای دستی قدیمی", 16, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayoutRow7.addView(pill("دستی — قبل از ثبت خودکار", GOLD));
            linearLayoutCard6.addView(linearLayoutRow7);
            String[][] strArr4 = {new String[]{str15, "RoboForex"}, new String[]{"ftmo", "FTMO"}};
            for (int i6 = 0; i6 < 2; i6++) {
                String[] strArr5 = strArr4[i6];
                List<String[]> listLogs = logs(strArr5[0]);
                if (!listLogs.isEmpty()) {
                    linearLayoutCard6.addView(tv(strArr5[1] + "  " + listLogs.size() + " سشن دستی  مجموع " + signed(totalPl(strArr5[0])), 13, MUT, true));
                    for (String[] strArr6 : listLogs) {
                        if (strArr6.length > 1) {
                            try {
                                d = Double.parseDouble(strArr6[1]);
                            } catch (Exception e) {
                                d = 0.0d;
                            }
                            LinearLayout linearLayoutRow8 = row();
                            linearLayoutRow8.setPadding(0, dp(4), 0, dp(4));
                            linearLayoutRow8.addView(tv(strArr6[0] + (strArr6.length > 2 ? "    " + strArr6[2] + " معامله" : ""), 12, MUT, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
                            linearLayoutRow8.addView(tv(signed(d), 12, d >= 0.0d ? GREEN : RED, true));
                            linearLayoutCard6.addView(linearLayoutRow8);
                        }
                    }
                }
            }
            linearLayoutCard6.addView(tv("این\u200cها دست\u200cنخورده حفظ شده\u200cاند و در مجموع ثبت خودکار حساب نمی\u200cشوند.", 11, MUT, false));
            addC(linearLayoutCard6);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$logTab$49(View view) {
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType("text/plain");
        intent.putExtra("android.intent.extra.SUBJECT", "دفتر ثبت خودکار سشن\u200cهای EA اسکلپر");
        intent.putExtra("android.intent.extra.TEXT", SessionLog.exportText(this));
        startActivity(Intent.createChooser(intent, "اشتراک\u200cگذاری خلاصه سشن\u200cها"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$logTab$50(String str, String str2, String str3, View view) {
        editRecordNote(str, str2, str3);
    }

    void editRecordNote(final String str, final String str2, String str3) {
        final EditText editText = new EditText(this);
        editText.setHint("یادداشت اختیاری این سشن");
        editText.setText(str3);
        editText.setTextColor(TXT);
        editText.setHintTextColor(MUT);
        new AlertDialog.Builder(this).setTitle("یادداشت سشن " + str).setMessage("اعداد این سشن خودکار ثبت شده\u200cاند؛ اینجا فقط یادداشت خودت را می\u200cگذاری.").setView(editText).setPositiveButton("ذخیره", new DialogInterface.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda61
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) throws NumberFormatException {
                MainActivity.this.lambda$editRecordNote$51(str, str2, editText, dialogInterface, i);
            }
        }).setNegativeButton("لغو", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editRecordNote$51(String str, String str2, EditText editText, DialogInterface dialogInterface, int i) throws NumberFormatException {
        SessionLog.setUserNote(this, str, str2, editText.getText().toString());
        Toast.makeText(this, "یادداشت ذخیره شد", 0).show();
        lambda$checkUpdate$10();
    }

    void calc() {
        addC(sectionHead("ابزار", "ماشین\u200cحساب ریسک"));
        LinearLayout linearLayoutCard = card();
        linearLayoutCard.addView(tv("فاصله تا سقف\u200cهای FTMO", 17, TXT, true));
        final EditText editTextInput = input("موجودی اولیه ($)", "10000");
        final EditText editTextInput2 = input("بالانس شروع روز ($)", "10000");
        final EditText editTextInput3 = input("اکوئیتی فعلی ($)", "10000");
        linearLayoutCard.addView(editTextInput);
        linearLayoutCard.addView(editTextInput2);
        linearLayoutCard.addView(editTextInput3);
        final TextView textViewTv = tv("", 14, TXT, false);
        linearLayoutCard.addView(textViewTv);
        Button buttonBtn = btn("محاسبه", true);
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda58
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$calc$52(editTextInput, editTextInput2, editTextInput3, textViewTv, view);
            }
        });
        linearLayoutCard.addView(buttonBtn);
        addC(linearLayoutCard);
        LinearLayout linearLayoutCard2 = card();
        linearLayoutCard2.addView(tv("حجم معامله طلا", 17, TXT, true));
        final EditText editTextInput4 = input("موجودی ($)", "10000");
        final EditText editTextInput5 = input("ریسک ٪", "0.30");
        final EditText editTextInput6 = input("فاصله حد ضرر ($)", "8.50");
        linearLayoutCard2.addView(editTextInput4);
        linearLayoutCard2.addView(editTextInput5);
        linearLayoutCard2.addView(editTextInput6);
        final TextView textViewTv2 = tv("", 14, TXT, false);
        linearLayoutCard2.addView(textViewTv2);
        Button buttonBtn2 = btn("محاسبه حجم", true);
        buttonBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda59
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$calc$53(editTextInput4, editTextInput5, editTextInput6, textViewTv2, view);
            }
        });
        linearLayoutCard2.addView(buttonBtn2);
        addC(linearLayoutCard2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$calc$52(EditText editText, EditText editText2, EditText editText3, TextView textView, View view) {
        double dNum = num(editText, 0.0d);
        double dNum2 = num(editText2, 0.0d) - (0.05d * dNum);
        double d = dNum * 0.9d;
        double dNum3 = num(editText3, 0.0d);
        textView.setText("کف روزانه: $" + fmt(dNum2) + "  فاصله: $" + fmt(dNum3 - dNum2) + "\nکف کلی: $" + fmt(d) + "  فاصله: $" + fmt(dNum3 - d) + "\nتوقف داخلی اکسپرت: روزانه ۳٫۵٪ ورود، ۴٪ سخت، کلی ۸٪");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$calc$53(EditText editText, EditText editText2, EditText editText3, TextView textView, View view) {
        double dNum = (num(editText, 0.0d) * num(editText2, 0.0d)) / 100.0d;
        textView.setText("ریسک دلاری: $" + fmt(dNum) + "\nحجم تقریبی: " + String.format(Locale.US, "%.3f", Double.valueOf(num(editText3, 0.0d) > 0.0d ? dNum / (num(editText3, 0.0d) * 100.0d) : 0.0d)) + " لات\n(هر ۱ دلار حرکت طلا در ۱ لات = ۱۰۰ دلار)");
    }

    /* JADX WARN: Type inference failed for: r1v22, types: [com.molido.eamanager.MainActivity$5] */
    void alertsCard() {
        LinearLayout linearLayoutCard = card();
        linearLayoutCard.addView(tv("هشدارهای گوشی", 17, TXT, true));
        Switch r1 = new Switch(this);
        r1.setText("هشدار خودکار (بدون نیاز به تلگرام)");
        r1.setTextColor(TXT);
        r1.setTextSize(15.0f);
        r1.setMinHeight(dp(52));
        r1.setThumbTintList(ColorStateList.valueOf(GOLD));
        r1.setChecked(AlertEngine.enabled(this));
        r1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda27
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) throws NumberFormatException {
                MainActivity.this.lambda$alertsCard$54(compoundButton, z);
            }
        });
        linearLayoutCard.addView(r1);
        linearLayoutCard.addView(tv("گوشی هر حدود ۵ دقیقه وضعیت سرور را چک می\u200cکند و برای این\u200cها اعلان می\u200cفرستد: باز/بسته\u200cشدن پوزیشن هر حساب، عبور ضرر روزانه از \u200e-۱٪/\u200e-۲٪/\u200e-۳٪، کم\u200cشدن فاصله FTMO تا سقف روزانه به زیر ۲٪، قدیمی\u200cشدن داده بیش از ۵ دقیقه یا قطع اتصال سرور، خبر پراثر دلاری در ۳۰ دقیقه آینده، قدیمی\u200cشدن فید سایه DXY، اسپرد بالای سقف ورود و توقف دو باخت روزانه. هر هشدار فقط یک بار می\u200cآید تا وضعیت عادی شود. در حالت خواب عمیق گوشی (Doze) ممکن است بررسی کمی دیرتر انجام شود. ثبت خودکار سشن\u200cها حتی با خاموش\u200cکردن هشدارها ادامه دارد و نیازی به ورود دستی نیست.", 13, MUT, false));
        boolean zNotificationsAllowed = AlertEngine.notificationsAllowed(this);
        linearLayoutCard.addView(tv(zNotificationsAllowed ? "اجازه اعلان: داده شده ✓" : "اجازه اعلان: داده نشده — بدون آن هشدارها نمایش داده نمی\u200cشوند", 13, zNotificationsAllowed ? GREEN : RED, true));
        if (!zNotificationsAllowed) {
            Button buttonBtn = btn("دادن اجازه اعلان", true);
            buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda28
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$alertsCard$55(view);
                }
            });
            linearLayoutCard.addView(buttonBtn);
            Button buttonBtn2 = btn("بازکردن تنظیمات اعلان اپ", false);
            buttonBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda29
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$alertsCard$56(view);
                }
            });
            linearLayoutCard.addView(buttonBtn2);
        }
        long j = this.sp.getLong("alert_last_check_ms", 0L);
        linearLayoutCard.addView(tv(j > 0 ? "آخرین بررسی هشدار: " + new SimpleDateFormat("HH:mm:ss", Locale.US) { // from class: com.molido.eamanager.MainActivity.5
            {
                setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));
            }
        }.format(new Date(j)) + " تهران" : "هنوز بررسی هشداری انجام نشده است", 12, MUT, false));
        Switch r12 = new Switch(this);
        r12.setText("اعلام سود و ضرر پایان هر شب (۲۳:۳۵ تهران)");
        r12.setTextColor(TXT);
        r12.setTextSize(15.0f);
        r12.setMinHeight(dp(52));
        r12.setThumbTintList(ColorStateList.valueOf(GOLD));
        r12.setChecked(AlertEngine.nightlyEnabled(this));
        r12.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda30
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) throws NumberFormatException {
                MainActivity.this.lambda$alertsCard$57(compoundButton, z);
            }
        });
        linearLayoutCard.addView(r12);
        linearLayoutCard.addView(tv("بعد از پایان سشن (ساعت " + IranTime.hm(1320) + " تهران) سود و ضرر روزانه و تجمعی هر شش حساب، تعداد معامله و برد/باخت، بالانس و فاصله تا سقف\u200cهای FTMO با اعلان و در کارت «سود و ضرر شبانه» صفحه خانه اعلام می\u200cشود. اگر داده قطع یا قدیمی باشد تا دو بار با فاصله ۱۰ دقیقه دوباره تلاش می\u200cکند.", 13, MUT, false));
        Button buttonBtn3 = btn("اعلام آزمایشی سود و ضرر شبانه", false);
        buttonBtn3.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda31
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$alertsCard$58(view);
            }
        });
        linearLayoutCard.addView(buttonBtn3);
        Button buttonBtn4 = btn("ارسال هشدار آزمایشی", false);
        buttonBtn4.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$alertsCard$59(view);
            }
        });
        linearLayoutCard.addView(buttonBtn4);
        addC(linearLayoutCard);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$alertsCard$54(CompoundButton compoundButton, boolean z) throws NumberFormatException {
        this.sp.edit().putBoolean("alerts_enabled", z).apply();
        AlertEngine.ensureScheduled(this);
        if (z) {
            requestNotificationPermission();
            AlertEngine.checkAsync(this);
        }
        lambda$checkUpdate$10();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$alertsCard$55(View view) {
        if (Build.VERSION.SDK_INT < 33) {
            startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName()));
        } else {
            requestNotificationPermission();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$alertsCard$56(View view) {
        startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName()));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$alertsCard$57(CompoundButton compoundButton, boolean z) throws NumberFormatException {
        this.sp.edit().putBoolean("nightly_enabled", z).apply();
        AlertEngine.ensureNightlyScheduled(this);
        if (z) {
            requestNotificationPermission();
        }
        lambda$checkUpdate$10();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$alertsCard$58(View view) {
        Toast.makeText(this, "در حال دریافت و اعلام…", 0).show();
        AlertEngine.nightlyAsync(this, 0, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$alertsCard$59(View view) {
        if (AlertEngine.notificationsAllowed(this)) {
            AlertEngine.sendTest(this);
            Toast.makeText(this, "هشدار آزمایشی فرستاده شد", 0).show();
        } else {
            Toast.makeText(this, "اول اجازه اعلان را بده", 1).show();
        }
    }

    void rules() {
        addC(sectionHead("قوانین و تنظیمات", "حاشیه امن FTMO"));
        alertsCard();
        LinearLayout linearLayoutCard = card();
        linearLayoutCard.addView(tv("قوانین FTMO و حاشیه امن اکسپرت", 17, TXT, true));
        String[] strArr = {"هدف مرحله اول ۱۰٪، مرحله دوم ۵٪، حداقل ۴ روز معاملاتی هر مرحله", "حداکثر ضرر روزانه FTMO: \u200f۵٪ ← توقف ورود اکسپرت ۳٫۵٪، توقف سخت ۴٪", "حداکثر ضرر کلی FTMO: \u200f۱۰٪ ثابت ← کف داخلی اکسپرت ۸٪", "خبر فاندد استاندارد: اجرای سفارش ۲ دقیقه قبل/بعد ممنوع ← ورود ۳۰ دقیقه متوقف، پوزیشن ۵ دقیقه قبل بسته", "آخر هفته فاندد استاندارد: بستن قبل از وقفه بیش از ۲ ساعت ← جمعه " + IranTime.hm(1200) + " تهران ورود ممنوع، " + IranTime.hm(1260) + " تهران بستن همه (۲۰ و ۲۱ سرور)", "سقف ۲۰۰۰ درخواست سرور در روز ← حداکثر ۸ معامله، ۱ پوزیشن، اصلاح تریلینگ حداقل ۱۰ پوینت", "روی حساب\u200cها معامله دستی یا اکسپرت دیگر نزن؛ مبنای ضرر روزانه معاملات خود اکسپرت است"};
        for (int i = 0; i < 7; i++) {
            linearLayoutCard.addView(tv("• " + strArr[i], 13, MUT, false));
        }
        addC(linearLayoutCard);
        LinearLayout linearLayoutCard2 = card();
        linearLayoutCard2.addView(tv("مرجع پریست XAUUSD_FTMO", 17, TXT, true));
        String[] strArr2 = {"نسخه ۳٫۵۳: ریسک FTMO هر معامله ۰٫۱۵٪ (نصف)، بقیه ترمینال‌ها ۰٫۳۰٪؛ حد ضرر ۱٫۶ و حد سود هوشمند ۲٫۸ برابر ATR", "سیو سود و سربه\u200cسر در ۲٫۲ ATR (نسخه ۳٫۵۳) تا برنده\u200cها کوچک نشوند؛ سقف ضرر روزانه ۱٪ و توقف ورود بعد از ۲ ضرر پیاپی", "سقف اسپرد نسبی نسخه ۳٫۳۲: بین ۵۰ تا ۶۰ پوینت (۱۲٪ ATR، با کف ۵۰ و سقف مطلق ۶۰)؛ سقف دقیق لحظه\u200cای در چک\u200cلیست کنار اسپرد هر حساب نوشته می\u200cشود", "این سقف برای دمو تنظیم شده: اسپرد دمو FTMO حدود ۳۹ تا ۴۸ پوینت است ولی حساب واقعی/چلنج حدود ۱۲ تا ۲۵ پوینت؛ قبل از چلنج باید دوباره بازبینی و تنگ\u200cتر شود", "سشن " + IranTime.sessionWindow() + " به وقت ایران (۸:۳۰ تا ۲۲ ساعت سرور)", "ترمزهای نسخه ۳٫۵۳: سقف ضرر روزانه ۱٪، توقف بعد از ۲ ضرر پیاپی، کول\u200cداون ۲۴۰ دقیقه\u200cای ورود هم\u200cجهت بعد از استاپ", "بهترین زمان به وقت ایران: لندن " + IranTime.londonWindow() + " و نیویورک " + IranTime.newYorkWindow() + " تهران؛ لحظه خبر بدترین زمان", "از نسخه ۳٫۵۳ فیلتر روند D1+H4 و فیلتر DXY با داده تازه واقعاً ورود خلاف روند را می\u200cبندند؛ فید کهنه DXY نامشخص است و مسدود نمی\u200cکند", "از نسخه ۳٫۴۰ حد سود/ضرر هوشمند و توقف دو باخت روزانه فعال است؛ از نسخه ۳٫۳۹ فقط ستاپ پولبک فعال است و ستاپ شکست خاموش شد؛ فیلتر کیفیت زنده است (ADX حداقل ۲۲، جدایی EMA حداقل ۰٫۲۵ ATR، اسپرد حداکثر ۰٫۱۵ ATR) و ورود ضعیف را می\u200cبندد", "بک\u200cتست\u200cها سوددهی را ثابت نکرده\u200cاند؛ داوری با تست فوروارد است"};
        for (int i2 = 0; i2 < 10; i2++) {
            linearLayoutCard2.addView(tv("• " + strArr2[i2], 13, MUT, false));
        }
        addC(linearLayoutCard2);
        LinearLayout linearLayoutCard3 = card();
        linearLayoutCard3.addView(tv("درباره و آپدیت", 17, TXT, true));
        linearLayoutCard3.addView(tv("نسخه اپ: " + myVersionName() + " (کد " + myVersionCode() + ")  ثبت خودکار سشن  چک\u200cلیست هوشمند  سبک آبی سرمه\u200cای  کاملاً زنده", 13, MUT, false));
        Button buttonBtn = btn("بررسی آپدیت", true);
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda37
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$rules$60(view);
            }
        });
        linearLayoutCard3.addView(buttonBtn);
        if (downloadedUpdateReady()) {
            Button buttonBtn2 = btn("نصب آپدیت دانلودشده " + this.sp.getString("update_version_name", ""), true);
            buttonBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.molido.eamanager.MainActivity$$ExternalSyntheticLambda38
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$rules$61(view);
                }
            });
            linearLayoutCard3.addView(buttonBtn2);
        }
        addC(linearLayoutCard3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rules$60(View view) {
        checkUpdate(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rules$61(View view) {
        lambda$downloadUpdate$16();
    }
}
