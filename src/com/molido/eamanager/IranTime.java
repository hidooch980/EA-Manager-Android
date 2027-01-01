package com.molido.eamanager;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONObject;

/* loaded from: classes.dex */
class IranTime {
    static final ZoneId TEHRAN = ZoneId.of("Asia/Tehran");
    static int offsetMin = 90;
    private static final DateTimeFormatter OUT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US);

    IranTime() {
    }

    static void updateFrom(JSONObject jSONObject) {
        if (jSONObject == null) {
            return;
        }
        try {
            if (jSONObject.optLong("server_time_unix", 0L) <= 0) {
                return;
            }
            long jRound = Math.round(((LocalDateTime.now(TEHRAN).toEpochSecond(ZoneOffset.UTC) - jSONObject.optLong("server_time_unix", 0L)) - Math.max(0, jSONObject.optInt("file_age_sec", 0))) / 1800.0d) * 30;
            if (jRound < -60 || jRound > 300) {
                return;
            }
            offsetMin = (int) jRound;
        } catch (Exception e) {
        }
    }

    static String hm(int i) {
        int i2 = (((i + offsetMin) % 1440) + 1440) % 1440;
        return String.format(Locale.US, "%02d:%02d", Integer.valueOf(i2 / 60), Integer.valueOf(i2 % 60));
    }

    static String sessionWindow() {
        return hm(510) + " تا " + hm(1320);
    }

    static String londonWindow() {
        return hm(600) + " تا " + hm(720);
    }

    static String newYorkWindow() {
        return hm(900) + " تا " + hm(1140);
    }

    private static String dur(long j) {
        long j2 = j / 60;
        long j3 = j % 60;
        return j2 <= 0 ? j3 + " دقیقه" : j3 == 0 ? j2 + " ساعت" : j2 + " ساعت و " + j3 + " دقیقه";
    }

    static String countdown() {
        LocalDateTime localDateTimeNow = LocalDateTime.now(TEHRAN);
        int hour = (localDateTimeNow.getHour() * 60) + localDateTimeNow.getMinute();
        int i = offsetMin;
        int i2 = i + 510;
        int i3 = i + 1320;
        DayOfWeek dayOfWeek = localDateTimeNow.getDayOfWeek();
        boolean z = (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) ? false : true;
        if (z && hour >= i2 && hour < i3) {
            return "سشن باز است؛ تا پایان سشن " + dur(i3 - hour) + " مانده";
        }
        if (z && hour < i2) {
            return "سشن بسته است؛ تا شروع سشن " + dur(i2 - hour) + " مانده";
        }
        for (int i4 = 1; i4 <= 7; i4++) {
            long j = i4;
            DayOfWeek dayOfWeek2 = localDateTimeNow.plusDays(j).getDayOfWeek();
            if (dayOfWeek2 != DayOfWeek.SATURDAY && dayOfWeek2 != DayOfWeek.SUNDAY) {
                return "سشن بسته است؛ شروع بعدی " + dur(((j * 1440) - hour) + i2) + " دیگر";
            }
        }
        return "";
    }

    static String serverToTehran(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        String[] strArr = {"yyyy.MM.dd HH:mm:ss", "yyyy.MM.dd HH:mm"};
        for (int i = 0; i < 2; i++) {
            try {
                return LocalDateTime.parse(str.trim(), DateTimeFormatter.ofPattern(strArr[i], Locale.US)).plusMinutes(offsetMin).format(OUT);
            } catch (Exception e) {
            }
        }
        return str;
    }

    /* JADX WARN: Type inference failed for: r2v5, types: [java.time.ZonedDateTime] */
    /* JADX WARN: Type inference failed for: r2v6, types: [java.time.ZonedDateTime] */
    /* JADX WARN: Type inference failed for: r2v7, types: [java.time.LocalDateTime] */
    static String utcToTehran(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        String[] strArr = {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm"};
        for (int i = 0; i < 2; i++) {
            try {
                return LocalDateTime.parse(str.trim(), DateTimeFormatter.ofPattern(strArr[i], Locale.US)).atZone((ZoneId) ZoneOffset.UTC).withZoneSameInstant(TEHRAN).toLocalDateTime().format(OUT);
            } catch (Exception e) {
            }
        }
        return str;
    }

    /* JADX WARN: Type inference failed for: r0v4, types: [java.time.ZonedDateTime] */
    /* JADX WARN: Type inference failed for: r0v5, types: [java.time.LocalDateTime] */
    static String rfcToTehran(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        try {
            return ZonedDateTime.parse(str.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).withZoneSameInstant(TEHRAN).toLocalDateTime().format(OUT);
        } catch (Exception e) {
            return str;
        }
    }

    static String nowHms() {
        return LocalDateTime.now(TEHRAN).format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US));
    }
}
