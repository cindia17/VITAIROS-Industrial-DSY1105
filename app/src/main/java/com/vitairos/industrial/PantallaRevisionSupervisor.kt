
package com.vitairos.industrial

import android.widget.Toast
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun fueRechazado(estado: String) =
    estado == "RECHAZADO" || estado == "REQUIERE_CORRECCIÓN"

private val RojoBrillante = Color(0xFFFF1744)
private val RojoOscuro = Color(0xFF8B0000)
private val Dorado = Color(0xFFFFD700)

@Composable
private fun estiloDorado(): TextStyle = LocalTextStyle.current.copy(
    shadow = Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 3f)
)

@Composable
private fun colorParpadeoDorado(): Color {
    val transicion = rememberInfiniteTransition(label = "bordeDorado")
    val color by transicion.animateColor(
        initialValue = Dorado,
        targetValue = Color(0xFFFFF59D),
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "dorado"
    )
    return color
}

@Composable
private fun EtiquetaRechazado(color: Color = RojoBrillante) {
    val enTarjeta = color == RojoBrillante
    Text(
        text = "✕ RECHAZADO",
        color = if (enTarjeta) Dorado else color,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        style = if (enTarjeta) estiloDorado() else LocalTextStyle.current,
        modifier = Modifier
            .then(
                if (enTarjeta) Modifier.background(Color.Black, RoundedCornerShape(8.dp))
                else Modifier
            )
            .border(2.dp, if (enTarjeta) Dorado else color, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
fun PantallaRevisionSupervisor(
    alVolver: () -> Unit
) {

    val contexto = LocalContext.current

    val baseDatos = remember(contexto) {
        VitairosDatabase.obtenerBaseDatos(contexto)
    }

    val alcance = rememberCoroutineScope()

    val flujoReportes = remember(baseDatos) {
        baseDatos.reporteDao().obtenerReportes()
    }

    val reportes by flujoReportes.collectAsState(
        initial = emptyList()
    )

    var idSeleccionado by remember {
        mutableStateOf<Int?>(null)
    }

    ColumnaPantalla {

        Titulo("REVISIÓN DEL SUPERVISOR")

        Spacer(Modifier.height(15.dp))

        if (idSeleccionado == null) {

            TextoSecundario(
                "Seleccione un reporte para revisarlo"
            )

            Spacer(Modifier.height(20.dp))

            if (reportes.isEmpty()) {

                TextoSecundario(
                    "No existen reportes guardados"
                )

            } else {

                reportes.forEach { reporte ->

                    val rechazado = fueRechazado(reporte.estado)
                    val colorTexto = if (rechazado) Dorado else Color.White
                    val estiloTexto = if (rechazado) estiloDorado() else LocalTextStyle.current

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (rechazado) Modifier.border(4.dp, colorParpadeoDorado(), RoundedCornerShape(12.dp))
                                else Modifier
                            ),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (rechazado) RojoOscuro else Color(0xFF12392D)
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = "REPORTE N.º ${reporte.id}",
                                color = colorTexto,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (rechazado) 18.sp else 14.sp,
                                style = estiloTexto
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = "Documento: ${reporte.identificadorDocumento}",
                                color = colorTexto,
                                fontWeight = if (rechazado) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 15.sp,
                                style = estiloTexto
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Tipo: ${reporte.tipoReporte}",
                                color = colorTexto,
                                fontWeight = if (rechazado) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 15.sp,
                                style = estiloTexto
                            )
                            Spacer(Modifier.height(8.dp))

                            if (rechazado) {
                                EtiquetaRechazado()
                            } else {
                                TextoDato(
                                    "Estado",
                                    nombreEstadoVisible(reporte.estado),
                                    colorDeEstado(reporte.estado)
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            BotonVerde(if (porRevisar(reporte.estado)) "REVISAR REPORTE" else "VER REPORTE") {
                                idSeleccionado = reporte.id
                            }
                        }
                    }

                    Spacer(Modifier.height(15.dp))
                }
            }

            Spacer(Modifier.height(20.dp))

            BotonVolver(alVolver)

        } else {

            val reporte = reportes.find {
                it.id == idSeleccionado
            }

            if (reporte == null) {

                TextoError("No se encontró el reporte")

            } else {

                var observacionSupervisor by remember(
                    reporte.id
                ) {
                    mutableStateOf(
                        reporte.observacionSupervisor
                    )
                }

                var mensaje by remember(reporte.id) {
                    mutableStateOf("")
                }

                var guardando by remember(reporte.id) {
                    mutableStateOf(false)
                }

                TextoSecundario(
                    "REPORTE N.º ${reporte.id}"
                )

                Spacer(Modifier.height(20.dp))

                TextoDato(
                    "Documento",
                    reporte.identificadorDocumento
                )

                TextoDato(
                    "Tipo",
                    reporte.tipoReporte
                )

                TextoDato(
                    "Versión",
                    reporte.version
                )

                TextoDato(
                    "Proceso",
                    reporte.proceso
                )

                if (reporte.area.isNotBlank()) {
                    TextoDato("Área / Faena", reporte.area)
                }

                if (reporte.equipo.isNotBlank()) {
                    TextoDato("Equipo / TAG", reporte.equipo)
                }

                if (reporte.turno.isNotBlank()) {
                    TextoDato("Turno", reporte.turno)
                }

                if (reporte.severidad.isNotBlank()) {
                    TextoDato("Severidad", reporte.severidad)
                }

                TextoDato(
                    "Fecha",
                    reporte.fechaHora
                )

                TextoDato(
                    "Operador",
                    reporte.usuario
                )

                TextoDato(
                    "Observaciones del operador",
                    reporte.observaciones
                )

                if (fueRechazado(reporte.estado)) {
                    EtiquetaRechazado()
                } else {
                    TextoDato(
                        "Estado",
                        nombreEstadoVisible(reporte.estado),
                        colorDeEstado(reporte.estado)
                    )
                }

                Spacer(Modifier.height(15.dp))

                VistaAdjuntos(reporte.archivoLocal)

                Spacer(Modifier.height(20.dp))

                if (porRevisar(reporte.estado)) {

                    CampoTexto(
                        valor = observacionSupervisor,
                        alCambiar = {
                            observacionSupervisor = it
                        },
                        etiqueta = "Observación del supervisor",
                        unaLinea = false
                    )

                    Spacer(Modifier.height(20.dp))

                    BotonVerde("APROBAR REPORTE") {

                        if (!guardando) {

                            guardando = true
                            mensaje = "Guardando aprobación..."

                            alcance.launch {

                                try {

                                    val cambiados = withContext(Dispatchers.IO) {

                                        baseDatos.reporteDao()
                                            .aprobarReporte(reporte.id, observacionSupervisor.trim())
                                    }

                                    Toast.makeText(
                                        contexto,
                                        if (cambiados > 0) "Reporte aprobado exitosamente"
                                        else "Este reporte ya fue revisado",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    idSeleccionado = null

                                } catch (e: Exception) {

                                    mensaje = "Error: " +
                                            (e.localizedMessage
                                                ?: "No se pudo aprobar")

                                } finally {

                                    guardando = false
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(15.dp))

                    BotonVerde(
                        "RECHAZAR REPORTE",
                        colorFondo = Color(0xFFD32F2F),
                        colorTexto = Color.Black
                    ) {

                        if (observacionSupervisor.isBlank()) {

                            mensaje =
                                "Debe escribir el motivo del rechazo"

                        } else if (!guardando) {

                            guardando = true
                            mensaje = "Guardando rechazo..."

                            alcance.launch {

                                try {

                                    val cambiados = withContext(Dispatchers.IO) {

                                        baseDatos.reporteDao()
                                            .rechazarReporte(reporte.id, observacionSupervisor.trim())
                                    }

                                    Toast.makeText(
                                        contexto,
                                        if (cambiados > 0) "Reporte rechazado exitosamente"
                                        else "Este reporte ya fue revisado",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    idSeleccionado = null

                                } catch (e: Exception) {

                                    mensaje = "Error: " +
                                            (e.localizedMessage
                                                ?: "No se pudo rechazar")

                                } finally {

                                    guardando = false
                                }
                            }
                        }
                    }

                } else {

                    TextoSecundario(
                        when (reporte.estado) {
                            "APROBADO" -> "Reporte aprobado. Ya no se puede rechazar ni modificar."
                            "RECHAZADO", "REQUIERE_CORRECCIÓN" -> "Reporte rechazado. Esperando la corrección del operador."
                            else -> "Este reporte todavía no está disponible para revisión."
                        }
                    )

                    Spacer(Modifier.height(15.dp))

                    if (
                        reporte.observacionSupervisor.isNotBlank()
                    ) {

                        TextoDato(
                            "Observación del supervisor",
                            reporte.observacionSupervisor
                        )
                    }
                }

                if (mensaje.isNotEmpty()) {

                    Spacer(Modifier.height(20.dp))

                    TextoSecundario(mensaje)
                }
            }

            Spacer(Modifier.height(25.dp))

            BotonVolver(
                alPulsar = {
                    idSeleccionado = null
                },
                texto = "VOLVER A LOS REPORTES"
            )
        }
    }
}
