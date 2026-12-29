package com.koki.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.koki.R

class KokiWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.koki_widget)
            views.setTextViewText(R.id.widget_text, "Koki")
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
