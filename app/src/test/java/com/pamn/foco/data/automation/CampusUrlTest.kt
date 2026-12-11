package com.pamn.foco.data.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CampusUrlTest {

    private val valid = "https://aep27.ulpgc.es/calendar/export_execute.php" +
        "?userid=123&authtoken=abc123&preset_what=all&preset_time=recentupcoming"

    @Test
    fun `una URL de exportacion de Moodle es valida`() {
        assertNull(CampusUrl.validate(valid))
    }

    @Test
    fun `sirve para cualquier Moodle, no solo el de la ULPGC`() {
        assertNull(CampusUrl.validate("https://campus.otrauni.es/moodle/calendar/export_execute.php?userid=9&authtoken=x"))
    }

    @Test
    fun `los espacios de alrededor no molestan`() {
        assertNull(CampusUrl.validate("  $valid \n"))
    }

    @Test
    fun `vacia, sin https, otra pagina o copiada a medias dan error`() {
        assertNotNull(CampusUrl.validate(""))
        assertNotNull(CampusUrl.validate("hola"))
        assertNotNull(CampusUrl.validate(valid.replace("https://", "http://")))
        assertNotNull(CampusUrl.validate("https://aep27.ulpgc.es/calendar/view.php?view=month"))
        assertNotNull(CampusUrl.validate("https://aep27.ulpgc.es/calendar/export_execute.php?userid=123"))
    }

    @Test
    fun `host muestra el dominio sin el token`() {
        assertEquals("aep27.ulpgc.es", CampusUrl.host(valid))
    }
}
