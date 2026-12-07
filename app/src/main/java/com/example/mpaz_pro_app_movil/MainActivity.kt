package com.example.mpaz_pro_app_movil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
// NUEVO: AnimatedContent anima el cambio entre login y panel.
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.mpaz_pro_app_movil.auth.RolUsuario
import com.example.mpaz_pro_app_movil.auth.UsuarioDemo
// NUEVO: transiciones compartidas de la app.
import com.example.mpaz_pro_app_movil.components.Transiciones
import com.example.mpaz_pro_app_movil.screens.login.LoginScreen
import com.example.mpaz_pro_app_movil.screens.cuenta.RecuperarScreen
import com.example.mpaz_pro_app_movil.screens.cuenta.RegistroScreen
import com.example.mpaz_pro_app_movil.screens.docente.DocenteScreen
import com.example.mpaz_pro_app_movil.screens.estudiante.EstudianteScreen
import com.example.mpaz_pro_app_movil.screens.utp.UtpScreen
import com.example.mpaz_pro_app_movil.ui.theme.MPAZ_PRO_APP_MOVILTheme
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
// NUEVO: Mi perfil.
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mpaz_pro_app_movil.red.Sesion
import com.example.mpaz_pro_app_movil.screens.cuenta.PerfilScreen
import com.example.mpaz_pro_app_movil.viewmodel.CuentaViewModel


// ACTIVIDAD PRINCIPAL: PUNTO DE ENTRADA DE LA APP
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Jetpack Compose dibuja toda la aplicación aquí.
        setContent {
            MPAZ_PRO_APP_MOVILTheme {
                AplicacionMPAZ()
            }
        }
    }
}


// NUEVO: pantallas que se pueden ver SIN haber iniciado sesión.
enum class PantallaInicio { LOGIN, REGISTRO, RECUPERAR }


