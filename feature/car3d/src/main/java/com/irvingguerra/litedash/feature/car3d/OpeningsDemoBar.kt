package com.irvingguerra.litedash.feature.car3d

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.irvingguerra.litedash.core.ui.Button

@StringRes
private fun Opening.label(): Int = when (this) {
    Opening.DOOR_FRONT_LEFT -> R.string.car3d_door_fl
    Opening.DOOR_FRONT_RIGHT -> R.string.car3d_door_fr
    Opening.DOOR_REAR_LEFT -> R.string.car3d_door_rl
    Opening.DOOR_REAR_RIGHT -> R.string.car3d_door_rr
    Opening.HOOD -> R.string.car3d_hood
    Opening.TRUNK -> R.string.car3d_trunk
}

/** Modo demo: un botón por pieza (resaltado si está abierta) y uno para cerrar todo. */
@Composable
fun OpeningsDemoBar(demo: DemoOpenings, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (o in Opening.entries) {
            Button(stringResource(o.label()), onClick = { demo.toggle(o) }, primary = o in demo.open)
        }
        Button(stringResource(R.string.car3d_close_all), onClick = demo::closeAll, enabled = demo.open.isNotEmpty())
    }
}
