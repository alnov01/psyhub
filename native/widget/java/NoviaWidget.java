package id.noviasari.hub;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Widget layar utama: agenda 7 hari ke depan. Data ditulis oleh aplikasi (Preferences, kunci "widget"). */
public class NoviaWidget extends AppWidgetProvider {
    private static final int[] ROWS = {R.id.w_r1, R.id.w_r2, R.id.w_r3, R.id.w_r4};

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) render(c, m, id);
    }

    public static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, NoviaWidget.class));
        for (int id : ids) render(c, m, id);
    }

    private static String label(String d, String today, String tomorrow) {
        if (d.equals(today)) return "Hari ini";
        if (d.equals(tomorrow)) return "Besok";
        if (d.length() >= 10) return d.substring(8, 10) + "/" + d.substring(5, 7);
        return d;
    }

    static void render(Context c, AppWidgetManager m, int id) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_agenda);
        SharedPreferences p = c.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE);
        String raw = p.getString("widget", "[]");
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar cal = Calendar.getInstance();
        String now = new SimpleDateFormat("HH:mm", Locale.US).format(cal.getTime());
        String today = f.format(cal.getTime());
        cal.add(Calendar.DAY_OF_YEAR, 1);
        String tomorrow = f.format(cal.getTime());
        cal.add(Calendar.DAY_OF_YEAR, 5);
        String last = f.format(cal.getTime());

        int total = 0, shown = 0;
        String[] lines = new String[4];
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                String d = o.optString("d", "");
                String s = o.optString("s", "");
                String e = o.optString("e", "");
                if (d.compareTo(today) < 0 || d.compareTo(last) > 0) continue;
                String end = e.length() > 0 ? e : s;
                if (d.equals(today) && end.length() > 0 && end.compareTo(now) < 0) continue;
                total++;
                if (shown < 4) {
                    lines[shown++] = label(d, today, tomorrow) + (s.length() > 0 ? " " + s : "") + " \u00B7 " + o.optString("n", "");
                }
            }
        } catch (Exception ex) {
            // data rusak: tampilkan kosong
        }

        v.setTextViewText(R.id.w_title, "Agenda 7 hari \u00B7 " + total);
        for (int i = 0; i < 4; i++) {
            if (i < shown) {
                v.setTextViewText(ROWS[i], lines[i]);
                v.setViewVisibility(ROWS[i], View.VISIBLE);
            } else if (i == 0) {
                v.setTextViewText(ROWS[i], "Tidak ada agenda");
                v.setViewVisibility(ROWS[i], View.VISIBLE);
            } else {
                v.setViewVisibility(ROWS[i], View.GONE);
            }
        }

        Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (li != null) {
            v.setOnClickPendingIntent(R.id.w_root,
                PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        m.updateAppWidget(id, v);
    }
}
