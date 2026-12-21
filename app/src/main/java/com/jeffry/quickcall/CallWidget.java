package com.jeffry.quickcall;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class CallWidget extends AppWidgetProvider {
    static void render(Context c, int id) {
        String token = CallEngine.widgetToken(c, id);
        CallEngine.Target target = CallEngine.load(c, token);
        RemoteViews views = new RemoteViews(c.getPackageName(), R.layout.call_widget);
        Intent tap;
        if (target == null) {
            views.setTextViewText(R.id.widget_name, "Pilih kontak");
            views.setTextViewText(R.id.widget_type, "Atur widget");
            tap = new Intent(c, MainActivity.class).setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        } else {
            views.setTextViewText(R.id.widget_name, target.name);
            views.setTextViewText(R.id.widget_type, "WA · " + target.kind());
            tap = CallEngine.savedCallIntent(c, token);
        }
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, id, tap,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        AppWidgetManager.getInstance(c).updateAppWidget(id, views);
    }
    @Override public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        for (int id : ids) render(c, id);
    }
    @Override public void onDeleted(Context c, int[] ids) {
        for (int id : ids) CallEngine.removeWidget(c, id);
    }
}
