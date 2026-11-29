package com.vitairos.industrial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private object ClimaSesion {
    val mostrado = mutableSetOf<String>()
}

data class Clima(
    val temperatura: Double,
    val sensacion: Double,
    val codigo: Int,
    val viento: Double,
    val humedad: Int,
    val maxima: Double,
    val minima: Double,
    val uv: Double,
    val probLluvia: Int
)

private class Escenario(
    val codigos: List<Int>,
    val maxima: ClosedFloatingPointRange<Double>,
    val amplitud: ClosedFloatingPointRange<Double>,
    val uv: ClosedFloatingPointRange<Double>,
    val viento: ClosedFloatingPointRange<Double>,
    val humedad: IntRange,
    val lluvia: IntRange
)

private val ESCENARIOS = listOf(
    Escenario(listOf(0), 28.0..36.0, 12.0..18.0, 8.0..12.0, 5.0..20.0, 10..30, 0..5),
    Escenario(listOf(0, 1), 22.0..29.0, 10.0..15.0, 5.0..9.0, 5.0..25.0, 20..45, 0..10),
    Escenario(listOf(2, 3), 15.0..22.0, 6.0..10.0, 2.0..5.0, 10.0..30.0, 45..70, 10..35),
    Escenario(listOf(45, 48), 10.0..16.0, 4.0..7.0, 1.0..3.0, 0.0..10.0, 85..100, 5..25),
    Escenario(listOf(61, 63, 80), 8.0..15.0, 3.0..6.0, 0.0..2.0, 15.0..35.0, 75..95, 60..95),
    Escenario(listOf(95), 14.0..22.0, 4.0..8.0, 1.0..3.0, 35.0..60.0, 70..95, 70..100),
    Escenario(listOf(71, 73), -4.0..4.0, 5.0..9.0, 1.0..4.0, 10.0..40.0, 60..90, 50..90),
    Escenario(listOf(0, 1), 12.0..18.0, 14.0..20.0, 6.0..10.0, 40.0..70.0, 10..25, 0..5)
)

private fun ClosedFloatingPointRange<Double>.azar() = Random.nextDouble(start, endInclusive)

private fun simularClima(): Clima {
    val e = ESCENARIOS.random()
    val maxima = e.maxima.azar()
    val minima = maxima - e.amplitud.azar()
    val temperatura = minima + (maxima - minima) * Random.nextDouble(0.4, 1.0)
    val viento = e.viento.azar()
    return Clima(
        temperatura = temperatura,
        sensacion = temperatura - viento / 10 + Random.nextDouble(-1.0, 1.0),
        codigo = e.codigos.random(),
        viento = viento,
        humedad = e.humedad.random(),
        maxima = maxima,
        minima = minima,
        uv = e.uv.azar(),
        probLluvia = e.lluvia.random()
    )
}

private fun descripcionClima(codigo: Int): Pair<String, String> = when (codigo) {
    0 -> "☀️" to "Despejado"
    1, 2 -> "🌤️" to "Parcialmente nublado"
    3 -> "☁️" to "Nublado"
    45, 48 -> "🌫️" to "Niebla"
    in 51..57 -> "🌦️" to "Llovizna"
    in 61..67 -> "🌧️" to "Lluvia"
    in 71..77, 85, 86 -> "❄️" to "Nieve"
    in 80..82 -> "🌧️" to "Chubascos"
    in 95..99 -> "⛈️" to "Tormenta"
    else -> "🌡️" to "Sin datos"
}

private fun consejos(c: Clima): List<Pair<String, Boolean>> {
    val lista = mutableListOf<Pair<String, Boolean>>()
    if (c.uv >= 3 || c.maxima >= 25) {
        val extra = if (c.uv >= 8) " Re-aplicar cada 2 horas, use lentes oscuros y legionario." else ""
        lista += "🧴 USE BLOQUEADOR SOLAR FPS 50+ (UV ${c.uv.roundToInt()}).$extra" to true
    }
    if (c.maxima >= 30) lista += "💧 Mucho calor: hidrátese seguido y descanse a la sombra." to true
    if (c.minima <= 5) lista += "🧥 Frío: use ropa térmica y guantes." to false
    if (c.probLluvia >= 50) lista += "☔ Lluvia probable (${c.probLluvia}%): lleve chaqueta impermeable." to false
    if (c.viento >= 40) lista += "💨 Viento fuerte: precaución en trabajos en altura." to false
    if (c.codigo in 95..99) lista += "⚡ Tormenta eléctrica: suspenda trabajos al aire libre." to true
    if (lista.isEmpty()) lista += "✅ Condiciones normales. Use su EPP habitual." to false
    return lista
}

@Composable
fun DialogoClima(rol: String) {

    var visible by remember { mutableStateOf(rol !in ClimaSesion.mostrado) }
    if (!visible) return

    var clima by remember { mutableStateOf<Clima?>(null) }

    LaunchedEffect(Unit) {
        delay(700)
        clima = simularClima()
    }

    val cerrar = {
        ClimaSesion.mostrado += rol
        visible = false
    }

    AlertDialog(
        onDismissRequest = cerrar,
        containerColor = Color(0xFF102B23),
        title = {
            Text(
                "CLIMA DE HOY",
                color = Color(0xFFD9B46C),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                val c = clima
                if (c == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Color(0xFFD9B46C), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Consultando el clima...", color = Color.White)
                    }
                } else {
                    val (icono, descripcion) = descripcionClima(c.codigo)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(icono, fontSize = 44.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "${c.temperatura.roundToInt()}°C",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 32.sp
                            )
                            Text(descripcion, color = Color(0xFFAAB6B7), fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Máx ${c.maxima.roundToInt()}°C · Mín ${c.minima.roundToInt()}°C · " +
                            "Sensación ${c.sensacion.roundToInt()}°C",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Text(
                        "UV ${c.uv.roundToInt()} · Viento ${c.viento.roundToInt()} km/h · " +
                            "Humedad ${c.humedad}% · Lluvia ${c.probLluvia}%",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "RECOMENDACIONES",
                        color = Color(0xFFD9B46C),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    consejos(c).forEach { (texto, importante) ->
                        Text(
                            texto,
                            color = if (importante) Color.Black else Color.White,
                            fontWeight = if (importante) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .then(
                                    if (importante) Modifier.background(Color(0xFFFFD54F), RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .padding(if (importante) 8.dp else 0.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = cerrar,
                modifier = Modifier.efectoPresion(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A859))
            ) {
                Text("ENTENDIDO", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}
