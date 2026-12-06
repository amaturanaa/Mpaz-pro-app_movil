package com.example.mpaz_pro_app_movil.viewmodel

import com.example.mpaz_pro_app_movil.red.RepositorioCuenta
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
            it.copy(nombre = "Ana", correo = "ana@mpaz.cl", clave = "123456", confirmacion = "123456")
        }
    }

    // ---------- REGISTRO ----------

    @Test
    fun registrar_conCamposVacios_muestraErroresYNoLlamaAlServidor() {
        viewModel.registrar()

        val estado = viewModel.registro.value
        assertEquals("El nombre es obligatorio.", estado.errorNombre)
        assertEquals("El correo es obligatorio.", estado.errorCorreo)
        assertEquals("La contraseña es obligatoria.", estado.errorClave)
        assertEquals("Repite la contraseña.", estado.errorConfirmacion)
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any()) }
    }

    @Test
    fun registrar_antesDeIntentar_noMuestraErrores() {
        val estado = viewModel.registro.value
        assertNull(estado.errorNombre)
        assertNull(estado.errorCorreo)
        assertNull(estado.errorClave)
        assertNull(estado.errorConfirmacion)
    }

    @Test
    fun registrar_conDatosValidos_creaLaCuenta() {
        coEvery { repositorio.registrar("ana@mpaz.cl", "123456", "Ana") } returns Unit
        llenarRegistroValido()

        viewModel.registrar()

        assertTrue(viewModel.registro.value.registrado)
        assertFalse(viewModel.registro.value.enviando)
    }

    @Test
    fun registrar_correoRepetido409_muestraMensajeClaro() {
        coEvery { repositorio.registrar(any(), any(), any()) } throws errorHttp(409)
        llenarRegistroValido()

        viewModel.registrar()

        assertEquals("Ya existe una cuenta con ese correo.", viewModel.registro.value.mensajeError)
        assertFalse(viewModel.registro.value.registrado)
    }

    @Test
    fun registrar_sinConexion_avisaQueRevisenElBackend() {
        coEvery { repositorio.registrar(any(), any(), any()) } throws IOException("sin red")
        llenarRegistroValido()

        viewModel.registrar()

        assertEquals(
            "No hay conexión con el servidor. Revisa que el backend esté encendido.",
            viewModel.registro.value.mensajeError
        )
    }

    @Test
    fun editarRegistro_borraElMensajeDeErrorAnterior() {
        coEvery { repositorio.registrar(any(), any(), any()) } throws errorHttp(409)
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
}