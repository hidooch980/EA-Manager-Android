package com.molido.eamanager;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
final class AlertEngine {
    private static final String CHANNEL = "ea_alerts";
    static final long INTERVAL_MS = 300000;
    private static final Object LOCK = new Object();
    static final String NIGHTLY_CHANNEL = "ea_nightly";
    static final int NIGHTLY_HOUR = 23;
    static final int NIGHTLY_MIN = 35;
    static final String PREF_ENABLED = "alerts_enabled";
    static final String PREF_NIGHTLY = "nightly_enabled";

    private AlertEngine() {
    }

    static boolean enabled(Context context) {
        return prefs(context).getBoolean(PREF_ENABLED, true);
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("ea_manager", 0);
    }

    private static PendingIntent alarmIntent(Context context) {
        return PendingIntent.getBroadcast(context, 7001, new Intent(context, (Class<?>) AlertReceiver.class), 201326592);
    }

    static void ensureScheduled(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
        if (alarmManager == null) {
            return;
        }
        alarmManager.setInexactRepeating(0, System.currentTimeMillis() + 60000, INTERVAL_MS, alarmIntent(context));
        ensureNightlyScheduled(context);
    }

    static boolean nightlyEnabled(Context context) {
        return prefs(context).getBoolean(PREF_NIGHTLY, true);
    }

    private static PendingIntent nightlyIntent(Context context, int i) {
        Intent intent = new Intent(context, (Class<?>) NightlyReceiver.class);
        intent.putExtra("retry", i);
        return PendingIntent.getBroadcast(context, i + 7003, intent, 201326592);
    }

