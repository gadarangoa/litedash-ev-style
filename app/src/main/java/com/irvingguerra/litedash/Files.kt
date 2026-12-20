// Lo compartido para guardar y bajar archivos (listas de litedash.dev, imágenes, viajes).
package com.irvingguerra.litedash

import java.io.File
import java.io.IOException

/** Etiqueta del registro de Android para lo que falla con las imágenes y los archivos. */
internal const val LOG_TAG = "LiteDash"

/** Las listas de litedash.dev (idiomas) se vuelven a pedir a lo más una vez al día; sin internet, la última. */
internal const val LIST_MAX_AGE_MS = 24 * 60 * 60 * 1000L

/**
 * Reemplaza [target] con lo que [fill] escriba en un temporal a su lado: solo si [fill] termina se pone en su lugar,
 * así algo a medias (descarga cortada, disco lleno) nunca queda como el bueno. Lanza si no se pudo.
 */
internal fun <T> replaceFile(target: File, fill: (File) -> T): T {
    val temp = File(target.parentFile, "${target.name}.part")
    temp.parentFile?.mkdirs()
    try {
        val result = fill(temp)
        if (!temp.renameTo(target)) throw IOException("rename $temp")
        return result
    } finally {
        temp.delete()
    }
}
