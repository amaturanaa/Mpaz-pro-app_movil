package com.example.mpaz_pro_app_movil.auth

import android.util.Base64
import com.example.mpaz_pro_app_movil.red.LoginRequest
import com.example.mpaz_pro_app_movil.red.LoginRespuesta
import com.example.mpaz_pro_app_movil.red.RedMpaz
import com.example.mpaz_pro_app_movil.red.Sesion
import com.example.mpaz_pro_app_movil.red.DatosEstudianteMpaz
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException
import org.junit.Assert.assertTrue
import com.example.mpaz_pro_app_movil.viewmodel.errorHttp

class AutenticacionDemoTest {

    private val api = mockk<com.example.mpaz_pro_app_movil.red.ApiMpaz>()

    @Before
    fun preparar() {
        Sesion.cerrar()
        mockkObject(RedMpaz)
        every { RedMpaz.api } returns api
        // El rol viene dentro del token. Aquí se simula lo que lee Sesion.
        mockkStatic(Base64::class)
    }

    @After
    fun limpiar() {
        Sesion.cerrar()
        unmockkAll()
    }

    // El usuario si se pudo entrar; si no, null.
    private suspend fun entrar(correo: String, clave: String): UsuarioDemo? =
        (AutenticacionDemo.iniciarSesion(correo, clave) as? ResultadoLogin.Correcto)?.usuario

    private fun elTokenTraeElRol(rol: String) {
        every { Base64.decode(any<String>(), any()) } returns
                """{"sub":"cuenta@mpaz.cl","role":"$rol"}""".toByteArray()
    }

    @Test
    fun validar_conCuentaUtp_devuelveUsuarioConRolUtp() = runTest {
        elTokenTraeElRol("UTP")
        coEvery { api.login(LoginRequest("utp@mpaz.cl", "123456")) } returns
                LoginRespuesta("ok", "cabecera.carga.firma")

        // El correo se limpia: sin espacios y en minúsculas
        val usuario = entrar("  UTP@Mpaz.cl ", "123456")

        assertEquals(UsuarioDemo("utp@mpaz.cl", "utp@mpaz.cl", RolUsuario.UTP), usuario)
        assertEquals("cabecera.carga.firma", Sesion.token)
    }

    @Test
    fun validar_conCuentaDocente_devuelveRolDocente() = runTest {
        elTokenTraeElRol("DOCENTE")
        coEvery { api.login(any()) } returns LoginRespuesta("ok", "cabecera.carga.firma")

        assertEquals(RolUsuario.DOCENTE, entrar("docente@mpaz.cl", "123456")?.rol)
    }

    @Test
    fun validar_conCuentaEstudiante_devuelveRolAlumno() = runTest {
        // El backend dice ESTUDIANTE y la app dice ALUMNO
        elTokenTraeElRol("ESTUDIANTE")
        coEvery { api.login(any()) } returns LoginRespuesta("ok", "cabecera.carga.firma")

        assertEquals(RolUsuario.ALUMNO, entrar("alumno@mpaz.cl", "123456")?.rol)
    }

    @Test
    fun validar_conClaveIncorrecta_devuelveNullYNoGuardaToken() = runTest {
        coEvery { api.login(any()) } returns LoginRespuesta("error", null)

        assertNull(entrar("utp@mpaz.cl", "mala"))
        assertNull(Sesion.token)
    }

    @Test
    fun validar_siElTokenViene_enBlanco_devuelveNull() = runTest {
        coEvery { api.login(any()) } returns LoginRespuesta("ok", "   ")

        assertNull(entrar("utp@mpaz.cl", "123456"))
        assertNull(Sesion.token)
    }

    @Test
    fun validar_conRolDesconocido_devuelveNullYCierraLaSesion() = runTest {
        elTokenTraeElRol("INVITADO")
        coEvery { api.login(any()) } returns LoginRespuesta("ok", "cabecera.carga.firma")

        assertNull(entrar("raro@mpaz.cl", "123456"))
        assertNull(Sesion.token)
    }

    @Test
    fun validar_sinConexion_devuelveNullYCierraLaSesion() = runTest {
        coEvery { api.login(any()) } throws IOException("sin conexión")

        assertNull(entrar("utp@mpaz.cl", "123456"))
        assertNull(Sesion.token)
    }


    // ---------- iniciarSesion: un resultado distinto para cada caso ----------

    @Test
    fun iniciarSesion_correcto_devuelveCorrectoConElUsuario() = runTest {
        elTokenTraeElRol("DOCENTE")
        coEvery { api.login(any()) } returns LoginRespuesta("ok", "cabecera.carga.firma")

        val resultado = AutenticacionDemo.iniciarSesion("docente@mpaz.cl", "123456")

        assertTrue(resultado is ResultadoLogin.Correcto)
        assertEquals(RolUsuario.DOCENTE, (resultado as ResultadoLogin.Correcto).usuario.rol)
    }