    static long nextNightlyMs() {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran"));
        calendar.set(11, NIGHTLY_HOUR);
        calendar.set(12, NIGHTLY_MIN);
        calendar.set(13, 0);
        calendar.set(14, 0);
        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(5, 1);
        }
        return calendar.getTimeInMillis();
    }

    static void ensureNightlyScheduled(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
        if (alarmManager == null) {
            return;
        }
        alarmManager.setAndAllowWhileIdle(0, nextNightlyMs(), nightlyIntent(context, 0));
    }

    private static String tehranDate() {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        simpleDateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));
        return simpleDateFormat.format(new Date());
    }

    static void nightlyAsync(Context context, final int i, final boolean z) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: com.molido.eamanager.AlertEngine$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                AlertEngine.nightly(applicationContext, i, z);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void nightly(Context context, int i, boolean z) {
        String strBuildNightlyText;
        JSONArray jSONArrayOptJSONArray;
        boolean z2 = z || nightlyEnabled(context);
        synchronized (LOCK) {
            SharedPreferences sharedPreferencesPrefs = prefs(context);
            String strTehranDate = tehranDate();
            if (z2 && !z && i == 0 && strTehranDate.equals(sharedPreferencesPrefs.getString("nightly_sent_date", ""))) {
                try {
                    SessionLog.recordFromStatus(context, new JSONObject(httpGet("/status")));
                } catch (Exception e) {
                }
                ensureNightlyScheduled(context);
                return;
            }
            JSONObject jSONObject = null;
            Exception e = null;
            try {
                jSONObject = new JSONObject(httpGet("/status"));
                e = null;
            } catch (Exception e2) {
                e = e2;
            }
            int iMax = -1;
            if (jSONObject != null && (jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts")) != null) {
                for (int i2 = 0; i2 < jSONArrayOptJSONArray.length(); i2++) {
                    JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i2);
                    if (jSONObjectOptJSONObject != null) {
                        iMax = Math.max(iMax, jSONObjectOptJSONObject.optInt("file_age_sec", 9999));
                    }
                }
            }
            if (jSONObject != null) {
                SessionLog.recordFromStatus(context, jSONObject);
            }
            if ((jSONObject == null || iMax > 300) && i < 2 && !z) {
                AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
                if (alarmManager != null) {
                    alarmManager.setAndAllowWhileIdle(0, System.currentTimeMillis() + 600000, nightlyIntent(context, i + 1));
                }
                return;
            }
            if (jSONObject == null) {
                strBuildNightlyText = "دریافت داده از سرور ناموفق بود" + (e != null ? " (" + e.getClass().getSimpleName() + ")" : "") + "؛ سود و ضرر امشب در دسترس نیست. اپ را باز کن تا داده زنده را ببینی.";
            } else {
                strBuildNightlyText = buildNightlyText(jSONObject, iMax);
            }
            if (z2) {
                sharedPreferencesPrefs.edit().putString("nightly_text", strBuildNightlyText).putString("nightly_date", strTehranDate).putLong("nightly_at_ms", System.currentTimeMillis()).putString("nightly_sent_date", strTehranDate).apply();
                notifyNightly(context, strBuildNightlyText);
            }
            ensureNightlyScheduled(context);
        }
    }

    static String buildNightlyText(JSONObject jSONObject, int i) {
        JSONArray jSONArray;
        StringBuilder sb = new StringBuilder();
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts");
        if (jSONArrayOptJSONArray != null) {
            int i2 = 0;
            while (i2 < jSONArrayOptJSONArray.length()) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i2);
                if (jSONObjectOptJSONObject == null) {
                    jSONArray = jSONArrayOptJSONArray;
                } else {
                    String strOptString = jSONObjectOptJSONObject.optString("label", "?");
                    if (sb.length() > 0) {
                        sb.append("\n");
                    }
                    if (jSONObjectOptJSONObject.has("error")) {
                        sb.append(strOptString).append(": خطای داده (").append(jSONObjectOptJSONObject.optString("error")).append(")");
                        jSONArray = jSONArrayOptJSONArray;
                    } else {
                        double dOptDouble = jSONObjectOptJSONObject.optDouble("balance");
                        double dOptDouble2 = jSONObjectOptJSONObject.optDouble("equity");
                        double dOptDouble3 = jSONObjectOptJSONObject.optDouble("day_pl");
                        double d = dOptDouble - dOptDouble3;
                        double d2 = d > 0.0d ? (dOptDouble3 / d) * 100.0d : 0.0d;
                        double dOptDouble4 = jSONObjectOptJSONObject.optDouble("start_balance");
                        if (dOptDouble4 <= 0.0d) {
                            String upperCase = strOptString.toUpperCase(Locale.US);
                            jSONArray = jSONArrayOptJSONArray;
                            dOptDouble4 = upperCase.contains("FTMO") ? 200000.0d : (upperCase.contains("SHADOW") || upperCase.contains("ICHI")) ? 100000.0d : 99200.91d;
                        } else {
                            jSONArray = jSONArrayOptJSONArray;
                        }
                        double d3 = dOptDouble2 - dOptDouble4;
                        sb.append(strOptString).append(": سود/ضرر امروز $").append(fmt(dOptDouble3)).append(" (").append(fmt(d2)).append("٪)").append(" • معامله ").append(jSONObjectOptJSONObject.optInt("trades_today")).append(" (برد ").append(jSONObjectOptJSONObject.optInt("wins_today")).append(" / باخت ").append(jSONObjectOptJSONObject.optInt("losses_today")).append(")").append("\nبالانس $").append(fmt(dOptDouble)).append(" • اکوئیتی $").append(fmt(dOptDouble2)).append(" • تجمعی از شروع تست $").append(fmt(d3)).append(" (").append(fmt(dOptDouble4 > 0.0d ? (d3 / dOptDouble4) * 100.0d : 0.0d)).append("٪)").append("\nفاصله تا سقف FTMO: روزانه ").append(fmt(jSONObjectOptJSONObject.optDouble("prop_daily_headroom_pct"))).append("٪ • کلی ").append(fmt(jSONObjectOptJSONObject.optDouble("prop_total_headroom_pct"))).append("٪");
                        if (jSONObjectOptJSONObject.has("expectancy_usd")) {
                            sb.append("\nامید ریاضی هر معامله: $").append(fmt(jSONObjectOptJSONObject.optDouble("expectancy_usd"))).append(" (").append(fmt(jSONObjectOptJSONObject.optDouble("expectancy_r"))).append("R)").append(" • برد ").append(fmt(jSONObjectOptJSONObject.optDouble("win_rate_pct"))).append("٪ از ").append(jSONObjectOptJSONObject.optInt("expectancy_trades")).append(" پوزیشن").append(" • سود متوسط $").append(fmt(jSONObjectOptJSONObject.optDouble("avg_win"))).append(" • ضرر متوسط $").append(fmt(jSONObjectOptJSONObject.optDouble("avg_loss")));
                        }
                        if (jSONObjectOptJSONObject.optInt("positions_count") > 0) {
                            sb.append("\nپوزیشن باز: ").append(jSONObjectOptJSONObject.optInt("positions_count")).append(" • شناور $").append(fmt(jSONObjectOptJSONObject.optDouble("floating_pl")));
                        }
                    }
                }
                i2++;
                jSONArrayOptJSONArray = jSONArray;
            }
        }
        if ("2026-12-21".equals(tehranDate())) {
            sb.append("\nیادداشت روز اول: ").append("روز اول تست (۲۱ دسامبر ۲۰۲۶) دوپاره بود: بیشتر روز نسخه ۳٫۱۵ اکسپرت، بعد نسخه ۳٫۳۱ و سپس ۳٫۳۲؛ نتیجه این روز را جدا از بقیه روزها داوری کن.");
        }
        if (i > 300) {
            sb.append("\n⚠️ سن داده: ").append(i / 60).append(" دقیقه (قدیمی)");
        } else if (i >= 0) {
            sb.append("\nسن داده: ").append(i).append(" ثانیه");
        }
        return sb.toString();
    }

    static void notifyNightly(Context context, String str) {
        NotificationManager notificationManager;
        if (notificationsAllowed(context) && (notificationManager = (NotificationManager) context.getSystemService("notification")) != null) {
            if (notificationManager.getNotificationChannel(NIGHTLY_CHANNEL) == null) {
                NotificationChannel notificationChannel = new NotificationChannel(NIGHTLY_CHANNEL, "سود و ضرر شبانه EA", 3);
                notificationChannel.setDescription("اعلام سود و ضرر پایان هر شب بعد از پایان سشن (۲۳:۳۵ تهران)");
                notificationManager.createNotificationChannel(notificationChannel);
            }
            Intent intent = new Intent(context, (Class<?>) MainActivity.class);
            intent.putExtra("open_nightly", true);
            intent.setFlags(335544320);
            int iIdFor = idFor("nightly" + tehranDate());
            PendingIntent activity = PendingIntent.getActivity(context, iIdFor, intent, 201326592);
            int identifier = context.getResources().getIdentifier("ic_stat_alert", "drawable", context.getPackageName());
            Notification.Builder builder = new Notification.Builder(context, NIGHTLY_CHANNEL);
            if (identifier == 0) {
                identifier = android.R.drawable.stat_sys_warning;
            }
            notificationManager.notify(iIdFor, builder.setSmallIcon(identifier).setContentTitle("🌙 سود و ضرر امشب — EA اسکلپر").setContentText(str).setStyle(new Notification.BigTextStyle().bigText(str)).setContentIntent(activity).setAutoCancel(true).setCategory("event").build());
        }
    }

    static void checkAsync(Context context) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: com.molido.eamanager.AlertEngine$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                AlertEngine.check(applicationContext);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void check(Context context) {
        synchronized (LOCK) {
            SharedPreferences sharedPreferencesPrefs = prefs(context);
            JSONObject jSONObject = null;
            Exception e = null;
            for (int i = 0; i < 2 && jSONObject == null; i++) {
                try {
                    jSONObject = new JSONObject(httpGet("/status"));
                } catch (Exception e2) {
                    e = e2;
                    if (i == 0) {
                        try {
                            Thread.sleep(3000L);
                        } catch (InterruptedException e3) {
                        }
                    }
                }
            }
            sharedPreferencesPrefs.edit().putLong("alert_last_check_ms", System.currentTimeMillis()).apply();
            if (jSONObject != null) {
                SessionLog.recordFromStatus(context, jSONObject);
            }
            if (enabled(context)) {
                if (jSONObject == null) {
                    if (!sharedPreferencesPrefs.getBoolean("alert_unreachable_notified", false)) {
                        sharedPreferencesPrefs.edit().putBoolean("alert_unreachable_notified", true).apply();
                        notify(context, idFor("unreachable"), "⚠️ اتصال به سرور وضعیت قطع است", "سرور VPS یا اینترنت گوشی در دسترس نیست" + (e != null ? " (" + e.getClass().getSimpleName() + ")" : "") + ". تا برگشت اتصال، هشدار تازه\u200cای برای این قطعی نمی\u200cآید.");
                    }
                    return;
                }
                if (sharedPreferencesPrefs.getBoolean("alert_unreachable_notified", false)) {
                    sharedPreferencesPrefs.edit().putBoolean("alert_unreachable_notified", false).apply();
                }
                JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts");
                if (jSONArrayOptJSONArray != null) {
                    for (int i2 = 0; i2 < jSONArrayOptJSONArray.length(); i2++) {
                        JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i2);
                        if (jSONObjectOptJSONObject != null) {
                            checkAccount(context, sharedPreferencesPrefs, jSONObjectOptJSONObject);
                        }
                    }
                }
                checkKillSwitch(context, sharedPreferencesPrefs, jSONObject);
                checkMissingAccounts(context, sharedPreferencesPrefs, jSONArrayOptJSONArray);
                checkNews(context, sharedPreferencesPrefs);
            }
        }
    }

    private static void checkAccount(Context context, SharedPreferences sharedPreferences, JSONObject jSONObject) {
        String str;
        SharedPreferences.Editor editor;
        String str2;
        String str3;
        String str4;
        SharedPreferences sharedPreferences2;
        Context context2;
        String str5;
        String str6;
        double d;
        int i;
        String str7;
        String str8;
        Iterator it;
        String str9;
        SharedPreferences.Editor editor2;
        String str10;
        String str11;
        IranTime.updateFrom(jSONObject);
        String strOptString = jSONObject.optString("label", "?");
        String str12 = "alert_" + strOptString.replaceAll("[^A-Za-z0-9]", "_") + "_";
        String strDayKey = dayKey(jSONObject);
        SharedPreferences.Editor editorEdit = sharedPreferences.edit();
        int iOptInt = jSONObject.optInt("file_age_sec", 9999);
        if (jSONObject.has("status_age_sec")) {
            iOptInt = Math.max(iOptInt, jSONObject.optInt("status_age_sec", 0));
        }
        if (jSONObject.has("age_sec")) {
            iOptInt = Math.max(iOptInt, jSONObject.optInt("age_sec", 0));
        }
        boolean z = jSONObject.has("error") || iOptInt > 300;
        // Hysteresis: clear only when data is fresh again (<=120s).
        boolean staleActive = z || (sharedPreferences.getBoolean(str12 + "stale_active", false) && iOptInt > 120);
        if (shouldAlert(sharedPreferences, editorEdit, str12 + "stale", staleActive, REALERT_MS)) {
            notify(context, idFor(str12 + "stale"), "⚠️ داده " + strOptString + " قدیمی شده است", jSONObject.has("error") ? "خطای حساب: " + jSONObject.optString("error") : "آخرین داده ترمینال " + strOptString + " مربوط به " + (iOptInt / 60) + " دقیقه پیش است؛ ترمینال یا اکسپرت را بررسی کن.");
        }
        boolean guardBlocked = jSONObject.has("account_trade_expert") && !jSONObject.optBoolean("account_trade_expert", true);
        if (shouldAlert(sharedPreferences, editorEdit, str12 + "guard", guardBlocked, REALERT_MS)) {
            notify(context, idFor(str12 + "guard"), "⚠️ هشدار گارد EA — " + strOptString, "معامله اکسپرت از سمت سرور/حساب بسته است (account_trade_expert=false)؛ ورودهای EA مسدود شده‌اند تا وقتی فعال شود.");
        }
        boolean disconnected = (jSONObject.has("terminal_connected") && !jSONObject.optBoolean("terminal_connected", true))
                || (jSONObject.has("connected") && !jSONObject.optBoolean("connected", true));
        if (shouldAlert(sharedPreferences, editorEdit, str12 + "disconnected", disconnected, REALERT_MS)) {
            notify(context, idFor(str12 + "disconnected"), "⚠️ ترمینال " + strOptString + " قطع است", "اتصال ترمینال " + strOptString + " به سرور بروکر قطع شده است؛ تا برگشت اتصال ورود تازه‌ای انجام نمی‌شود.");
        }
        if (z) {
            editorEdit.apply();
            return;
        }
        boolean zOptBoolean = jSONObject.optBoolean("exp_brake_active", false);
        if (zOptBoolean && !sharedPreferences.getBoolean(str12 + "expbrake_notified", false)) {
            editorEdit.putBoolean(str12 + "expbrake_notified", true);
            notify(context, idFor(str12 + "expbrake"), "🛑 ترمز امید ریاضی فعال شد — " + strOptString, "امید ریاضی هر معامله $" + fmt(jSONObject.optDouble("expectancy_usd")) + " روی " + jSONObject.optInt("expectancy_trades") + " پوزیشن بسته منفی است؛ ورودهای تازه تا بررسی متوقف\u200cاند.");
        } else if (!zOptBoolean) {
            editorEdit.putBoolean(str12 + "expbrake_notified", false);
        }
        String statusText = (jSONObject.optString("status", "") + " " + jSONObject.optString("status_text", "") + " " + jSONObject.optString("ea_status", "")).toLowerCase(Locale.US);
        boolean brakeStopped = statusText.contains("consecutive loss limit")
                || statusText.contains("stopped for today")
                || statusText.contains("daily loss limit")
                || (statusText.contains("daily") && statusText.contains("loss") && (statusText.contains("stop") || statusText.contains("brake") || statusText.contains("halt") || statusText.contains("limit")));
        if (shouldAlert(sharedPreferences, editorEdit, str12 + "brake", brakeStopped, REALERT_MS)) {
            notify(context, idFor(str12 + "brake"), "🛑 ترمز ضرر فعال شد — " + strOptString, "اکسپرت به سقف ضرر روزانه/ضررهای پیاپی رسیده و ورود تازه متوقف است: " + jSONObject.optString("status", ""));
        }
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("positions");
        HashSet hashSet = new HashSet();
        ArrayList arrayList = new ArrayList();
        if (jSONArrayOptJSONArray != null) {
            for (int i2 = 0; i2 < jSONArrayOptJSONArray.length(); i2++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i2);
                if (jSONObjectOptJSONObject != null) {
                    hashSet.add(sig(jSONObjectOptJSONObject));
                    arrayList.add(jSONObjectOptJSONObject);
                }
            }
        }
        String str13 = "pos_sigs";
        String string = sharedPreferences.getString(str12 + "pos_sigs", null);
        String str14 = "day_pl";
        if (string == null) {
            str = strDayKey;
            editor = editorEdit;
            str2 = "";
            str3 = "pos_sigs";
            str4 = "day_pl";
        } else {
            HashSet<String> hashSet2 = new HashSet();
            if (string.isEmpty()) {
                str2 = "";
            } else {
                str2 = "";
                String[] strArrSplit = string.split("\n");
                int i3 = 0;
                for (int length = strArrSplit.length; i3 < length; length = length) {
                    hashSet2.add(strArrSplit[i3]);
                    i3++;
                }
            }
            Iterator it2 = arrayList.iterator();
            while (it2.hasNext()) {
                JSONObject jSONObject2 = (JSONObject) it2.next();
                if (hashSet2.contains(sig(jSONObject2))) {
                    it = it2;
                    str9 = strDayKey;
                    editor2 = editorEdit;
                    str10 = str13;
                    str11 = str14;
                } else {
                    it = it2;
                    str9 = strDayKey;
                    editor2 = editorEdit;
                    str10 = str13;
                    str11 = str14;
                    notify(context, idFor(str12 + "open" + sig(jSONObject2)), "🟢 پوزیشن باز شد — " + strOptString, jSONObject2.optString("type") + " " + fmt(jSONObject2.optDouble("volume")) + " لات طلا @ " + fmt(jSONObject2.optDouble("open_price")) + " • حد ضرر " + fmt(jSONObject2.optDouble("sl")) + " • حد سود " + fmt(jSONObject2.optDouble("tp")));
                }
                it2 = it;
                strDayKey = str9;
                editorEdit = editor2;
                str13 = str10;
                str14 = str11;
            }
            str = strDayKey;
            editor = editorEdit;
            str3 = str13;
            String str15 = str14;
            for (String str16 : hashSet2) {
                if (hashSet.contains(str16)) {
                    str7 = str15;
                } else {
                    if (jSONObject.isNull("last_trade_profit")) {
                        str8 = str2;
                    } else {
                        str8 = " • آخرین معامله بسته: $" + fmt(jSONObject.optDouble("last_trade_profit")) + (jSONObject.isNull("last_trade_time") ? str2 : " (" + IranTime.serverToTehran(jSONObject.optString("last_trade_time")) + " تهران)");
                    }
                    str7 = str15;
                    notify(context, idFor(str12 + "close" + str16), "🔵 پوزیشن بسته شد — " + strOptString, "بالانس $" + fmt(jSONObject.optDouble("balance")) + " • سود/ضرر امروز $" + fmt(jSONObject.optDouble(str7)) + str8);
                }
                str15 = str7;
            }
            str4 = str15;
        }
        SharedPreferences.Editor editor3 = editor;
        editor3.putString(str12 + str3, join(hashSet));
        double dOptDouble = jSONObject.optDouble("balance");
        double dOptDouble2 = jSONObject.optDouble(str4);
        double dOptDouble3 = dOptDouble - dOptDouble2;
        if (dOptDouble3 <= 0.0d) {
            dOptDouble3 = jSONObject.optDouble("start_balance");
        }
        if (dOptDouble3 <= 0.0d) {
            sharedPreferences2 = sharedPreferences;
            context2 = context;
            str5 = " • اکوئیتی $";
            str6 = str;
        } else {
            double d2 = (dOptDouble2 / dOptDouble3) * 100.0d;
            str6 = str;
            String str17 = str12 + "pl_level_" + str6;
            int i4 = sharedPreferences.getInt(str17, 0);
            int i5 = d2 <= -3.0d ? 3 : d2 <= -2.0d ? 2 : d2 <= -1.0d ? 1 : 0;
            if (i5 <= i4) {
                context2 = context;
                sharedPreferences2 = sharedPreferences;
                str5 = " • اکوئیتی $";
            } else {
                editor3.putInt(str17, i5);
                int iIdFor = idFor(str12 + "pl" + str6 + i5);
                String str18 = "🔴 ضرر روزانه " + strOptString + " از \u200e-" + i5 + "٪ گذشت";
                String strFmt = fmt(dOptDouble2);
                String strFmt2 = fmt(d2);
                String strFmt3 = fmt(dOptDouble);
                String strFmt4 = fmt(jSONObject.optDouble("equity"));
                StringBuilder sbAppend = new StringBuilder().append("سود/ضرر امروز $").append(strFmt).append(" (").append(strFmt2).append("٪) • بالانس $").append(strFmt3);
                str5 = " • اکوئیتی $";
                String string2 = sbAppend.append(str5).append(strFmt4).toString();
                context2 = context;
                sharedPreferences2 = sharedPreferences;
                notify(context2, iIdFor, str18, string2);
            }
        }
        if (!strOptString.toUpperCase(Locale.US).contains("FTMO")) {
            d = dOptDouble2;
        } else {
            double dOptDouble4 = jSONObject.optDouble("prop_daily_headroom_pct", 99.0d);
            String str19 = str12 + "headroom_notified_" + str6;
            if (dOptDouble4 >= 2.0d || sharedPreferences2.getBoolean(str19, false)) {
                d = dOptDouble2;
                if (dOptDouble4 >= 2.5d) {
                    editor3.putBoolean(str19, false);
                }
            } else {
                editor3.putBoolean(str19, true);
                d = dOptDouble2;
                notify(context2, idFor(str12 + "headroom" + str6), "🔴 فاصله FTMO تا سقف ضرر روزانه کم شد", "فاصله باقی\u200cمانده فقط " + fmt(dOptDouble4) + "٪ است • سود/ضرر امروز $" + fmt(dOptDouble2) + str5 + fmt(jSONObject.optDouble("equity")));
            }
        }
        double dOptDouble5 = jSONObject.optDouble("prop_total_headroom_pct", 99.0d);
        String str20 = str12 + "total_headroom_notified";
        if (dOptDouble5 < 2.5d && !sharedPreferences2.getBoolean(str20, false)) {
            editor3.putBoolean(str20, true);
            notify(context2, idFor(str12 + "totalhead"), "🔴 فاصله " + strOptString + " تا سقف ضرر کلی کم شد", "فاصله باقی\u200cمانده فقط " + fmt(dOptDouble5) + "٪ از سقف ۱۰٪ است • اکوئیتی $" + fmt(jSONObject.optDouble("equity")));
        } else if (dOptDouble5 >= 3.5d) {
            editor3.putBoolean(str20, false);
        }
        String str21 = str12 + "consec_notified_" + str6;
        if (jSONObject.optInt("consecutive_losses") >= 3 && !sharedPreferences2.getBoolean(str21, false)) {
            editor3.putBoolean(str21, true);
            notify(context2, idFor(str12 + "consec" + str6), "🟠 سه ضرر پیاپی — " + strOptString, "اکسپرت طبق قانون خودش متوقف و ۳۰ دقیقه استراحت می\u200cکند. سود/ضرر امروز $" + fmt(d));
        }
        int iOptInt2 = jSONObject.optInt("positions_count");
        String str22 = str12 + "poscount_notified";
        if (iOptInt2 > 1 && !sharedPreferences2.getBoolean(str22, false)) {
            editor3.putBoolean(str22, true);
            notify(context2, idFor(str12 + "poscount"), "🔴 بیش از یک پوزیشن باز — " + strOptString, iOptInt2 + " پوزیشن هم\u200cزمان دیده شد؛ سقف اکسپرت ۱ پوزیشن است و باید فوراً بررسی شود.");
        } else if (iOptInt2 <= 1) {
            editor3.putBoolean(str22, false);
        }
        String str23 = str2;
        String strOptString2 = jSONObject.optString("dxy_shadow_mode", str23);
        String strOptString3 = jSONObject.optString("dxy_shadow_direction", str23);
        boolean z2 = jSONObject.optBoolean("session_open", false) && ("UNKNOWN".equals(strOptString3) || jSONObject.optLong("dxy_shadow_age_sec", -1L) > 1800);
        String str24 = str12 + "dxy_stale_notified";
        if (z2 && !sharedPreferences2.getBoolean(str24, false)) {
            editor3.putBoolean(str24, true);
            notify(context2, idFor(str12 + "dxystale"), "⚠️ فید DXY قدیمی است — " + strOptString, "جهت شاخص دلار نامشخص است (" + jSONObject.optString("dxy_shadow_status") + "). فید کهنه نامشخص حساب می\u200cشود و ورود را مسدود نمی\u200cکند؛ جمع\u200cکننده سرور بررسی می\u200cشود.");
        } else if (!z2 && ("UP".equals(strOptString3) || "DOWN".equals(strOptString3) || "FLAT".equals(strOptString3))) {
            editor3.putBoolean(str24, false);
        }
        String strOptString4 = jSONObject.optString("dxy_shadow_last_would_block", str23);
        String str25 = str12 + "dxy_would_block_seen";
        if (!strOptString4.isEmpty() && !strOptString4.equals(sharedPreferences2.getString(str25, str23))) {
            editor3.putString(str25, strOptString4);
            notify(context2, idFor(str12 + "dxywb" + strOptString4), "ℹ️ فیلتر DXY — " + strOptString, "فیلتر زنده دلار این ورود را بست: " + strOptString4);
        }
        double dOptDouble6 = jSONObject.optDouble("spread_points", 0.0d);
        double dOptDouble7 = jSONObject.optDouble("spread_cap_points", 0.0d);
        boolean z3 = jSONObject.optBoolean("session_open", false) && dOptDouble7 > 0.0d && dOptDouble6 > dOptDouble7;
        String str26 = str12 + "spread_cap_notified";
        if (z3 && !sharedPreferences2.getBoolean(str26, false)) {
            editor3.putBoolean(str26, true);
            notify(context2, idFor(str12 + "spreadcap"), "🟠 اسپرد بالای سقف ورود — " + strOptString, "اسپرد " + fmt(dOptDouble6) + " پوینت و سقف فعلی " + fmt(dOptDouble7) + " پوینت است؛ اکسپرت تا پایین\u200cآمدن اسپرد ورود نمی\u200cگیرد.");
            i = 0;
        } else if (z3) {
            i = 0;
        } else {
            i = 0;
            editor3.putBoolean(str26, false);
        }
        int iOptInt3 = jSONObject.optInt("losses_today", i);
        String str27 = str12 + "two_loss_notified_" + str6;
        if (iOptInt3 >= 2 && !sharedPreferences2.getBoolean(str27, false)) {
            editor3.putBoolean(str27, true);
            notify(context2, idFor(str12 + "twoloss" + str6), "🛑 توقف دو باخت روزانه — " + strOptString, "امروز " + iOptInt3 + " باخت ثبت شد؛ ورود تازه تا فردا متوقف است. سود/ضرر امروز $" + fmt(d) + ".");
        }
        editor3.apply();
    }


    private static final long REALERT_MS = 3600000L; // 60 min cooldown per alert key

    // Returns true when an alert should fire now: on activation (state change
    // false->true) or after the cooldown while the condition persists.
    // Persists active flag + last-alert time per key in SharedPreferences.
    private static boolean shouldAlert(SharedPreferences prefs, SharedPreferences.Editor editor, String key, boolean active, long cooldownMs) {
        if (!active) {
            editor.putBoolean(key + "_active", false);
            return false;
        }
        long now = System.currentTimeMillis();
        boolean wasActive = prefs.getBoolean(key + "_active", false);
        long lastAt = prefs.getLong(key + "_at", 0L);
        editor.putBoolean(key + "_active", true);
        if (!wasActive || now - lastAt >= cooldownMs) {
            editor.putLong(key + "_at", now);
            return true;
        }
        return false;
    }

    private static void checkKillSwitch(Context context, SharedPreferences prefs, JSONObject status) {
        Boolean kill = null;
        if (status.has("kill_switch") && !status.isNull("kill_switch")) {
            kill = status.optBoolean("kill_switch", false);
        } else {
            JSONArray accounts = status.optJSONArray("accounts");
            if (accounts != null) {
                for (int i = 0; i < accounts.length(); i++) {
                    JSONObject a = accounts.optJSONObject(i);
                    if (a != null && a.has("kill_switch") && !a.isNull("kill_switch")) {
                        if (a.optBoolean("kill_switch", false)) { kill = Boolean.TRUE; break; }
                        kill = Boolean.FALSE;
                    }
                }
            }
        }
        if (kill == null) {
            return; // older server without kill-switch support: stay silent
        }
        SharedPreferences.Editor editor = prefs.edit();
        // Once per activation (no hourly repeat while it stays on).
        if (shouldAlert(prefs, editor, "alert_killswitch", kill.booleanValue(), Long.MAX_VALUE / 2)) {
            notify(context, idFor("killswitch"), "🛑 توقف اضطراری ورود فعال است", "کلید توقف اضطراری (Kill Switch) روشن است؛ ورود تازه در همه ترمینال‌ها متوقف شده تا وقتی از داخل اپ غیرفعالش کنی.");
        }
        editor.apply();
    }

    private static void checkMissingAccounts(Context context, SharedPreferences prefs, JSONArray accounts) {
        if (accounts == null) {
            return;
        }
        java.util.HashSet<String> present = new java.util.HashSet<String>();
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject a = accounts.optJSONObject(i);
            if (a != null) {
                present.add(a.optString("label", "?"));
            }
        }
        String seenRaw = prefs.getString("alert_seen_accounts", "");
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        if (!seenRaw.isEmpty()) {
            for (String label : seenRaw.split("\n")) {
                if (!label.isEmpty()) seen.add(label);
            }
        }
        SharedPreferences.Editor editor = prefs.edit();
        for (String label : seen) {
            String key = "alert_" + label.replaceAll("[^A-Za-z0-9]", "_") + "_missing";
            if (shouldAlert(prefs, editor, key, !present.contains(label), REALERT_MS)) {
                notify(context, idFor(key), "⚠️ حساب " + label + " در وضعیت سرور نیست", "حساب " + label + " در پاسخ /status دیده نمی‌شود؛ ترمینال یا فایل وضعیتش را روی VPS بررسی کن.");
            }
        }
        seen.addAll(present);
        editor.putString("alert_seen_accounts", join(seen));
        editor.apply();
    }

    private static void checkNews(Context context, SharedPreferences sharedPreferences) {
        long j;
        long jRound;
        try {
            JSONObject jSONObjectOptJSONObject = new JSONObject(httpGet("/intel")).optJSONObject("sources");
            if (jSONObjectOptJSONObject != null) {
                jSONObjectOptJSONObject = jSONObjectOptJSONObject.optJSONObject("calendar");
            }
            JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject != null ? jSONObjectOptJSONObject.optJSONArray("events") : null;
            if (jSONArrayOptJSONArray == null) {
                return;
            }
            HashSet hashSet = new HashSet();
            String string = sharedPreferences.getString("alert_news_seen", "");
            if (!string.isEmpty()) {
                for (String str : string.split("\n")) {
                    hashSet.add(str);
                }
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            simpleDateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            int i = 0;
            boolean z = false;
            while (i < jSONArrayOptJSONArray.length()) {
                JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject2 == null) {
                    j = jCurrentTimeMillis;
                } else if ("High".equalsIgnoreCase(jSONObjectOptJSONObject2.optString("impact"))) {
                    try {
                        jRound = (simpleDateFormat.parse(jSONObjectOptJSONObject2.optString("time_utc")).getTime() - jCurrentTimeMillis) / 60000;
                    } catch (Exception e) {
                        jRound = Math.round(jSONObjectOptJSONObject2.optDouble("in_hours", 99.0d) * 60.0d);
                    }
                    j = jCurrentTimeMillis;
                    if (jRound >= 0 && jRound <= 30) {
                        String str2 = jSONObjectOptJSONObject2.optString("title") + "|" + jSONObjectOptJSONObject2.optString("time_utc");
                        if (!hashSet.contains(str2)) {
                            hashSet.add(str2);
                            notify(context, idFor("news" + str2), "📰 خبر پراثر دلاری نزدیک است", jSONObjectOptJSONObject2.optString("title") + " — حدود " + Math.max(0L, jRound) + " دقیقه دیگر (" + IranTime.utcToTehran(jSONObjectOptJSONObject2.optString("time_utc")) + " تهران). ورود اکسپرت حول خبر متوقف می\u200cشود.");
                            z = true;
                        }
                    }
                } else {
                    j = jCurrentTimeMillis;
                }
                i++;
                jCurrentTimeMillis = j;
            }
            if (z) {
                ArrayList arrayList = new ArrayList(hashSet);
                while (arrayList.size() > 30) {
                    arrayList.remove(0);
                }
                sharedPreferences.edit().putString("alert_news_seen", join(new HashSet(arrayList))).apply();
            }
        } catch (Exception e2) {
        }
    }

    private static String sig(JSONObject jSONObject) {
        return jSONObject.optString("open_time") + "|" + jSONObject.optString("type") + "|" + jSONObject.optDouble("open_price");
    }

    private static String join(Set<String> set) {
        StringBuilder sb = new StringBuilder();
        for (String str : set) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(str);
        }
        return sb.toString();
    }

    private static String dayKey(JSONObject jSONObject) {
        String strOptString = jSONObject.optString("server_time", "");
        return strOptString.length() >= 10 ? strOptString.substring(0, 10) : new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static int idFor(String str) {
        return (str.hashCode() & 1073741823) + 1000;
    }

    static String fmt(double d) {
        return String.format(Locale.US, "%,.2f", Double.valueOf(d));
    }

    static String httpGet(String str) throws Exception {
        try {
            return httpGetBase(LiveConfig.BASE, str);
        } catch (Exception e) {
            return httpGetBase(LiveConfig.FALLBACK, str);
        }
    }

    static String httpGetBase(String str, String str2) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str + str2).openConnection();
        httpURLConnection.setConnectTimeout(8000);
        httpURLConnection.setReadTimeout(8000);
        httpURLConnection.setRequestProperty("Authorization", "Bearer " + LiveConfig.TOKEN);
        int responseCode = httpURLConnection.getResponseCode();
        InputStream inputStream = responseCode == 200 ? httpURLConnection.getInputStream() : httpURLConnection.getErrorStream();
        StringBuilder sb = new StringBuilder();
        byte[] bArr = new byte[4096];
        if (inputStream != null) {
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                sb.append(new String(bArr, 0, i, "UTF-8"));
            }
        }
        if (responseCode != 200) {
            throw new Exception("HTTP " + responseCode);
        }
        return sb.toString();
    }

    static boolean notificationsAllowed(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            return context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0;
        }
        NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
        return notificationManager != null && notificationManager.areNotificationsEnabled();
    }

    static void notify(Context context, int i, String str, String str2) {
        NotificationManager notificationManager;
        if (notificationsAllowed(context) && (notificationManager = (NotificationManager) context.getSystemService("notification")) != null) {
            if (notificationManager.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel notificationChannel = new NotificationChannel(CHANNEL, "هشدارهای EA اسکلپر", 4);
                notificationChannel.setDescription("باز/بسته\u200cشدن پوزیشن، ضرر روزانه، قطعی داده و خبر پراثر");
                notificationManager.createNotificationChannel(notificationChannel);
            }
            Intent intent = new Intent(context, (Class<?>) MainActivity.class);
            intent.setFlags(335544320);
            PendingIntent activity = PendingIntent.getActivity(context, i, intent, 201326592);
            int identifier = context.getResources().getIdentifier("ic_stat_alert", "drawable", context.getPackageName());
            Notification.Builder builder = new Notification.Builder(context, CHANNEL);
            if (identifier == 0) {
                identifier = android.R.drawable.stat_sys_warning;
            }
            notificationManager.notify(i, builder.setSmallIcon(identifier).setContentTitle(str).setContentText(str2).setStyle(new Notification.BigTextStyle().bigText(str2)).setContentIntent(activity).setAutoCancel(true).setCategory("alarm").build());
        }
    }

    static void sendTest(Context context) {
        notify(context, idFor("test" + System.currentTimeMillis()), "🔔 هشدار آزمایشی EA اسکلپر", "هشدارهای گوشی فعال\u200cاند. باز/بسته\u200cشدن پوزیشن، ضرر روزانه، قطعی داده و خبر پراثر همین\u200cجا می\u200cآیند.");
    }
}
