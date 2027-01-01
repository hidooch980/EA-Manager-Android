package com.molido.eamanager;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.chrono.ChronoLocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
final class SessionLog {
    static final String DAY1_SPLIT_NOTE = "روز اول تست (۲۱ دسامبر ۲۰۲۶) دوپاره بود: بیشتر روز نسخه ۳٫۱۵ اکسپرت، بعد نسخه ۳٫۳۱ و سپس ۳٫۳۲؛ نتیجه این روز را جدا از بقیه روزها داوری کن.";
    static final String FIRST_KEY = "auto_log_first_date";
    static final String KEY = "auto_session_logs";
    static final int TEST_DAYS = 14;
    static final LocalDate TEST_START = LocalDate.of(2026, 12, 21);
    private static final Object LOCK = new Object();

    private SessionLog() {
    }

    static double spreadCap(double d) {
        if (d <= 0.0d) {
            return 50.0d;
        }
        return Math.min(60.0d, Math.max(50.0d, d * 0.12d));
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("ea_manager", 0);
    }

    static String accountKey(String str) {
        String upperCase = str == null ? "" : str.toUpperCase(Locale.US);
        if (upperCase.contains("TREND")) {
            return "shadow_trend";
        }
        if (upperCase.contains("RANGE")) {
            return "shadow_range";
        }
        if (upperCase.contains("BREAKOUT")) {
            return "shadow_breakout";
        }
        if (upperCase.contains("FXOVA")) {
            return "shadow_fxova";
        }
        if (upperCase.contains("SHADOW") || upperCase.contains("ICHI")) {
            return "shadow";
        }
        return upperCase.contains("FTMO") ? "ftmo" : "robo";
    }

    static double fallbackStart(String str) {
        if ("ftmo".equals(str)) {
            return 200000.0d;
        }
        if ("shadow_fxova".equals(str)) {
            return 10000.0d;
        }
        return str.startsWith("shadow") ? 100000.0d : 99200.91d;
    }

