package com.example.mpaz_pro_app_movil.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow


// TÍTULO DE LA BARRA SUPERIOR CON SALUDO
// Muestra una línea chica con el saludo de la cuenta ("¡Hola, Beto!...")
// sobre el título de la pestaña. El saludo llega como texto: esta función
// no sabe si la cuenta es de alumno, docente o UTP.
// Mientras el perfil se carga (saludo = null) solo se ve el título, y el
// saludo aparece después con una animación suave.
@Composable
fun TituloConSaludo(
    saludo: String?,
    titulo: @Composable () -> Unit
) {
    Column {
        AnimatedVisibility(
            visible = saludo != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = saludo.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        titulo()
    }
}