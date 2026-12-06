package com.example.mpaz_pro_app_movil.red

import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioCuentaTest {

    // API falsa: no se conecta a ningún servidor.
    private val api = mockk<ApiMpaz>()
    private val repositorio = RepositorioCuenta(api)

    @Test
    fun registrar_limpiaElCorreoYElNombreAntesDeEnviar() = runTest {
        val enviado = slot<RegistroRequest>()
        coEvery { api.registrar(capture(enviado)) } returns MensajeRespuesta("Usuario creado exitosamente!")

        repositorio.registrar("  Ana@MPAZ.cl ", "123456", "  Ana  ")

        assertEquals(RegistroRequest("ana@mpaz.cl", "123456", "Ana"), enviado.captured)
    }

    @Test
    fun recuperar_devuelveLaClaveTemporal() = runTest {
        coEvery { api.recuperarClave(RecuperarRequest("ana@mpaz.cl")) } returns
                RecuperarRespuesta("ok", "Ab3kP9xQ")

        assertEquals("Ab3kP9xQ", repositorio.recuperar("Ana@mpaz.cl"))
    }

    @Test(expected = IllegalStateException::class)
    fun recuperar_siElServidorNoEnviaLaClave_lanzaError() = runTest {
        coEvery { api.recuperarClave(any()) } returns RecuperarRespuesta("ok", null)

        repositorio.recuperar("ana@mpaz.cl")
    }
}