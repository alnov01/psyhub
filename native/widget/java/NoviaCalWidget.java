package id.noviasari.hub;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Widget kalender bulanan (Senin-Minggu) + agenda hari terpilih + pengingat.
 * Data agenda ditulis aplikasi ke Preferences kunci "widget":
 * [{d:"2026-12-18", s:"09:00", e:"10:00", n:"Nama", r:"30m"}]  (r = pengingat: 10m/30m/1h/1d atau kosong)
 * Status tampilan (bulan & tanggal terpilih) hanya berlaku hari itu, lalu kembali ke hari ini.
 */
public class NoviaCalWidget extends AppWidgetProvider {
    static final String ACT_SEL = "id.noviasari.hub.CAL_SEL";
    static final String ACT_NAV = "id.noviasari.hub.CAL_NAV";
    static final String ACT_TODAY = "id.noviasari.hub.CAL_TODAY";

    private static final String[] MONTHS = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"};
    private static final String[] MON_SHORT = {"JAN", "FEB", "MAR", "APR", "MEI", "JUN",
            "JUL", "AGU", "SEP", "OKT", "NOV", "DES"};
    private static final String[] DAYS = {"Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
    private static final int MAX_BACK = 1;   // sesuai jendela data dari aplikasi: bulan lalu ...
    private static final int MAX_FWD = 5;    // ... sampai 5 bulan ke depan
    private static final int MAX_EVENTS = 3;

    private static final int C_TEXT = Color.parseColor("#3A2F37");
    private static final int C_SUN = Color.parseColor("#D93A4A");
    private static final int C_MUTED = Color.parseColor("#9A8F96");
    private static final int C_MAUVE = Color.parseColor("#80516F");
    private static final int C_DIM = Color.parseColor("#D8CCD2");

    private static int[] CELL, NUM, DOT, ROW, EVB, EVT, EVR;

    private static synchronized void ids(Context c) {
        if (CELL != null) return;
        Resources r = c.getResources();
        String p = c.getPackageName();
        int[] cell = new int[42], num = new int[42], dot = new int[42], row = new int[6];
        int[] evb = new int[MAX_EVENTS], evt = new int[MAX_EVENTS], evr = new int[MAX_EVENTS];
        for (int i = 0; i < 42; i++) {
            cell[i] = r.getIdentifier("cal_c_" + i, "id", p);
            num[i] = r.getIdentifier("cal_d_" + i, "id", p);
            dot[i] = r.getIdentifier("cal_p_" + i, "id", p);
        }
        for (int i = 0; i < 6; i++) row[i] = r.getIdentifier("cal_row_" + i, "id", p);
        for (int i = 0; i < MAX_EVENTS; i++) {
            evb[i] = r.getIdentifier("cal_ev_" + i, "id", p);
            evt[i] = r.getIdentifier("cal_et_" + i, "id", p);
            evr[i] = r.getIdentifier("cal_er_" + i, "id", p);
        }
        NUM = num; DOT = dot; ROW = row; EVB = evb; EVT = evt; EVR = evr;
        CELL = cell; // terakhir: penanda siap
    }

    // ---------- siklus widget ----------

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) render(c, m, id);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (ACT_SEL.equals(a)) {
            String d = i.getStringExtra("d");
            if (d != null && d.matches("\\d{4}-\\d{2}-\\d{2}")) {
                state(c).edit().putString("sel", d).putString("selOn", today()).apply();
            }
            refresh(c);
        } else if (ACT_NAV.equals(a)) {
            int off = clamp(offset(c) + i.getIntExtra("dir", 0));
            state(c).edit().putInt("off", off).putString("offOn", today()).apply();
            refresh(c);
        } else if (ACT_TODAY.equals(a)) {
            state(c).edit().clear().apply();
            refresh(c);
        } else if (Intent.ACTION_DATE_CHANGED.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
            state(c).edit().clear().apply();
            refresh(c);
        } else {
            super.onReceive(c, i);
        }
    }

    public static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, NoviaCalWidget.class));
        for (int id : ids) render(c, m, id);
    }

    // ---------- state ----------

    private static SharedPreferences state(Context c) {
        return c.getSharedPreferences("novia_cal_state", Context.MODE_PRIVATE);
    }

    private static String ymd(Calendar c) {
        return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    private static String today() {
        return ymd(Calendar.getInstance());
    }

    private static int clamp(int off) {
        return Math.max(-MAX_BACK, Math.min(MAX_FWD, off));
    }

    /** Offset bulan yang ditampilkan; otomatis kembali ke bulan ini di hari berikutnya. */
    private static int offset(Context c) {
        SharedPreferences s = state(c);
        return today().equals(s.getString("offOn", "")) ? clamp(s.getInt("off", 0)) : 0;
    }

    private static String selected(Context c) {
        SharedPreferences s = state(c);
        String t = today();
        return t.equals(s.getString("selOn", "")) ? s.getString("sel", t) : t;
    }

    // ---------- pengingat ----------

    private static long offsetMs(String r) {
        if ("10m".equals(r)) return 10L * 60000L;
        if ("30m".equals(r)) return 30L * 60000L;
        if ("1h".equals(r)) return 3600000L;
        if ("1d".equals(r)) return 86400000L;
        return 0L;
    }

    private static String offsetLabel(String r) {
        if ("10m".equals(r)) return "10 mnt sebelum";
        if ("30m".equals(r)) return "30 mnt sebelum";
        if ("1h".equals(r)) return "1 jam sebelum";
        if ("1d".equals(r)) return "1 hari sebelum";
        return "";
    }

    /** Baris pengingat, mis. "🔔 08:30 · 30 mnt sebelum"; null bila tanpa pengingat. */
    private static String reminderLine(String date, String start, String r) {
        long off = offsetMs(r);
        if (off == 0L || start.length() == 0) return null;
        try {
            Date st = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(date + " " + start);
            Date at = new Date(st.getTime() - off);
            boolean same = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(at).equals(date);
            String t = new SimpleDateFormat(same ? "HH:mm" : "d MMM HH:mm", new Locale("id", "ID")).format(at);
            return "\uD83D\uDD14 " + t + " \u00B7 " + offsetLabel(r);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- PendingIntent ----------

    private static PendingIntent bcast(Context c, String action, String key, String extraName, String extraStr, int extraInt) {
        Intent i = new Intent(c, NoviaCalWidget.class).setAction(action);
        i.setData(Uri.parse("novia://cal/" + action.substring(action.lastIndexOf('.') + 1) + "/" + key));
        if (extraStr != null) i.putExtra(extraName, extraStr);
        else if (extraName != null) i.putExtra(extraName, extraInt);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ---------- render ----------

    static void render(Context c, AppWidgetManager m, int id) {
        ids(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_calendar);

        Calendar now = Calendar.getInstance();
        String today = ymd(now);
        String nowHm = new SimpleDateFormat("HH:mm", Locale.US).format(now.getTime());
        int off = offset(c);
        String sel = selected(c);

        // data agenda per tanggal
        Map<String, List<String[]>> byDay = new HashMap<>();
        try {
            JSONArray a = new JSONArray(c.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE).getString("widget", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                String d = o.optString("d", "");
                if (d.length() < 10) continue;
                List<String[]> l = byDay.get(d);
                if (l == null) {
                    l = new ArrayList<>();
                    byDay.put(d, l);
                }
                l.add(new String[]{o.optString("s", ""), o.optString("e", ""), o.optString("n", ""), o.optString("r", "")});
            }
        } catch (Exception ex) {
            // data rusak: tampilkan kosong
        }

        // ----- kalender bulanan -----
        Calendar first = Calendar.getInstance();
        first.set(Calendar.DAY_OF_MONTH, 1);
        first.add(Calendar.MONTH, off);
        int y = first.get(Calendar.YEAR), mo = first.get(Calendar.MONTH);
        int lead = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Senin = 0 ... Minggu = 6
        int dim = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        int rows = (lead + dim + 6) / 7;

        v.setTextViewText(R.id.cal_title, MONTHS[mo] + " " + y);
        v.setTextColor(R.id.cal_prev, off <= -MAX_BACK ? C_DIM : C_MAUVE);
        v.setTextColor(R.id.cal_next, off >= MAX_FWD ? C_DIM : C_MAUVE);
        v.setOnClickPendingIntent(R.id.cal_prev, bcast(c, ACT_NAV, "prev", "dir", null, -1));
        v.setOnClickPendingIntent(R.id.cal_next, bcast(c, ACT_NAV, "next", "dir", null, 1));
        v.setOnClickPendingIntent(R.id.cal_title, bcast(c, ACT_TODAY, "today", null, null, 0));

        for (int r = 0; r < 6; r++) v.setViewVisibility(ROW[r], r < rows ? View.VISIBLE : View.GONE);

        for (int i = 0; i < 42; i++) {
            int day = i - lead + 1;
            if (day < 1 || day > dim) {
                v.setTextViewText(NUM[i], "");
                v.setInt(NUM[i], "setBackgroundResource", 0);
                v.setViewVisibility(DOT[i], View.INVISIBLE);
                continue;
            }
            String ds = String.format(Locale.US, "%04d-%02d-%02d", y, mo + 1, day);
            boolean isToday = ds.equals(today);
            boolean isSel = ds.equals(sel);
            int col = i % 7;

            v.setTextViewText(NUM[i], String.valueOf(day));
            v.setTextColor(NUM[i], isToday ? Color.WHITE : (col == 6 ? C_SUN : C_TEXT));
            v.setInt(NUM[i], "setBackgroundResource", isToday ? R.drawable.cal_today_bg : (isSel ? R.drawable.cal_sel_bg : 0));
            v.setViewVisibility(DOT[i], byDay.containsKey(ds) ? View.VISIBLE : View.INVISIBLE);
            v.setOnClickPendingIntent(CELL[i], bcast(c, ACT_SEL, ds, "d", ds, 0));
        }

        // ----- panel kanan: tanggal terpilih -----
        Calendar sc = Calendar.getInstance();
        try {
            sc.set(Integer.parseInt(sel.substring(0, 4)), Integer.parseInt(sel.substring(5, 7)) - 1, Integer.parseInt(sel.substring(8, 10)));
        } catch (Exception ex) {
            sel = today;
        }
        boolean selIsToday = sel.equals(today);
        v.setTextViewText(R.id.cal_date, sc.get(Calendar.DAY_OF_MONTH) + " " + MON_SHORT[sc.get(Calendar.MONTH)]);
        v.setTextViewText(R.id.cal_dow, DAYS[sc.get(Calendar.DAY_OF_WEEK) - 1] + (selIsToday ? " \u00B7 Hari ini" : ""));

        List<String[]> evs = byDay.get(sel);
        int n = evs == null ? 0 : evs.size();
        for (int i = 0; i < MAX_EVENTS; i++) {
            if (i < n) {
                String[] e = evs.get(i); // s, e, n, r
                String title = (e[0].length() > 0 ? e[0] + " \u00B7 " : "") + e[2];
                String end = e[1].length() > 0 ? e[1] : e[0];
                boolean past = selIsToday && end.length() > 0 && end.compareTo(nowHm) < 0;
                v.setViewVisibility(EVB[i], View.VISIBLE);
                v.setTextViewText(EVT[i], title);
                v.setTextColor(EVT[i], past ? C_MUTED : C_TEXT);
                String rem = reminderLine(sel, e[0], e[3]);
                if (rem != null) {
                    v.setTextViewText(EVR[i], rem);
                    v.setTextColor(EVR[i], past ? C_MUTED : C_MAUVE);
                    v.setViewVisibility(EVR[i], View.VISIBLE);
                } else {
                    v.setViewVisibility(EVR[i], View.GONE);
                }
            } else {
                v.setViewVisibility(EVB[i], View.GONE);
            }
        }
        if (n > MAX_EVENTS) {
            v.setTextViewText(R.id.cal_more, "+" + (n - MAX_EVENTS) + " agenda lainnya");
            v.setViewVisibility(R.id.cal_more, View.VISIBLE);
        } else {
            v.setViewVisibility(R.id.cal_more, View.GONE);
        }
        v.setViewVisibility(R.id.cal_empty, n == 0 ? View.VISIBLE : View.GONE);

        // ketuk panel kanan / latar -> buka aplikasi
        Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (li != null) {
            PendingIntent open = PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            v.setOnClickPendingIntent(R.id.cal_right, open);
            v.setOnClickPendingIntent(R.id.cal_root, open);
        }
        m.updateAppWidget(id, v);
    }
}
