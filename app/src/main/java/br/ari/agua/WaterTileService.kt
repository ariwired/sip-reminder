package br.ari.agua

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

/**
 * Bloco nas configurações rápidas (cortina de notificações). Tocar registra a
 * quantidade do botão rápido [SLOT] (o terceiro, 500 ml por padrão). O bloco
 * mostra o total do dia e fica aceso quando a meta foi atingida.
 */
class WaterTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        val ml = Prefs.quickMl(this, SLOT)
        Intake.record(this, ml)
        render()
        Toast.makeText(this, "+$ml ml registrados", Toast.LENGTH_SHORT).show()
    }

    private fun render() {
        val tile = qsTile ?: return
        val total = WaterDb.get(this).totalToday()
        val goal = Prefs.goalMl(this)
        tile.label = "+${Prefs.quickMl(this, SLOT)} ml de água"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "Hoje: ${Ui.ml(total)} de ${Ui.ml(goal)} ml"
        }
        tile.contentDescription = "Registrar ${Prefs.quickMl(this, SLOT)} ml de água. Hoje: $total ml."
        tile.icon = Icon.createWithResource(this, R.drawable.ic_water)
        tile.state = if (total >= goal) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    companion object {
        /** Botão rápido cuja quantidade o bloco registra. */
        const val SLOT = 2

        /** Pede ao sistema para redesenhar o bloco, se ele estiver nas configurações rápidas. */
        fun requestUpdate(context: Context) {
            try {
                requestListeningState(context, ComponentName(context, WaterTileService::class.java))
            } catch (e: Exception) {
                return
            }
        }
    }
}
