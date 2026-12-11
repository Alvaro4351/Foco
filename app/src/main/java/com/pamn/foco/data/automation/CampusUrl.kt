package com.pamn.foco.data.automation

import java.net.URI

/**
 * Comprobaciones de la URL del calendario de Moodle.
 *
 * No miramos el dominio (aep27.ulpgc.es cambia cada curso y otras universidades
 * tienen el suyo), solo que tenga la forma de una exportación de calendario de Moodle.
 */
object CampusUrl {

    fun validate(raw: String): String? {
        val url = raw.trim()
        if (url.isEmpty()) return "Pega la URL de tu calendario."
        val uri = runCatching { URI(url) }.getOrNull()
            ?: return "Eso no parece una URL."
        if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
            return "La URL tiene que empezar por https://"
        }
        if (!uri.path.orEmpty().endsWith("/calendar/export_execute.php")) {
            return "No es la URL del calendario. Usa «Obtener URL del calendario»."
        }
        val query = uri.rawQuery.orEmpty()
        if ("authtoken=" !in query || "userid=" !in query) {
            return "Falta parte de la URL. Cópiala entera con «Copiar URL»."
        }
        return null
    }

    /** Para enseñar a qué Campus está conectado sin mostrar el token. */
    fun host(url: String): String = runCatching { URI(url.trim()).host }.getOrNull() ?: "Campus Virtual"
}
