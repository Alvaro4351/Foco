package com.pamn.foco.ui.screens.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun `correo vacio da error`() {
        assertEquals("Escribe tu correo", AuthValidator.emailError("   "))
    }

    @Test
    fun `correo sin dominio da error`() {
        assertNotNull(AuthValidator.emailError("alvaro@correo"))
        assertNotNull(AuthValidator.emailError("alvaro.correo.com"))
    }

    @Test
    fun `correo valido no da error aunque tenga espacios alrededor`() {
        assertNull(AuthValidator.emailError(" alvaro@correo.com "))
    }

    @Test
    fun `en el login cualquier contrasena no vacia vale`() {
        assertNotNull(AuthValidator.passwordError(""))
        assertNull(AuthValidator.passwordError("123"))
    }

    @Test
    fun `al registrarse la contrasena necesita 6 caracteres`() {
        assertNotNull(AuthValidator.newPasswordError("12345"))
        assertNull(AuthValidator.newPasswordError("123456"))
    }

    @Test
    fun `las contrasenas tienen que coincidir`() {
        assertEquals("Las contraseñas no coinciden", AuthValidator.repeatPasswordError("foco1234", "foco1235"))
        assertNull(AuthValidator.repeatPasswordError("foco1234", "foco1234"))
    }
}
