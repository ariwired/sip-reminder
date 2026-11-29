package br.ari.agua

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews

/**
 * Widget da tela inicial: total de hoje, progresso da meta e os três botões
 * rápidos. É atualizado a cada registro, a cada lembrete e, pelo sistema, a
 * cada 30 minutos, o que também cobre a virada do dia.
 */
class WaterWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        render(context, manager, ids)
    }

    companion object {
        private val BUTTON_IDS = intArrayOf(R.id.wQuick0, R.id.wQuick1, R.id.wQuick2)

        /** Redesenha todos os widgets do app que estiverem na tela inicial. */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, WaterWidget::class.java))
            if (ids.isNotEmpty()) render(context, manager, ids)
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val total = WaterDb.get(context).totalToday()
            val goal = Prefs.goalMl(context)
            val views = RemoteViews(context.packageName, R.layout.widget_water).apply {
                setTextViewText(R.id.wTotal, "$total ml")
                setTextViewText(R.id.wGoal, "de $goal ml · ${Intake.percent(total, goal)}%")
                setProgressBar(R.id.wProgress, goal, total.coerceAtMost(goal), false)
                setOnClickPendingIntent(R.id.wRoot, Notifications.openAppIntent(context))
                for (slot in 0 until Prefs.QUICK_COUNT) {
                    setTextViewText(BUTTON_IDS[slot], "+${Prefs.quickMl(context, slot)}")
                    setOnClickPendingIntent(BUTTON_IDS[slot], Notifications.drinkIntent(context, slot))
                }
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
