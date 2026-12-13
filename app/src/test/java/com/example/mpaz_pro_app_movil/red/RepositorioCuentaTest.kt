package com.example.mpaz_pro_app_movil.red

import com.example.mpaz_pro_app_movil.auth.CuentaAlumno
import com.example.mpaz_pro_app_movil.auth.CuentaDocente
import com.example.mpaz_pro_app_movil.auth.CuentaUtp
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class RepositorioCuentaTest {

    // API falsa: no se conecta a ningún servidor.
    private val api = mockk<ApiMpaz>()
    private val repositorio = RepositorioCuenta(api)

    @Test
    fun registrar_limpiaElCorreoYElNombreAntesDeEnviar() = runTest {
        val enviado = slot<RegistroRequest>()
        coEvery { api.registrar(capture(enviado)) } returns MensajeRespuesta("Usuario creado exitosamente!")

        repositorio.registrar("  Ana@MPAZ.cl ", "123456", "  Ana  ", "2° Básico A")

        assertEquals(RegistroRequest("ana@mpaz.cl", "123456", "Ana", "2° Básico A"), enviado.captured)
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


    // ---------- MI PERFIL ----------

    // Repositorio con un token fijo, como si ya se hubiera iniciado sesión.
    private val conSesion = RepositorioCuenta(api) { "abc.def.ghi" }

    private fun error401(cuerpo: String) = HttpException(
        Response.error<Any>(401, cuerpo.toResponseBody("application/json".toMediaType()))
    )

    @Test
    fun cargarPerfil_enviaElTokenYCreaLaSubclaseDelRol() = runTest {
        coEvery { api.perfil("Bearer abc.def.ghi") } returns
                PerfilRespuesta("estudiante@mpaz.cl", "Beto", "ESTUDIANTE")

        val cuenta = conSesion.cargarPerfil()

        assertTrue(cuenta is CuentaAlumno)
        assertEquals("Beto", cuenta.nombre)
        assertEquals("estudiante@mpaz.cl", cuenta.correo)
    }

    @Test
    fun cargarPerfil_docenteYUtp_creanSuPropiaSubclase() = runTest {
        coEvery { api.perfil(any()) } returnsMany listOf(
            PerfilRespuesta("docente@mpaz.cl", "Docente 2.º B", "DOCENTE"),
            PerfilRespuesta("utp@mpaz.cl", "Jefatura UTP", "UTP")
        )

        assertTrue(conSesion.cargarPerfil() is CuentaDocente)
        assertTrue(conSesion.cargarPerfil() is CuentaUtp)
    }

    @Test(expected = SinSesionException::class)
    fun cargarPerfil_sinToken_noLlamaAlServidor() = runTest {
        RepositorioCuenta(api) { null }.cargarPerfil()
    }

    @Test(expected = IllegalStateException::class)
    fun cargarPerfil_conRolDesconocido_lanzaError() = runTest {
        coEvery { api.perfil(any()) } returns PerfilRespuesta("x@mpaz.cl", "X", "ADMIN")

        conSesion.cargarPerfil()
    }

    @Test
    fun guardarPerfil_soloNombre_noEnviaContrasenas() = runTest {
        val enviado = slot<PerfilRequest>()
        coEvery { api.actualizarPerfil("Bearer abc.def.ghi", capture(enviado)) } returns
                PerfilRespuesta("estudiante@mpaz.cl", "Beto Pérez", "ESTUDIANTE")

        val cuenta = conSesion.guardarPerfil("  Beto Pérez ", "", "")

        assertEquals(PerfilRequest("Beto Pérez", null, null), enviado.captured)
        assertEquals("Beto Pérez", cuenta.nombre)
    }

    @Test
    fun guardarPerfil_conClaveNueva_enviaLaActualYLaNueva() = runTest {
        val enviado = slot<PerfilRequest>()
        coEvery { api.actualizarPerfil(any(), capture(enviado)) } returns
                PerfilRespuesta("estudiante@mpaz.cl", "Beto", "ESTUDIANTE")

        conSesion.guardarPerfil("Beto", "123456", "abcdef")

        assertEquals(PerfilRequest("Beto", "123456", "abcdef"), enviado.captured)
    }

    @Test
    fun guardarPerfil_claveActualMala401_lanzaClaveActualIncorrecta() = runTest {
        coEvery { api.actualizarPerfil(any(), any()) } throws
                error401("""{"message":"La contraseña actual no es correcta."}""")

        try {
            conSesion.guardarPerfil("Beto", "mala", "abcdef")
            fail("Debió lanzar ClaveActualIncorrectaException")
        } catch (error: ClaveActualIncorrectaException) {
            assertEquals("La contraseña actual no es correcta.", error.message)
        }
    }

    @Test
    fun guardarPerfil_401SinMensaje_esTokenVencidoYSeDejaPasar() = runTest {
        // El gateway responde 401 sin cuerpo cuando el token venció.
        coEvery { api.actualizarPerfil(any(), any()) } throws error401("")

        try {
            conSesion.guardarPerfil("Beto", "123456", "abcdef")
            fail("Debió lanzar HttpException")
        } catch (error: HttpException) {
            assertEquals(401, error.code())
        }
    }

    @Test
    fun mensajeDelServidor_leeElMessageOEntregaNull() {
        assertEquals("Hola", error401("""{"message":"Hola"}""").mensajeDelServidor())
        assertNull(error401("").mensajeDelServidor())
        assertNull(error401("no es json").mensajeDelServidor())
    }
}