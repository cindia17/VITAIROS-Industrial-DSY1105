package com.vitairos.industrial

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val RojoAlerta = Color(0xFFFF1744)
val RojoAlertaOscuro = Color(0xFFB00020)
val AmarilloAlerta = Color(0xFFFFEB3B)

fun necesitaCorreccion(estado: String) =
    estado == "ERROR" || estado == "RECHAZADO" || estado == "REQUIERE_CORRECCIÓN"

fun nombreEstadoVisible(estado: String) =
    if (estado == "REQUIERE_CORRECCIÓN") "RECHAZADO" else estado

@Composable
fun estiloConSombra(): TextStyle = LocalTextStyle.current.copy(
    shadow = Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)
)

@Composable
fun colorParpadeoFondo(): Color {
    val transicion = rememberInfiniteTransition(label = "parpadeoFondo")
    val color by transicion.animateColor(
        initialValue = RojoAlerta,
        targetValue = RojoAlertaOscuro,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "fondo"
    )
    return color
}

@Composable
fun colorParpadeoBorde(): Color {
    val transicion = rememberInfiniteTransition(label = "parpadeoBorde")
    val color by transicion.animateColor(
        initialValue = AmarilloAlerta,
        targetValue = Color.White,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "borde"
    )
    return color
}

@Composable
fun AvisoCorreccion(
    estado: String,
    motivo: String = "",
    modifier: Modifier = Modifier
) {
    val esError = estado == "ERROR"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(3.dp, colorParpadeoBorde(), RoundedCornerShape(12.dp))
            .background(colorParpadeoFondo(), RoundedCornerShape(12.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (esError) "⚠ ERROR AL ENVIAR ⚠" else "⚠ RECHAZADO ⚠",
            color = AmarilloAlerta,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            style = estiloConSombra()
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (esError) "Reintente o corrija el reporte" else "CORRIJA ESTE REPORTE ENSEGUIDA",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            style = estiloConSombra()
        )
        if (motivo.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Motivo: $motivo",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                style = estiloConSombra()
            )
        }
    }
}
