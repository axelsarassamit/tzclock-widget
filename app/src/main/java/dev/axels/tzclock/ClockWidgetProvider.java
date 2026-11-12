package dev.axels.tzclock;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public final class ClockWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.clock_widget);
            String[] zones = {"Asia/Bangkok", "Europe/Stockholm", "Europe/London", "America/New_York"};
            int[] clocks = {R.id.clock_bangkok, R.id.clock_stockholm, R.id.clock_london, R.id.clock_newyork};
            for (int i = 0; i < zones.length; i++) {
                views.setString(clocks[i], "setTimeZone", zones[i]);
            }
            Intent open = new Intent(context, MainActivity.class);
            PendingIntent pending = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            views.setOnClickPendingIntent(R.id.widget_root, pending);
            manager.updateAppWidget(id, views);
        }
    }
}
