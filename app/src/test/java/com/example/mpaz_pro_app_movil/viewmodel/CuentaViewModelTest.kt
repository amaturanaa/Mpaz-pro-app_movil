package com.example.mpaz_pro_app_movil.viewmodel

import com.example.mpaz_pro_app_movil.auth.CuentaAlumno
import com.example.mpaz_pro_app_movil.red.ClaveActualIncorrectaException
import com.example.mpaz_pro_app_movil.red.RepositorioCuenta
import com.example.mpaz_pro_app_movil.red.SinSesionException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CuentaViewModelTest {

    // Repositorio falso: decide qué "responde el servidor" en cada prueba.
    private val repositorio = mockk<RepositorioCuenta>()
    private lateinit var viewModel: CuentaViewModel

    @Before
    fun preparar() {
        // viewModelScope usa el hilo principal: en la prueba se reemplaza
        // por uno que ejecuta todo de inmediato.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = CuentaViewModel(repositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun llenarRegistroValido() {
        viewModel.editarRegistro {
            it.copy(
                nombre = "Ana",
                curso = "2° Básico A",
                correo = "ana@mpaz.cl",
                clave = "123456",
                confirmacion = "123456"
            )
        }
    }

    // ---------- REGISTRO ----------

    @Test
    fun registrar_conCamposVacios_muestraErroresYNoLlamaAlServidor() {
        viewModel.registrar()

        val estado = viewModel.registro.value
        assertEquals("El nombre es obligatorio.", estado.errorNombre)
        assertEquals("Elige tu curso.", estado.errorCurso)
        assertEquals("El correo es obligatorio.", estado.errorCorreo)
        assertEquals("La contraseña es obligatoria.", estado.errorClave)
        assertEquals("Repite la contraseña.", estado.errorConfirmacion)
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any(), any()) }
    }

    @Test
    fun registrar_antesDeIntentar_noMuestraErrores() {
        val estado = viewModel.registro.value
        assertNull(estado.errorNombre)
        assertNull(estado.errorCurso)
        assertNull(estado.errorCorreo)
        assertNull(estado.errorClave)
        assertNull(estado.errorConfirmacion)
    }

    @Test
    fun registrar_conDatosValidos_creaLaCuenta() {
        coEvery { repositorio.registrar("ana@mpaz.cl", "123456", "Ana", "2° Básico A") } returns Unit
        llenarRegistroValido()

        viewModel.registrar()

        assertTrue(viewModel.registro.value.registrado)
        assertFalse(viewModel.registro.value.enviando)
        // Se envía el curso que eligió
        coVerify(exactly = 1) { repositorio.registrar("ana@mpaz.cl", "123456", "Ana", "2° Básico A") }
    }

    @Test
    fun registrar_sinElegirCurso_noLlamaAlServidor() {
        llenarRegistroValido()
        viewModel.editarRegistro { it.copy(curso = null) }

        viewModel.registrar()

        assertEquals("Elige tu curso.", viewModel.registro.value.errorCurso)
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any(), any()) }
    }

    @Test
    fun registrar_correoRepetido409_muestraMensajeClaro() {
        coEvery { repositorio.registrar(any(), any(), any(), any()) } throws errorHttp(409)
        llenarRegistroValido()

        viewModel.registrar()

        assertEquals("Ya existe una cuenta con ese correo.", viewModel.registro.value.mensajeError)
        assertFalse(viewModel.registro.value.registrado)
    }

    @Test
    fun registrar_sinConexion_avisaQueRevisenElBackend() {
        coEvery { repositorio.registrar(any(), any(), any(), any()) } throws IOException("sin red")
        llenarRegistroValido()

        viewModel.registrar()

        assertEquals(
            "No hay conexión con el servidor. Revisa que el backend esté encendido.",
            viewModel.registro.value.mensajeError
        )
    }

    @Test
    fun editarRegistro_borraElMensajeDeErrorAnterior() {
        coEvery { repositorio.registrar(any(), any(), any(), any()) } throws errorHttp(409)
        llenarRegistroValido()
        viewModel.registrar()

        viewModel.editarRegistro { it.copy(correo = "otra@mpaz.cl") }

        assertNull(viewModel.registro.value.mensajeError)
    }

    @Test
    fun reiniciarRegistro_dejaElFormularioVacio() {
        llenarRegistroValido()
        viewModel.reiniciarRegistro()
        assertEquals(EstadoRegistro(), viewModel.registro.value)
    }

    // ---------- RECUPERAR CONTRASEÑA ----------

    @Test
    fun recuperar_conCorreoInvalido_noLlamaAlServidor() {
        viewModel.editarCorreoRecuperacion("ana")
        viewModel.recuperar()

        assertEquals("Al correo le falta el @.", viewModel.recuperacion.value.errorCorreo)
        coVerify(exactly = 0) { repositorio.recuperar(any()) }
    }

    @Test
    fun recuperar_conCorreoValido_muestraLaClaveTemporal() {
        coEvery { repositorio.recuperar("ana@mpaz.cl") } returns "Ab3kP9xQ"
        viewModel.editarCorreoRecuperacion("ana@mpaz.cl")

        viewModel.recuperar()

        assertEquals("Ab3kP9xQ", viewModel.recuperacion.value.claveTemporal)
    }

    @Test
    fun recuperar_cuentaInexistente404_muestraMensajeClaro() {
        coEvery { repositorio.recuperar(any()) } throws errorHttp(404)
        viewModel.editarCorreoRecuperacion("nadie@mpaz.cl")

        viewModel.recuperar()

        assertEquals("No existe una cuenta con ese correo.", viewModel.recuperacion.value.mensajeError)
        assertNull(viewModel.recuperacion.value.claveTemporal)
    }

    @Test
    fun reiniciarRecuperacion_limpiaLaClaveMostrada() {
        coEvery { repositorio.recuperar(any()) } returns "Ab3kP9xQ"
        viewModel.editarCorreoRecuperacion("ana@mpaz.cl")
        viewModel.recuperar()

        viewModel.reiniciarRecuperacion()

        assertEquals(EstadoRecuperacion(), viewModel.recuperacion.value)
    }

    // ---------- MANEJO DE EXCEPCIONES ----------

    @Test
    fun mensajeDeError_traduceCadaTipoDeError() {
        assertEquals("Revisa los datos: el servidor los rechazó.", viewModel.mensajeDeError(errorHttp(400)))
        assertEquals("El servidor respondió con un error (500).", viewModel.mensajeDeError(errorHttp(500)))
        assertEquals("Tu sesión venció. Vuelve a iniciar sesión.", viewModel.mensajeDeError(errorHttp(401)))
        assertEquals("Ocurrió un error inesperado. Inténtalo de nuevo.", viewModel.mensajeDeError(IllegalStateException()))
    }


    // ---------- MI PERFIL ----------

    private val beto = CuentaAlumno("estudiante@mpaz.cl", "Beto")

    private fun cargarABeto() {
        coEvery { repositorio.cargarPerfil() } returns beto
        viewModel.cargarPerfil()
    }

    @Test
    fun cargarPerfil_muestraLaCuentaYDejaElNombreParaEditar() {
        cargarABeto()

        val estado = viewModel.perfil.value
        assertTrue(estado.cuenta is CuentaAlumno)
        assertEquals("Beto", estado.nombre)
        assertFalse(estado.cargando)
        // Polimorfismo: el ViewModel solo conoce "Cuenta".
        assertEquals("¡Hola, Beto! Sigue aprendiendo ⭐", estado.cuenta?.saludo())
    }

    @Test
    fun cargarPerfil_tokenVencido401_pideVolverAIngresar() {
        coEvery { repositorio.cargarPerfil() } throws errorHttp(401)

        viewModel.cargarPerfil()

        assertTrue(viewModel.perfil.value.sesionVencida)
        assertEquals("Tu sesión venció. Vuelve a iniciar sesión.", viewModel.perfil.value.mensajeError)
    }

    @Test
    fun cargarPerfil_sinSesion_pideVolverAIngresar() {
        coEvery { repositorio.cargarPerfil() } throws SinSesionException()

        viewModel.cargarPerfil()

        assertTrue(viewModel.perfil.value.sesionVencida)
    }

    @Test
    fun cargarPerfil_sinConexion_noEsSesionVencida() {
        coEvery { repositorio.cargarPerfil() } throws IOException("sin red")

        viewModel.cargarPerfil()

        assertFalse(viewModel.perfil.value.sesionVencida)
        assertEquals(
            "No hay conexión con el servidor. Revisa que el backend esté encendido.",
            viewModel.perfil.value.mensajeError
        )
    }

    @Test
    fun guardarPerfil_soloNombre_noEnviaContrasenas() {
        cargarABeto()
        coEvery { repositorio.guardarPerfil("Beto Pérez", "", "") } returns
                CuentaAlumno("estudiante@mpaz.cl", "Beto Pérez")

        viewModel.editarPerfil { it.copy(nombre = "Beto Pérez") }
        viewModel.guardarPerfil()

        val estado = viewModel.perfil.value
        assertTrue(estado.guardado)
        assertEquals("Beto Pérez", estado.cuenta?.nombre)
        coVerify(exactly = 1) { repositorio.guardarPerfil("Beto Pérez", "", "") }
    }

    @Test
    fun guardarPerfil_nombreMuyCorto_noLlamaAlServidor() {
        cargarABeto()

        viewModel.editarPerfil { it.copy(nombre = "Be") }
        viewModel.guardarPerfil()

        assertEquals("El nombre debe tener al menos 3 caracteres.", viewModel.perfil.value.errorNombre)
        coVerify(exactly = 0) { repositorio.guardarPerfil(any(), any(), any()) }
    }

    @Test
    fun guardarPerfil_cambiarClaveSinLaActual_muestraErrorYNoLlamaAlServidor() {
        cargarABeto()

        viewModel.editarPerfil {
            it.copy(cambiarClave = true, claveNueva = "abcdef", confirmacion = "abcdef")
        }
        viewModel.guardarPerfil()

        val estado = viewModel.perfil.value
        assertEquals("Escribe tu contraseña actual.", estado.errorClaveActual)
        assertNull(estado.errorClaveNueva)
        assertNull(estado.errorConfirmacion)
        coVerify(exactly = 0) { repositorio.guardarPerfil(any(), any(), any()) }
    }

    @Test
    fun guardarPerfil_claveActualMala401_marcaElCampoClaveActual() {
        cargarABeto()
        coEvery { repositorio.guardarPerfil("Beto", "mala12", "abcdef") } throws
                ClaveActualIncorrectaException("La contraseña actual no es correcta.")

        viewModel.editarPerfil {
            it.copy(cambiarClave = true, claveActual = "mala12", claveNueva = "abcdef", confirmacion = "abcdef")
        }
        viewModel.guardarPerfil()

        val estado = viewModel.perfil.value
        assertEquals("La contraseña actual no es correcta.", estado.errorClaveActual)
        assertFalse(estado.guardado)
        assertFalse(estado.enviando)
        assertFalse(estado.sesionVencida)
    }

    @Test
    fun guardarPerfil_conClaveNuevaCorrecta_vaciaLasContrasenas() {
        cargarABeto()
        coEvery { repositorio.guardarPerfil("Beto", "123456", "abcdef") } returns beto

        viewModel.editarPerfil {
            it.copy(cambiarClave = true, claveActual = "123456", claveNueva = "abcdef", confirmacion = "abcdef")
        }
        viewModel.guardarPerfil()

        val estado = viewModel.perfil.value
        assertTrue(estado.guardado)
        assertFalse(estado.cambiarClave)
        assertEquals("", estado.claveActual)
        assertEquals("", estado.claveNueva)
        assertEquals("", estado.confirmacion)
    }

    @Test
    fun guardarPerfil_sinCambiarClave_ignoraLosCamposDeContrasena() {
        cargarABeto()
        coEvery { repositorio.guardarPerfil("Beto", "", "") } returns beto

        // Escribió algo en la clave, pero apagó el switch: no se valida ni se envía.
        viewModel.editarPerfil { it.copy(cambiarClave = false, claveNueva = "x") }
        viewModel.guardarPerfil()

        assertTrue(viewModel.perfil.value.guardado)
        coVerify(exactly = 1) { repositorio.guardarPerfil("Beto", "", "") }
    }

    @Test
    fun editarPerfil_borraElErrorDeClaveActual() {
        cargarABeto()
        coEvery { repositorio.guardarPerfil(any(), any(), any()) } throws
                ClaveActualIncorrectaException("La contraseña actual no es correcta.")
        viewModel.editarPerfil {
            it.copy(cambiarClave = true, claveActual = "mala12", claveNueva = "abcdef", confirmacion = "abcdef")
        }
        viewModel.guardarPerfil()

        viewModel.editarPerfil { it.copy(claveActual = "123456") }

        assertNull(viewModel.perfil.value.errorClaveActual)
    }

    @Test
    fun reiniciarPerfil_olvidaLaCuenta() {
        cargarABeto()
        viewModel.reiniciarPerfil()
        assertEquals(EstadoPerfil(), viewModel.perfil.value)
    }
}