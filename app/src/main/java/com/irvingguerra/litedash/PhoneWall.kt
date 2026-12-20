package com.irvingguerra.litedash

import android.content.Context
import com.irvingguerra.litedash.feature.link.PhoneLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Una foto del celular como fondo (PROTOCOLO_LINK.md §5k): en esta versión para el Gol no hay fondos de imagen, así que
 * se contesta que no (`ok = false`) sin esperar la foto. Va después de [PhoneCarEdit]: los paquetes de autos siguen
 * llegándole a él.
 */
@Suppress("UNUSED_PARAMETER")
internal fun wirePhoneWall(link: PhoneLink, context: Context, deps: () -> Dependencies) {
    link.onSetWall = { id, _, _, _ ->
        link.expectPackage(null)
        link.sendWall(id, ok = false)
    }
    val cars = link.onPackage
    link.onPackage = pkg@{ id, kind, file ->
        if (kind != PhoneLink.KIND_WALL) {
            cars?.invoke(id, kind, file)
            return@pkg
        }
        link.expectPackage(null)
        phoneScope.launch {
            withContext(Dispatchers.IO) { file?.delete() }
            link.sendWall(id, ok = false)
        }
    }
}