// CONTROLADOR DE ACCESO A LAS TRES VISTAS
@Composable
fun AplicacionMPAZ() {

    // null = todavía no hay ninguna sesión iniciada.
    // Al ingresar correctamente, guardamos la cuenta.
    //
    // rememberSaveable (en vez de remember) hace que la sesión
    // sobreviva cuando Android recrea la pantalla, por ejemplo al
    // girar el celular. Si se cierra la app del todo, se vuelve a
    // pedir ingreso. Nunca se guarda la clave, solo usuario, nombre y rol.
    var usuarioActivo by rememberSaveable(stateSaver = SaverUsuarioDemo) {
        mutableStateOf<UsuarioDemo?>(null)
    }

    // NUEVO: sin sesión -> login, registro o recuperar contraseña.
    var pantallaInicio by rememberSaveable { mutableStateOf(PantallaInicio.LOGIN) }

    // NUEVO (Mi perfil): un solo CuentaViewModel para toda la app. Guarda la
    // Cuenta de quien inició sesión; la usan el saludo de los 3 paneles
    // y la pantalla Mi perfil.
    val cuentaViewModel: CuentaViewModel = viewModel()
    val perfil by cuentaViewModel.perfil.collectAsState()

    // true = se está viendo Mi perfil en vez del panel del rol.
    var viendoPerfil by rememberSaveable { mutableStateOf(false) }

    // Al iniciar sesión se pide la cuenta al backend (GET /auth/perfil).
    // Si ya se tiene (por ejemplo, después de girar el teléfono), no se repite.
    LaunchedEffect(usuarioActivo) {
        if (usuarioActivo != null && perfil.cuenta == null) {
            cuentaViewModel.cargarPerfil()
        }
    }

    // Al cerrar sesión se vuelve al login.
    // NUEVO: también se borra el token y se olvida la cuenta, para que la
    // próxima persona que ingrese no vea el nombre de la anterior.
    fun cerrarSesion() {
        Sesion.cerrar()
        cuentaViewModel.reiniciarPerfil()
        viendoPerfil = false
        usuarioActivo = null
        pantallaInicio = PantallaInicio.LOGIN
    }


    // TRANSICIÓN ANIMADA LOGIN <-> PANEL
    // AnimatedContent observa usuarioActivo. Cada vez que cambia
    // (alguien inicia o cierra sesión), dibuja la pantalla nueva
    // con una animación mientras la anterior se va.
    AnimatedContent(
        targetState = usuarioActivo,
        modifier = Modifier.fillMaxSize(),

        // contentKey reemplaza al antiguo key(usuarioSesion.usuario):
        // si cambia el nombre de usuario se considera otra pantalla
        // y su estado visual parte desde cero.
        contentKey = { usuario -> usuario?.usuario },

        // targetState = hacia dónde vamos.
        // Si hay usuario, estamos entrando; si es null, saliendo.
        transitionSpec = {
            if (targetState != null) {
                Transiciones.entrarSesion()
            } else {
                Transiciones.salirSesion()
            }
        },
        label = "transicionSesion"
    ) { usuarioSesion ->
        // usuarioSesion es el valor que corresponde a ESTA pantalla.
        // Dentro del bloque else Kotlin sabe que NO es nulo,
        // así que seguimos sin usar !!.

        if (usuarioSesion == null) {

            // Sin sesión: login, registro o recuperar contraseña.
            // AnimatedContent desliza suavemente de una a otra.
            AnimatedContent(
                targetState = pantallaInicio,
                // Hacia registro o recuperar avanza; de vuelta al login retrocede.
                transitionSpec = {
                    if (targetState == PantallaInicio.LOGIN) Transiciones.retroceder()
                    else Transiciones.avanzar()
                },
                label = "pantallaInicio"
            ) { pantalla ->
                when (pantalla) {
                    PantallaInicio.LOGIN -> LoginScreen(
                        onIngresar = { usuarioValidado -> usuarioActivo = usuarioValidado },
                        onCrearCuenta = { pantallaInicio = PantallaInicio.REGISTRO },
                        onOlvideClave = { pantallaInicio = PantallaInicio.RECUPERAR }
                    )
                    PantallaInicio.REGISTRO -> RegistroScreen(
                        onVolver = { pantallaInicio = PantallaInicio.LOGIN }
                    )
                    PantallaInicio.RECUPERAR -> RecuperarScreen(
                        onVolver = { pantallaInicio = PantallaInicio.LOGIN }
                    )
                }
            }

        } else {

            // POLIMORFISMO: perfil.cuenta es de tipo Cuenta. Aquí no se
            // pregunta si es alumno, docente o UTP: cada subclase arma su
            // propio saludo. null mientras el perfil se carga.
            val saludo = perfil.cuenta?.saludo()

            // NUEVO: Mi perfil entra desde la derecha y, al volver,
            // el panel regresa desde la izquierda.
            AnimatedContent(
                targetState = viendoPerfil,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (targetState) Transiciones.avanzar() else Transiciones.retroceder()
                },
                label = "miPerfil"
            ) { enPerfil ->

                if (enPerfil) {
                    PerfilScreen(
                        viewModel = cuentaViewModel,
                        onVolver = { viendoPerfil = false },
                        onCerrarSesion = { cerrarSesion() }
                    )
                } else {
                    when (usuarioSesion.rol) {

                        // ALUMNO: conserva la pantalla original
                        // con unidades, las cuatro pruebas y avance.
                        RolUsuario.ALUMNO -> EstudianteScreen(
                            onCerrarSesion = { cerrarSesion() },
                            onMiPerfil = { viendoPerfil = true },
                            saludo = saludo
                        )

                        // DOCENTE: panel con unidades publicadas, asignaciones e informes.
                        RolUsuario.DOCENTE -> DocenteScreen(
                            onCerrarSesion = { cerrarSesion() },
                            onMiPerfil = { viendoPerfil = true },
                            saludo = saludo
                        )

                        // UTP: abre el panel UTP que ya existía.
                        RolUsuario.UTP -> UtpScreen(
                            onCerrarSesion = { cerrarSesion() },
                            onMiPerfil = { viendoPerfil = true },
                            saludo = saludo
                        )
                    }
                }
            }
        }
    }
}

// Convierte el usuario en una lista simple de textos para guardarla
// y lo reconstruye al volver. null = sin sesión.
private val SaverUsuarioDemo = listSaver<UsuarioDemo?, String>(
    save = { usuario ->
        if (usuario == null) emptyList()
        else listOf(usuario.usuario, usuario.nombre, usuario.rol.name)
    },
    restore = { datos ->
        if (datos.size == 3) {
            UsuarioDemo(
                usuario = datos[0],
                nombre = datos[1],
                rol = RolUsuario.valueOf(datos[2])
            )
        } else {
            null
        }
    }
)