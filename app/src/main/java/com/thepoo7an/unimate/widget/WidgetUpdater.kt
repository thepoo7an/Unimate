package com.thepoo7an.unimate.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Triggers an immediate refresh of all pinned UniMate home screen widgets. */
object WidgetUpdater {
    fun requestUpdate(context: Context) {
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, UniMateWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val intent = Intent(context, UniMateWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}