    @Test
    fun iniciarSesion_elBackendResponde401_esCredencialesIncorrectas() = runTest {
        coEvery { api.login(any()) } throws errorHttp(401)

        assertEquals(
            ResultadoLogin.CredencialesIncorrectas,
            AutenticacionDemo.iniciarSesion("utp@mpaz.cl", "mala")
        )
        assertNull(Sesion.token)
    }

    @Test
    fun iniciarSesion_sinConexion_esSinConexion() = runTest {
        coEvery { api.login(any()) } throws IOException("backend apagado")

        assertEquals(
            ResultadoLogin.SinConexion,
            AutenticacionDemo.iniciarSesion("utp@mpaz.cl", "123456")
        )
        assertNull(Sesion.token)
    }

    @Test
    fun iniciarSesion_errorDelServidor500_esErrorDelServidor() = runTest {
        coEvery { api.login(any()) } throws errorHttp(500)

        assertEquals(
            ResultadoLogin.ErrorDelServidor,
            AutenticacionDemo.iniciarSesion("utp@mpaz.cl", "123456")
        )
    }

    @Test
    fun iniciarSesion_conRolDesconocido_esErrorDelServidorYCierraLaSesion() = runTest {
        elTokenTraeElRol("INVITADO")
        coEvery { api.login(any()) } returns LoginRespuesta("ok", "cabecera.carga.firma")

        assertEquals(
            ResultadoLogin.ErrorDelServidor,
            AutenticacionDemo.iniciarSesion("raro@mpaz.cl", "123456")
        )
        assertNull(Sesion.token)
    }


    // ---------- código del estudiante (viene en el token) ----------

    @Test
    fun codigoDelEstudiante_saleDelToken() {
        every { Base64.decode(any<String>(), any()) } returns
                """{"sub":"beto@mpaz.cl","role":"ESTUDIANTE","codigo":"EST-004"}""".toByteArray()
        Sesion.token = "cabecera.carga.firma"

        assertEquals("EST-004", Sesion.codigoEstudiante)
        assertEquals("EST-004", DatosEstudianteMpaz.CODIGO)
    }

    @Test
    fun codigoDelEstudiante_sinCodigoEnElToken_usaElDePrueba() {
        elTokenTraeElRol("DOCENTE")
        Sesion.token = "cabecera.carga.firma"

        assertNull(Sesion.codigoEstudiante)
        assertEquals(DatosEstudianteMpaz.CODIGO_DE_PRUEBA, DatosEstudianteMpaz.CODIGO)
    }


    // ---------- sesión guardada (Android cierra la app en segundo plano) ----------

    @Test
    fun sesionGuardada_sinSesion_noGuardaNada() {
        assertTrue(SesionGuardada.aLista(null).isEmpty())
    }

    @Test
    fun sesionGuardada_guardaUsuarioRolYToken() {
        Sesion.token = "cabecera.carga.firma"

        val datos = SesionGuardada.aLista(UsuarioDemo("beto@mpaz.cl", "Beto", RolUsuario.ALUMNO))

        assertEquals(listOf("beto@mpaz.cl", "Beto", "ALUMNO", "cabecera.carga.firma"), datos)
    }

    @Test
    fun sesionGuardada_alVolver_recuperaElUsuarioYElToken() {
        val usuario = SesionGuardada.desdeLista(
            listOf("beto@mpaz.cl", "Beto", "ALUMNO", "cabecera.carga.firma")
        )

        assertEquals(UsuarioDemo("beto@mpaz.cl", "Beto", RolUsuario.ALUMNO), usuario)
        // Sin el token, el servidor respondería 401 en cada petición
        assertEquals("cabecera.carga.firma", Sesion.token)
    }

    @Test
    fun sesionGuardada_sinTokenOConRolDesconocido_vuelveAlLogin() {
        assertNull(SesionGuardada.desdeLista(listOf("beto@mpaz.cl", "Beto", "ALUMNO", "")))
        assertNull(SesionGuardada.desdeLista(listOf("beto@mpaz.cl", "Beto", "DIRECTOR", "token")))
        assertNull(SesionGuardada.desdeLista(listOf("beto@mpaz.cl", "Beto", "ALUMNO")))
        assertNull(Sesion.token)
    }

    // ---------- curso del estudiante (viene en el token) ----------

    @Test
    fun cursoDelEstudiante_saleDelToken() {
        every { Base64.decode(any<String>(), any()) } returns
                """{"sub":"ana@mpaz.cl","role":"ESTUDIANTE","codigo":"EST-005","curso":"2° Básico A"}""".toByteArray()
        Sesion.token = "cabecera.carga.firma"

        assertEquals("2° Básico A", Sesion.cursoEstudiante)
        assertEquals("2° Básico A", DatosEstudianteMpaz.CURSO)
    }

    @Test
    fun cursoDelEstudiante_sinCursoEnElToken_usaElDePorDefecto() {
        elTokenTraeElRol("ESTUDIANTE")
        Sesion.token = "cabecera.carga.firma"

        assertNull(Sesion.cursoEstudiante)
        assertEquals("2° Básico B", DatosEstudianteMpaz.CURSO)
    }
}