    static JSONArray load(Context context) {
        try {
            String string = prefs(context).getString(KEY, "");
            if (string != null && !string.isEmpty()) {
                return new JSONArray(string);
            }
            return new JSONArray();
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    static List<JSONObject> records(Context context) {
        JSONArray jSONArrayLoad = load(context);
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < jSONArrayLoad.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayLoad.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                arrayList.add(jSONObjectOptJSONObject);
            }
        }
        arrayList.sort(new Comparator() { // from class: com.molido.eamanager.SessionLog$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return SessionLog.lambda$records$0((JSONObject) obj, (JSONObject) obj2);
            }
        });
        return arrayList;
    }

    static /* synthetic */ int lambda$records$0(JSONObject jSONObject, JSONObject jSONObject2) {
        int iCompareTo = jSONObject2.optString("date").compareTo(jSONObject.optString("date"));
        return iCompareTo != 0 ? iCompareTo : jSONObject.optString("account").compareTo(jSONObject2.optString("account"));
    }

    static JSONObject find(Context context, String str, String str2) {
        for (JSONObject jSONObject : records(context)) {
            if (str.equals(jSONObject.optString("date")) && str2.equals(jSONObject.optString("account"))) {
                return jSONObject;
            }
        }
        return null;
    }

    static void recordFromStatus(Context context, JSONObject jSONObject) {
        if (context == null || jSONObject == null) {
            return;
        }
        synchronized (LOCK) {
            try {
                recordLocked(context, jSONObject);
            } catch (Exception e) {
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:75:0x027c  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x02f2  */
    /* JADX WARN: Removed duplicated region for block: B:84:0x0307  */
    /* JADX WARN: Removed duplicated region for block: B:90:0x031e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private static void recordLocked(Context context, JSONObject jSONObject) throws Exception {
        SharedPreferences sharedPreferences;
        LocalDate localDate;
        String str = null;
        JSONArray jSONArray;
        String str2 = null;
        String str3 = null;
        String str4 = null;
        String str5 = null;
        String str6 = null;
        String str7 = null;
        String str8 = null;
        int i;
        String str9 = null;
        boolean z;
        LocalDate localDatePlusDays;
        ChronoLocalDate chronoLocalDate;
        SharedPreferences sharedPreferences2;
        String[] strArr;
        int i2;
        JSONArray jSONArray2;
        String str10 = null;
        JSONObject jSONObjectOptJSONObject;
        String str11 = null;
        SharedPreferences sharedPreferences3;
        LocalDate localDate2;
        String str12 = null;
        JSONArray jSONArray3;
        JSONArray jSONArray4;
        String str13 = null;
        int i3;
        String str14 = null;
        String str15 = null;
        String str16 = null;
        String str17 = null;
        String str18 = null;
        String str19 = null;
        String str20 = null;
        double d;
        double d2;
        boolean z2;
        boolean z5 = false;
        double d3;
        String str21 = null;
        String str22 = null;
        JSONObject jSONObject2;
        JSONObject jSONObject3;
        String strOptString;
        double d4;
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        LocalDate localDateNow = LocalDate.now(IranTime.TEHRAN);
        String str23 = FIRST_KEY;
        if (!sharedPreferencesPrefs.contains(FIRST_KEY)) {
            sharedPreferencesPrefs.edit().putString(FIRST_KEY, localDateNow.toString()).apply();
        }
        JSONArray jSONArrayLoad = load(context);
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("accounts");
        String str24 = "auto";
        String str25 = "source";
        String str26 = "missed";
        String str27 = "updated_ms";
        String str28 = "label";
        String str29 = "note";
        String str30 = "account";
        String str31 = "date";
        if (jSONArrayOptJSONArray != null) {
            int i4 = 0;
            z = false;
            while (i4 < jSONArrayOptJSONArray.length()) {
                JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i4);
                if (jSONObjectOptJSONObject2 != null) {
                    jSONArray4 = jSONArrayOptJSONArray;
                    if (jSONObjectOptJSONObject2.has("error")) {
                        sharedPreferences3 = sharedPreferencesPrefs;
                        localDate2 = localDateNow;
                        str12 = str23;
                        jSONArray3 = jSONArrayLoad;
                        str13 = str24;
                        i3 = i4;
                        str14 = str26;
                        str15 = str27;
                        str16 = str28;
                        str17 = str29;
                        str18 = str30;
                        str19 = str31;
                        str20 = str25;
                    } else {
                        str12 = str23;
                        if (jSONObjectOptJSONObject2.optInt("file_age_sec", 9999) > 300) {
                            sharedPreferences3 = sharedPreferencesPrefs;
                            localDate2 = localDateNow;
                            jSONArray3 = jSONArrayLoad;
                            str13 = str24;
                            i3 = i4;
                            str14 = str26;
                            str15 = str27;
                            str16 = str28;
                            str17 = str29;
                            str18 = str30;
                            str19 = str31;
                            str20 = str25;
                        } else {
                            IranTime.updateFrom(jSONObjectOptJSONObject2);
                            String strOptString2 = jSONObjectOptJSONObject2.optString("server_time", "");
                            localDate2 = localDateNow;
                            i3 = i4;
                            if (strOptString2.length() < 16) {
                                sharedPreferences3 = sharedPreferencesPrefs;
                                jSONArray3 = jSONArrayLoad;
                                str13 = str24;
                                str14 = str26;
                                str15 = str27;
                                str16 = str28;
                                str17 = str29;
                                str18 = str30;
                                str19 = str31;
                                str20 = str25;
                            } else {
                                sharedPreferences3 = sharedPreferencesPrefs;
                                String strReplace = strOptString2.substring(0, 10).replace('.', '-');
                                try {
                                    String str32 = str27;
                                    try {
                                        int i5 = (Integer.parseInt(strOptString2.substring(11, 13)) * 60) + Integer.parseInt(strOptString2.substring(TEST_DAYS, 16));
                                        String str33 = str29;
                                        boolean z3 = jSONObjectOptJSONObject2.optInt("trades_today") > 0 || Math.abs(jSONObjectOptJSONObject2.optDouble("day_pl")) > 1.0E-4d || jSONObjectOptJSONObject2.optInt("positions_count") > 0;
                                        String str34 = str24;
                                        if (i5 >= 600 || z3) {
                                            String strOptString3 = jSONObjectOptJSONObject2.optString(str28, "?");
                                            String strAccountKey = accountKey(strOptString3);
                                            String str35 = str25;
                                            double dOptDouble = jSONObjectOptJSONObject2.optDouble("start_balance");
                                            double d5 = 0.0d;
                                            if (dOptDouble <= 0.0d) {
                                                dOptDouble = fallbackStart(strAccountKey);
                                            }
                                            double d6 = dOptDouble;
                                            String str36 = strAccountKey;
                                            String str37 = str26;
                                            double dOptDouble2 = jSONObjectOptJSONObject2.optDouble("balance");
                                            String str38 = str28;
                                            double dOptDouble3 = jSONObjectOptJSONObject2.optDouble("equity");
                                            String str39 = str30;
                                            String str40 = str31;
                                            double dOptDouble4 = jSONObjectOptJSONObject2.optDouble("day_pl");
                                            double d7 = dOptDouble2 - dOptDouble4;
                                            if (d7 > 0.0d) {
                                                d2 = (dOptDouble4 / d7) * 100.0d;
                                                d = dOptDouble2;
                                            } else {
                                                d = dOptDouble2;
                                                d2 = 0.0d;
                                            }
                                            double d8 = d2;
                                            double d9 = dOptDouble3 - d6;
                                            boolean z4 = i5 >= 1320;
                                            int i6 = 0;
                                            while (true) {
                                                if (i6 >= jSONArrayLoad.length()) {
                                                    z2 = z4;
                                                    d3 = d6;
                                                    str21 = str36;
                                                    str22 = str39;
                                                    str19 = str40;
                                                    jSONObject2 = null;
                                                    break;
                                                }
                                                JSONObject jSONObjectOptJSONObject3 = jSONArrayLoad.optJSONObject(i6);
                                                if (jSONObjectOptJSONObject3 != null) {
                                                    z2 = z4;
                                                    d3 = d6;
                                                    str19 = str40;
                                                    if (!strReplace.equals(jSONObjectOptJSONObject3.optString(str19))) {
                                                        str21 = str36;
                                                        str22 = str39;
                                                    } else {
                                                        str22 = str39;
                                                        String strOptString4 = jSONObjectOptJSONObject3.optString(str22);
                                                        jSONObject2 = jSONObjectOptJSONObject3;
                                                        str21 = str36;
                                                        if (str21.equals(strOptString4)) {
                                                            break;
                                                        }
                                                    }
                                                } else {
                                                    z2 = z4;
                                                    d3 = d6;
                                                    str21 = str36;
                                                    str22 = str39;
                                                    str19 = str40;
                                                }
                                                i6++;
                                                str40 = str19;
                                                str39 = str22;
                                                str36 = str21;
                                                z4 = z2;
                                                d6 = d3;
                                            }
                                            if (jSONObject2 == null) {
                                                jSONObject3 = new JSONObject();
                                                jSONArrayLoad.put(jSONObject3);
                                            } else {
                                                jSONObject3 = jSONObject2;
                                            }
                                            if (jSONObject3.optBoolean("finalized")) {
                                                str14 = str37;
                                                z5 = jSONObject3.optBoolean(str14) ? false : true;
                                                jSONArray3 = jSONArrayLoad;
                                                strOptString = jSONObject3.optString("user_note", "");
                                                jSONObject3.put(str19, strReplace);
                                                jSONObject3.put(str22, str21);
                                                str18 = str22;
                                                str16 = str38;
                                                jSONObject3.put(str16, strOptString3);
                                                jSONObject3.put("day_pl", dOptDouble4);
                                                jSONObject3.put("day_pct", d8);
                                                jSONObject3.put("trades", jSONObjectOptJSONObject2.optInt("trades_today"));
                                                jSONObject3.put("wins", jSONObjectOptJSONObject2.optInt("wins_today"));
                                                jSONObject3.put("losses", jSONObjectOptJSONObject2.optInt("losses_today"));
                                                jSONObject3.put("gross_win", jSONObjectOptJSONObject2.optDouble("gross_win_today"));
                                                jSONObject3.put("gross_loss", jSONObjectOptJSONObject2.optDouble("gross_loss_today"));
                                                jSONObject3.put("balance", d);
                                                jSONObject3.put("equity", dOptDouble3);
                                                d4 = d3;
                                                jSONObject3.put("start_balance", d4);
                                                jSONObject3.put("cumulative", d9);
                                                if (d4 > 0.0d) {
                                                    d5 = 100.0d * (d9 / d4);
                                                }
                                                jSONObject3.put("cumulative_pct", d5);
                                                jSONObject3.put("positions_left", jSONObjectOptJSONObject2.optInt("positions_count"));
                                                jSONObject3.put("floating_pl", jSONObjectOptJSONObject2.optDouble("floating_pl"));
                                                jSONObject3.put("daily_headroom_pct", jSONObjectOptJSONObject2.optDouble("prop_daily_headroom_pct"));
                                                jSONObject3.put("total_headroom_pct", jSONObjectOptJSONObject2.optDouble("prop_total_headroom_pct"));
                                                jSONObject3.put("session_open", jSONObjectOptJSONObject2.optBoolean("session_open"));
                                                jSONObject3.put("news_blocked", jSONObjectOptJSONObject2.optBoolean("news_blocked"));
                                                jSONObject3.put("spread_points", jSONObjectOptJSONObject2.optDouble("spread_points"));
                                                jSONObject3.put("trend", jSONObjectOptJSONObject2.optString("trend"));
                                                jSONObject3.put("status_text", jSONObjectOptJSONObject2.optString("status"));
                                                jSONObject3.put("finalized", !z2 || z5);
                                                jSONObject3.put(str14, false);
                                                str13 = str34;
                                                str20 = str35;
                                                jSONObject3.put(str20, str13);
                                                if (!strOptString.isEmpty()) {
                                                    jSONObject3.put("user_note", strOptString);
                                                }
                                                jSONObject3.put("ea_version", jSONObjectOptJSONObject2.optString("version"));
                                                String strAutoNote = autoNote(jSONObjectOptJSONObject2, strReplace, !z2 || z5);
                                                str17 = str33;
                                                jSONObject3.put(str17, strAutoNote);
                                                str15 = str32;
                                                jSONObject3.put(str15, System.currentTimeMillis());
                                                sharedPreferences3.edit().putFloat(str21 + "_start", (float) d4).apply();
                                                z = true;
                                            } else {
                                                str14 = str37;
                                            }
                                            jSONArray3 = jSONArrayLoad;
                                            strOptString = jSONObject3.optString("user_note", "");
                                            jSONObject3.put(str19, strReplace);
                                            jSONObject3.put(str22, str21);
                                            str18 = str22;
                                            str16 = str38;
                                            jSONObject3.put(str16, strOptString3);
                                            jSONObject3.put("day_pl", dOptDouble4);
                                            jSONObject3.put("day_pct", d8);
                                            jSONObject3.put("trades", jSONObjectOptJSONObject2.optInt("trades_today"));
                                            jSONObject3.put("wins", jSONObjectOptJSONObject2.optInt("wins_today"));
                                            jSONObject3.put("losses", jSONObjectOptJSONObject2.optInt("losses_today"));
                                            jSONObject3.put("gross_win", jSONObjectOptJSONObject2.optDouble("gross_win_today"));
                                            jSONObject3.put("gross_loss", jSONObjectOptJSONObject2.optDouble("gross_loss_today"));
                                            jSONObject3.put("balance", d);
                                            jSONObject3.put("equity", dOptDouble3);
                                            d4 = d3;
                                            jSONObject3.put("start_balance", d4);
                                            jSONObject3.put("cumulative", d9);
                                            if (d4 > 0.0d) {
                                            }
                                            jSONObject3.put("cumulative_pct", d5);
                                            jSONObject3.put("positions_left", jSONObjectOptJSONObject2.optInt("positions_count"));
                                            jSONObject3.put("floating_pl", jSONObjectOptJSONObject2.optDouble("floating_pl"));
                                            jSONObject3.put("daily_headroom_pct", jSONObjectOptJSONObject2.optDouble("prop_daily_headroom_pct"));
                                            jSONObject3.put("total_headroom_pct", jSONObjectOptJSONObject2.optDouble("prop_total_headroom_pct"));
                                            jSONObject3.put("session_open", jSONObjectOptJSONObject2.optBoolean("session_open"));
                                            jSONObject3.put("news_blocked", jSONObjectOptJSONObject2.optBoolean("news_blocked"));
                                            jSONObject3.put("spread_points", jSONObjectOptJSONObject2.optDouble("spread_points"));
                                            jSONObject3.put("trend", jSONObjectOptJSONObject2.optString("trend"));
                                            jSONObject3.put("status_text", jSONObjectOptJSONObject2.optString("status"));
                                            if (z2) {
                                                jSONObject3.put("finalized", !z2 || z5);
                                                jSONObject3.put(str14, false);
                                                str13 = str34;
                                                str20 = str35;
                                                jSONObject3.put(str20, str13);
                                                if (!strOptString.isEmpty()) {
                                                }
                                                jSONObject3.put("ea_version", jSONObjectOptJSONObject2.optString("version"));
                                                if (z2) {
                                                    String strAutoNote2 = autoNote(jSONObjectOptJSONObject2, strReplace, !z2 || z5);
                                                    str17 = str33;
                                                    jSONObject3.put(str17, strAutoNote2);
                                                    str15 = str32;
                                                    jSONObject3.put(str15, System.currentTimeMillis());
                                                    sharedPreferences3.edit().putFloat(str21 + "_start", (float) d4).apply();
                                                    z = true;
                                                }
                                            }
                                        } else {
                                            jSONArray3 = jSONArrayLoad;
                                            str20 = str25;
                                            str14 = str26;
                                            str16 = str28;
                                            str18 = str30;
                                            str19 = str31;
                                            str17 = str33;
                                            str15 = str32;
                                            str13 = str34;
                                        }
                                    } catch (Exception e) {
                                        jSONArray3 = jSONArrayLoad;
                                        str13 = str24;
                                        str14 = str26;
                                        str16 = str28;
                                        str17 = str29;
                                        str18 = str30;
                                        str19 = str31;
                                        str15 = str32;
                                        str20 = str25;
                                        str31 = str19;
                                        str27 = str15;
                                        str28 = str16;
                                        str26 = str14;
                                        str25 = str20;
                                        str23 = str12;
                                        localDateNow = localDate2;
                                        jSONArrayLoad = jSONArray3;
                                        str30 = str18;
                                        i4 = i3 + 1;
                                        str29 = str17;
                                        str24 = str13;
                                        jSONArrayOptJSONArray = jSONArray4;
                                        sharedPreferencesPrefs = sharedPreferences3;
                                    }
                                } catch (Exception e2) {
                                    jSONArray3 = jSONArrayLoad;
                                    str13 = str24;
                                    str14 = str26;
                                    str15 = str27;
                                    str16 = str28;
                                    str17 = str29;
                                    str18 = str30;
                                    str19 = str31;
                                }
                            }
                        }
                    }
                } else {
                    sharedPreferences3 = sharedPreferencesPrefs;
                    localDate2 = localDateNow;
                    str12 = str23;
                    jSONArray3 = jSONArrayLoad;
                    jSONArray4 = jSONArrayOptJSONArray;
                    str13 = str24;
                    i3 = i4;
                    str14 = str26;
                    str15 = str27;
                    str16 = str28;
                    str17 = str29;
                    str18 = str30;
                    str19 = str31;
                    str20 = str25;
                }
                str31 = str19;
                str27 = str15;
                str28 = str16;
                str26 = str14;
                str25 = str20;
                str23 = str12;
                localDateNow = localDate2;
                jSONArrayLoad = jSONArray3;
                str30 = str18;
                i4 = i3 + 1;
                str29 = str17;
                str24 = str13;
                jSONArrayOptJSONArray = jSONArray4;
                sharedPreferencesPrefs = sharedPreferences3;
            }
            sharedPreferences = sharedPreferencesPrefs;
            localDate = localDateNow;
            str = str23;
            jSONArray = jSONArrayLoad;
            str2 = str24;
            str3 = str26;
            str4 = str27;
            str5 = str28;
            str6 = str29;
            str7 = str30;
            str8 = str31;
            i = 0;
            str9 = str25;
        } else {
            sharedPreferences = sharedPreferencesPrefs;
            localDate = localDateNow;
            str = FIRST_KEY;
            jSONArray = jSONArrayLoad;
            str2 = "auto";
            str3 = "missed";
            str4 = "updated_ms";
            str5 = "label";
            str6 = "note";
            str7 = "account";
            str8 = "date";
            i = 0;
            str9 = "source";
            z = false;
        }
        SharedPreferences sharedPreferences4 = sharedPreferences;
        try {
            localDatePlusDays = LocalDate.parse(sharedPreferences4.getString(str, localDate.toString()));
        } catch (Exception e3) {
            localDatePlusDays = localDate;
        }
        LocalDate localDate3 = TEST_START;
        if (localDatePlusDays.isBefore(localDate3)) {
            localDatePlusDays = localDate3;
        }
        while (true) {
            ChronoLocalDate chronoLocalDate2 = localDate;
            if (!localDatePlusDays.isBefore(chronoLocalDate2)) {
                break;
            }
            DayOfWeek dayOfWeek = localDatePlusDays.getDayOfWeek();
            if (dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY) {
                String[] strArr2 = {"robo", "ftmo"};
                int i7 = i;
                while (i7 < 2) {
                    String str41 = strArr2[i7];
                    while (true) {
                        chronoLocalDate = chronoLocalDate2;
                        if (i >= jSONArray.length()) {
                            sharedPreferences2 = sharedPreferences4;
                            strArr = strArr2;
                            i2 = i7;
                            jSONArray2 = jSONArray;
                            str10 = str7;
                            jSONObjectOptJSONObject = null;
                            break;
                        }
                        strArr = strArr2;
                        jSONArray2 = jSONArray;
                        jSONObjectOptJSONObject = jSONArray2.optJSONObject(i);
                        if (jSONObjectOptJSONObject != null) {
                            sharedPreferences2 = sharedPreferences4;
                            i2 = i7;
                            if (localDatePlusDays.toString().equals(jSONObjectOptJSONObject.optString(str8))) {
                                str10 = str7;
                                if (str41.equals(jSONObjectOptJSONObject.optString(str10))) {
                                    break;
                                }
                            }
                            i++;
                            str7 = str10;
                            jSONArray = jSONArray2;
                            strArr2 = strArr;
                            i7 = i2;
                            chronoLocalDate2 = chronoLocalDate;
                            sharedPreferences4 = sharedPreferences2;
                        } else {
                            sharedPreferences2 = sharedPreferences4;
                            i2 = i7;
                        }
                        str10 = str7;
                        i++;
                        str7 = str10;
                        jSONArray = jSONArray2;
                        strArr2 = strArr;
                        i7 = i2;
                        chronoLocalDate2 = chronoLocalDate;
                        sharedPreferences4 = sharedPreferences2;
                    }
                    if (jSONObjectOptJSONObject == null) {
                        JSONObject jSONObject4 = new JSONObject();
                        jSONObject4.put(str8, localDatePlusDays.toString());
                        jSONObject4.put(str10, str41);
                        jSONObject4.put(str5, "ftmo".equals(str41) ? "FTMO" : "RoboForex");
                        jSONObject4.put(str3, true);
                        jSONObject4.put("finalized", true);
                        jSONObject4.put(str9, str2);
                        if ((localDatePlusDays.getMonthValue() == 12 && localDatePlusDays.getDayOfMonth() == 25) || (localDatePlusDays.getMonthValue() == 1 && localDatePlusDays.getDayOfMonth() == 1)) {
                            str11 = "تعطیل بازار (کریسمس/سال نو) یا داده\u200cای ثبت نشد؛ عددی ساخته نشده است.";
                        } else {
                            str11 = "داده این روز در دسترس نبود (اپ/گوشی خاموش یا قطعی)؛ سود و ضرر این روز ثبت نشده و عددی ساخته نشده است.";
                        }
                        jSONObject4.put(str6, str11);
                        jSONObject4.put(str4, System.currentTimeMillis());
                        jSONArray2.put(jSONObject4);
                        z = true;
                    } else if (!jSONObjectOptJSONObject.optBoolean("finalized")) {
                        jSONObjectOptJSONObject.put("finalized", true);
                        jSONObjectOptJSONObject.put(str6, jSONObjectOptJSONObject.optString(str6) + " (نهایی\u200cشده با آخرین داده درون\u200cسشن؛ داده لحظه بستن سشن در دسترس نبود.)");
                        jSONObjectOptJSONObject.put(str4, System.currentTimeMillis());
                        z = true;
                    }
                    i7 = i2 + 1;
                    str7 = str10;
                    jSONArray = jSONArray2;
                    strArr2 = strArr;
                    chronoLocalDate2 = chronoLocalDate;
                    sharedPreferences4 = sharedPreferences2;
                    i = 0;
                }
            }
            localDate = (LocalDate) chronoLocalDate2;
            localDatePlusDays = localDatePlusDays.plusDays(1L);
            str7 = str7;
            jSONArray = jSONArray;
            sharedPreferences4 = sharedPreferences4;
            i = 0;
        }
        SharedPreferences sharedPreferences5 = sharedPreferences4;
        JSONArray jSONArray5 = jSONArray;
        if (z) {
            sharedPreferences5.edit().putString(KEY, jSONArray5.toString()).apply();
        }
    }

    private static String autoNote(JSONObject jSONObject, String str, boolean z) {
        StringBuilder sb = new StringBuilder();
        sb.append(z ? "سشن بسته و ثبت نهایی شد" : "ثبت درون\u200cسشن (خودکار به\u200cروز می\u200cشود)");
        sb.append(" • ").append(jSONObject.optBoolean("session_open") ? "سشن باز" : "سشن بسته");
        sb.append(" • خبر ").append(jSONObject.optBoolean("news_blocked") ? "مسدود" : "آزاد");
        sb.append(" • اسپرد ").append(fmt(jSONObject.optDouble("spread_points"))).append(" پوینت (سقف ورود فعلی ").append(fmt(spreadCap(jSONObject.optDouble("atr_points")))).append(" پوینت، نسبی ۵۰ تا ۶۰)");
        sb.append(" • روند ").append(jSONObject.optString("trend"));
        if (jSONObject.optInt("positions_count") > 0) {
            sb.append(" • پوزیشن باز مانده: ").append(jSONObject.optInt("positions_count")).append(" (شناور $").append(fmt(jSONObject.optDouble("floating_pl"))).append(")");
        } else {
            sb.append(" • بدون پوزیشن باز");
        }
        if (jSONObject.optInt("trades_today") == 0) {
            sb.append(" • معامله\u200cای زده نشد: ").append(jSONObject.optString("status"));
        }
        if ("2026-12-21".equals(str)) {
            sb.append(" • ").append(DAY1_SPLIT_NOTE);
        }
        return sb.toString();
    }

    static void setUserNote(Context context, String str, String str2, String str3) {
        synchronized (LOCK) {
            try {
                try {
                    JSONArray jSONArrayLoad = load(context);
                    for (int i = 0; i < jSONArrayLoad.length(); i++) {
                        JSONObject jSONObjectOptJSONObject = jSONArrayLoad.optJSONObject(i);
                        if (jSONObjectOptJSONObject != null && str.equals(jSONObjectOptJSONObject.optString("date")) && str2.equals(jSONObjectOptJSONObject.optString("account"))) {
                            if (str3 == null || str3.trim().isEmpty()) {
                                jSONObjectOptJSONObject.remove("user_note");
                            } else {
                                jSONObjectOptJSONObject.put("user_note", str3.trim());
                            }
                            prefs(context).edit().putString(KEY, jSONArrayLoad.toString()).apply();
                            return;
                        }
                    }
                } catch (Throwable th) {
                    throw th;
                }
            } catch (Exception e) {
            }
        }
    }

    static class Totals {
        double dayPl;
        int days;
        int finalizedDays;
        double grossLoss;
        double grossWin;
        int losses;
        int missedDays;
        int trades;
        int wins;
        double worstDay;

        Totals() {
        }
    }

    static Totals totals(Context context, String str) {
        Totals totals = new Totals();
        HashSet hashSet = new HashSet();
        HashSet hashSet2 = new HashSet();
        totals.worstDay = 0.0d;
        for (JSONObject jSONObject : records(context)) {
            if (str == null || str.equals(jSONObject.optString("account"))) {
                if (str != null || !jSONObject.optString("account").startsWith("shadow")) {
                    if (jSONObject.optBoolean("missed")) {
                        totals.missedDays++;
                    } else {
                        hashSet.add(jSONObject.optString("date"));
                        if (jSONObject.optBoolean("finalized")) {
                            hashSet2.add(jSONObject.optString("date"));
                        }
                        totals.trades += jSONObject.optInt("trades");
                        totals.wins += jSONObject.optInt("wins");
                        totals.losses += jSONObject.optInt("losses");
                        totals.dayPl += jSONObject.optDouble("day_pl");
                        totals.grossWin += jSONObject.optDouble("gross_win");
                        totals.grossLoss += Math.abs(jSONObject.optDouble("gross_loss"));
                        totals.worstDay = Math.min(totals.worstDay, jSONObject.optDouble("day_pl"));
                    }
                }
            }
        }
        totals.days = hashSet.size();
        totals.finalizedDays = hashSet2.size();
        return totals;
    }

    static int testDayNumber() {
        return (int) Math.max(0L, Math.min(14L, ChronoUnit.DAYS.between(TEST_START, LocalDate.now(IranTime.TEHRAN)) + 1));
    }

    static String fmt(double d) {
        return String.format(Locale.US, "%,.2f", Double.valueOf(d));
    }

    static String signed(double d) {
        return (d >= 0.0d ? "+$" : "-$") + fmt(Math.abs(d));
    }

    static String exportText(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("📒 دفتر ثبت خودکار سشن\u200cهای EA اسکلپر طلا\n");
        sb.append("تست فوروارد ۱۴ روزه — روز ").append(testDayNumber()).append(" از ").append(TEST_DAYS).append(" (شروع ۲۱ دسامبر ۲۰۲۶)\n");
        sb.append(DAY1_SPLIT_NOTE).append("\n");
        Object obj = null;
        Totals totals = totals(context, null);
        sb.append("مجموع ثبت\u200cشده: ").append(signed(totals.dayPl)).append(" • ").append(totals.trades).append(" معامله (برد ").append(totals.wins).append(" / باخت ").append(totals.losses).append(")").append(" • ").append(totals.days).append(" روز ثبت\u200cشده");
        if (totals.missedDays > 0) {
            sb.append(" • ").append(totals.missedDays).append(" رکورد بدون داده");
        }
        sb.append("\n");
        for (JSONObject jSONObject : records(context)) {
            String strOptString = jSONObject.optString("date");
            if (!strOptString.equals(obj)) {
                sb.append("\n— ").append(strOptString).append(" (تهران)\n");
                obj = strOptString;
            }
            sb.append(jSONObject.optString("label")).append(": ");
            if (jSONObject.optBoolean("missed")) {
                sb.append("داده ثبت نشده — ").append(jSONObject.optString("note")).append("\n");
            } else {
                sb.append(signed(jSONObject.optDouble("day_pl"))).append(" (").append(fmt(jSONObject.optDouble("day_pct"))).append("٪)").append(" • ").append(jSONObject.optInt("trades")).append(" معامله (برد ").append(jSONObject.optInt("wins")).append(" / باخت ").append(jSONObject.optInt("losses")).append(")").append(" • بالانس $").append(fmt(jSONObject.optDouble("balance"))).append(" • تجمعی ").append(signed(jSONObject.optDouble("cumulative"))).append(jSONObject.optBoolean("finalized") ? " • نهایی" : " • درون\u200cسشن").append("\n");
                if (!jSONObject.optString("user_note").isEmpty()) {
                    sb.append("  یادداشت: ").append(jSONObject.optString("user_note")).append("\n");
                }
            }
        }
        if (totals.days == 0 && totals.missedDays == 0) {
            sb.append("\nهنوز سشنی ثبت نشده؛ با اولین داده زنده سشن، ثبت خودکار شروع می\u200cشود.\n");
        }
        return sb.toString();
    }
}
