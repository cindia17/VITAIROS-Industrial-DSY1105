package com.vitairos.industrial

import android.app.Application
import android.widget.Toast
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val Tarjeta = Color(0xE6102B23)
private val BordeTarjeta = Color(0x33FFFFFF)
private val TextoClaro = Color(0xFFFBF7F1)
private val TextoGris = Color(0xFFAAB6B7)
private val VerdeAcento = Color(0xFF2EE66B)
private val AzulAcento = Color(0xFF3FA2FF)
private val OroAcento = Color(0xFFD9B46C)

private class PerfilOperador(
    val nombre: String,
    val edad: String,
    val cargo: String,
    val trabajo: String,
    val supervisor: String,
    val ingreso: String,
    val meses: String,
    val suplente: String,
    val vehiculo: String
)

private val PERFIL_SIMULADO = PerfilOperador(
    nombre = "Camila Rojas Fuentes",
    edad = "34 años",
    cargo = "Operadora de planta",
    trabajo = "Controla los equipos de molienda, hace inspecciones y reporta fallas",
    supervisor = "Andrés Soto Vidal",
    ingreso = "01/03/2025",
    meses = "20 meses",
    suplente = "Sí — Diego Navarro Paz",
    vehiculo = "Camión aljibe CA-12"
)

private val PERFIL_SUPERVISOR = listOf(
    "Edad" to "41 años",
    "Cargo" to "Supervisor de planta",
    "Trabajo" to "Revisa, aprueba o rechaza los reportes de los operadores y coordina el trabajo en planta",
    "Operadores a cargo" to "12",
    "Fecha de ingreso" to "15/08/2021",
    "Tiempo trabajando" to "63 meses",
    "Suplente" to "Sí — Rodrigo Lagos Muñoz",
    "Vehículo a cargo" to "Camioneta 4x4 VT-08"
)

@Composable
private fun DialogoPerfil(
    foto: @Composable () -> Unit,
    nombre: String,
    cargo: String,
    datos: List<Pair<String, String>>,
    alCerrarSesion: () -> Unit,
    alVolver: () -> Unit
) {
    AlertDialog(
        onDismissRequest = alVolver,
        containerColor = Color(0xFF102B23),
        title = { Text("PERFIL", color = OroAcento, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF2C6FB8), Color(0xFF0D2A4A)))),
                        contentAlignment = Alignment.Center
                    ) {
                        foto()
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(nombre, color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(cargo, color = VerdeAcento, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                datos.forEach { (etiqueta, valor) -> DatoPerfil(etiqueta, valor) }
                Spacer(Modifier.height(10.dp))
                Text("Perfil simulado para demostración", color = TextoGris, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = alCerrarSesion,
                modifier = Modifier.efectoPresion(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
            ) { Text("CERRAR SESIÓN", color = Color.Black, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = alVolver, modifier = Modifier.efectoPresion()) {
                Text("VOLVER", color = TextoClaro)
            }
        }
    )
}

@Composable
private fun FotoSupervisor() {
    Image(
        painter = painterResource(R.drawable.foto_supervisor),
        contentDescription = "Foto del supervisor",
        modifier = Modifier.fillMaxSize().clip(CircleShape),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun PanelSupervisor(
    consultarReportes: () -> Unit,
    alSalir: () -> Unit
) {
    val app = LocalContext.current.applicationContext as Application
    val viewModel = remember { ReportesViewModel(app) }
    val reportes by viewModel.reportes.collectAsState()

    val porRevisar = reportes.filter { it.estado in listOf("PENDIENTE", "EN_COLA", "SINCRONIZADO") }
    val rechazados = reportes.filter { it.estado == "RECHAZADO" || it.estado == "REQUIERE_CORRECCIÓN" }
    val cntEnCola = reportes.count { it.estado == "EN_COLA" || it.estado == "PENDIENTE" }
    val cntSync = reportes.count { it.estado == "SINCRONIZADO" || it.estado == "APROBADO" }
    val recientes = reportes.take(3)

    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val dao = remember(contexto) { VitairosDatabase.obtenerBaseDatos(contexto).reporteDao() }

    var perfilAbierto by remember { mutableStateOf(false) }
    var reporteARechazar by remember { mutableStateOf<Reporte?>(null) }

    val aprobar: (Reporte) -> Unit = { r ->
        alcance.launch {
            withContext(Dispatchers.IO) { dao.actualizarReporte(r.copy(estado = "SINCRONIZADO")) }
            Toast.makeText(contexto, "Reporte aprobado exitosamente", Toast.LENGTH_LONG).show()
        }
    }

    reporteARechazar?.let { r ->
        DialogoRechazo(
            reporte = r,
            alConfirmar = { motivo ->
                reporteARechazar = null
                alcance.launch {
                    withContext(Dispatchers.IO) {
                        dao.actualizarReporte(r.copy(estado = "REQUIERE_CORRECCIÓN", observacionSupervisor = motivo))
                    }
                    Toast.makeText(contexto, "Reporte rechazado exitosamente", Toast.LENGTH_LONG).show()
                }
            },
            alCancelar = { reporteARechazar = null }
        )
    }

    if (perfilAbierto) {
        DialogoPerfil(
            foto = { FotoSupervisor() },
            nombre = "Andrés Soto Vidal",
            cargo = "Supervisor de planta",
            datos = PERFIL_SUPERVISOR,
            alCerrarSesion = { perfilAbierto = false; alSalir() },
            alVolver = { perfilAbierto = false }
        )
    }

    PantallaConBarra(
        barra = {
            BarraInferior(
                notificaciones = porRevisar.size,
                alReportes = consultarReportes,
                alNotificaciones = consultarReportes,
                alPerfil = { perfilAbierto = true },
                fotoPerfil = { FotoSupervisor() }
            )
        }
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.logo_vitairos),
                contentDescription = "Logo VITAIROS",
                modifier = Modifier.size(60.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("VITAIROS", color = TextoClaro, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text("INDUSTRIAL", color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 1.sp)
            }
            CampanaNotificaciones(porRevisar.size, consultarReportes)
        }

        Spacer(Modifier.height(16.dp))
        TarjetaClimaPanel()
        Spacer(Modifier.height(14.dp))

        TarjetaPanel(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF2C6FB8), Color(0xFF0D2A4A))))
                        .border(2.dp, VerdeAcento, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    FotoSupervisor()
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Bienvenido/a", color = TextoClaro, fontSize = 16.sp)
                    Text("Supervisor", color = AzulAcento, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
                    Text("Revisión y seguimiento de reportes", color = TextoGris, fontSize = 12.sp)
                }
            }
        }

        if (rechazados.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            AvisoRechazadosFijo(rechazados, consultarReportes)
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CuadroEstado("📄", "En cola", cntEnCola, AzulAcento, Modifier.weight(1f), consultarReportes)
            CuadroEstado("🕒", "Por revisar", porRevisar.size, OroAcento, Modifier.weight(1f), consultarReportes)
            CuadroEstado("✅", "Sincronizados", cntSync, VerdeAcento, Modifier.weight(1f), consultarReportes)
            CuadroEstado("❌", "Rechazados", rechazados.size, Color(0xFFFF4D4D), Modifier.weight(1f), consultarReportes)
        }

        Spacer(Modifier.height(14.dp))

        TarjetaPanel(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📋", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Reportes Pendientes",
                        color = TextoClaro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Ver todos ›",
                        color = TextoGris,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { consultarReportes() }
                            .padding(6.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (porRevisar.isEmpty()) {
                    Text("No hay reportes por revisar", color = TextoGris, fontSize = 13.sp)
                } else {
                    porRevisar.take(3).forEachIndexed { i, r ->
                        if (i > 0) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(BordeTarjeta))
                        }
                        FilaPendiente(
                            reporte = r,
                            alAprobar = { aprobar(r) },
                            alRechazar = { reporteARechazar = r }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        TarjetaPanel(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("⚡", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("Acciones Rápidas", color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccionRapida("🔍", "Consultar reportes", Modifier.weight(1f), consultarReportes)
                    AccionRapida("📊", "Estado de reportes", Modifier.weight(1f), consultarReportes)
                }
            }
        }

        if (recientes.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(
                "ACTIVIDAD RECIENTE",
                color = TextoGris,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(10.dp))
            recientes.forEach { reporte ->
                FilaReciente(reporte)
                Spacer(Modifier.height(6.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        BotonVolver(alPulsar = alSalir, texto = "CERRAR SESIÓN")
    }
}

@Composable
private fun CuadroEstado(
    icono: String,
    etiqueta: String,
    valor: Int,
    color: Color,
    modifier: Modifier,
    alPulsar: () -> Unit
) {
    val forma = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .height(110.dp)
            .efectoPresion()
            .clip(forma)
            .background(Tarjeta)
            .border(1.5.dp, color.copy(alpha = 0.7f), forma)
            .clickable { alPulsar() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(icono, fontSize = 22.sp)
        Text(etiqueta, color = TextoClaro, fontSize = 11.sp, maxLines = 1)
        Text("$valor", color = TextoClaro, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
    }
}

@Composable
private fun FilaPendiente(
    reporte: Reporte,
    alAprobar: () -> Unit,
    alRechazar: () -> Unit
) {
    val rutaFoto = remember(reporte.archivoLocal) {
        reporte.archivoLocal.split("|").firstOrNull { it.isNotBlank() && !esArchivoPdf(it) }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 84.dp, height = 84.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0B231C)),
            contentAlignment = Alignment.Center
        ) {
            val imagen = rutaFoto?.let { cargarImagenLocal(it) }
            if (imagen != null) {
                Image(
                    bitmap = imagen.asImageBitmap(),
                    contentDescription = "Foto del reporte",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text("📄", fontSize = 30.sp)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(reporte.identificadorDocumento, color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(reporte.tipoReporte, color = TextoGris, fontSize = 12.sp)
            if (reporte.area.isNotBlank()) {
                Text("📍 ${reporte.area}", color = TextoGris, fontSize = 11.sp)
            }
            Text("📅 ${reporte.fechaHora}", color = TextoGris, fontSize = 11.sp)
        }
        Spacer(Modifier.width(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = alAprobar,
                modifier = Modifier.height(36.dp).efectoPresion(),
                contentPadding = PaddingValues(horizontal = 10.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F7A3D))
            ) {
                Text("✔ Aprobar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Button(
                onClick = alRechazar,
                modifier = Modifier.height(36.dp).efectoPresion(),
                contentPadding = PaddingValues(horizontal = 10.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
            ) {
                Text("✖ Rechazar", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AccionRapida(icono: String, texto: String, modifier: Modifier, alPulsar: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .efectoPresion()
            .clip(forma)
            .background(Color(0xFF0B231C))
            .border(1.dp, BordeTarjeta, forma)
            .clickable { alPulsar() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icono, fontSize = 22.sp)
        Spacer(Modifier.height(4.dp))
        Text(texto, color = TextoClaro, fontSize = 12.sp)
    }
}

@Composable
private fun DialogoRechazo(
    reporte: Reporte,
    alConfirmar: (String) -> Unit,
    alCancelar: () -> Unit
) {
    var motivo by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = alCancelar,
        containerColor = Color(0xFF102B23),
        title = { Text("RECHAZAR REPORTE", color = OroAcento, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                Text("${reporte.identificadorDocumento} · ${reporte.tipoReporte}", color = TextoClaro, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it; error = false },
                    label = { Text("Motivo del rechazo") },
                    isError = error,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextoClaro,
                        unfocusedTextColor = TextoClaro,
                        focusedBorderColor = OroAcento,
                        unfocusedBorderColor = TextoGris,
                        focusedLabelColor = OroAcento,
                        unfocusedLabelColor = TextoGris
                    )
                )
                if (error) {
                    Text("Debe escribir el motivo del rechazo", color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (motivo.isBlank()) error = true else alConfirmar(motivo.trim()) },
                modifier = Modifier.efectoPresion(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
            ) { Text("RECHAZAR", color = Color.Black, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = alCancelar, modifier = Modifier.efectoPresion()) {
                Text("CANCELAR", color = TextoClaro)
            }
        }
    )
}

@Composable
private fun DatoPerfil(nombre: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text("$nombre:", color = TextoGris, fontSize = 14.sp, modifier = Modifier.width(130.dp))
        Text(valor, color = TextoClaro, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PanelOperador(
    nuevoReporte: () -> Unit,
    verReportes: () -> Unit,
    verHistorial: () -> Unit,
    verSincronizacion: () -> Unit,
    alSalir: () -> Unit
) {
    val app = LocalContext.current.applicationContext as Application
    val viewModel = remember { ReportesViewModel(app) }
    val reportes by viewModel.reportes.collectAsState()

    val cntEnCola = reportes.count { it.estado == "EN_COLA" || it.estado == "PENDIENTE" }
    val cntError = reportes.count { it.estado == "ERROR" || it.estado == "REQUIERE_CORRECCIÓN" }
    val cntBorrador = reportes.count { it.estado == "BORRADOR" }
    val cntSync = reportes.count { it.estado == "SINCRONIZADO" || it.estado == "APROBADO" }
    val recientes = reportes.take(3)

    var perfilAbierto by remember { mutableStateOf(false) }

    if (perfilAbierto) {
        DialogoPerfil(
            foto = { FotoOperador() },
            nombre = PERFIL_SIMULADO.nombre,
            cargo = PERFIL_SIMULADO.cargo,
            datos = listOf(
                "Edad" to PERFIL_SIMULADO.edad,
                "Cargo" to PERFIL_SIMULADO.cargo,
                "Trabajo" to PERFIL_SIMULADO.trabajo,
                "Supervisor a cargo" to PERFIL_SIMULADO.supervisor,
                "Fecha de ingreso" to PERFIL_SIMULADO.ingreso,
                "Tiempo trabajando" to PERFIL_SIMULADO.meses,
                "Suplente" to PERFIL_SIMULADO.suplente,
                "Vehículo a cargo" to PERFIL_SIMULADO.vehiculo
            ),
            alCerrarSesion = { perfilAbierto = false; alSalir() },
            alVolver = { perfilAbierto = false }
        )
    }

    PantallaConBarra(
        barra = {
            BarraInferior(
                notificaciones = cntError,
                alReportes = verReportes,
                alNotificaciones = verReportes,
                alPerfil = { perfilAbierto = true }
            )
        }
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.logo_vitairos),
                contentDescription = "Logo VITAIROS",
                modifier = Modifier.size(60.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("VITAIROS", color = TextoClaro, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text("INDUSTRIAL", color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 1.sp)
            }
            CampanaNotificaciones(cntError, verReportes)
        }

        Spacer(Modifier.height(16.dp))
        TarjetaClimaPanel()
        Spacer(Modifier.height(14.dp))

        TarjetaPanel(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF2C6FB8), Color(0xFF0D2A4A))))
                        .border(2.dp, VerdeAcento, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    FotoOperador()
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Bienvenido/a", color = TextoClaro, fontSize = 16.sp)
                    Text("Operador", color = VerdeAcento, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
                    Text("Gestión de reportes en terreno", color = TextoGris, fontSize = 12.sp)
                }
            }
        }

        val rechazados = reportes.filter { it.estado == "ERROR" || it.estado == "REQUIERE_CORRECCIÓN" }
        if (rechazados.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            AvisoRechazadosFijo(rechazados, verReportes)
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccesoPanel("📝", "Nuevo Reporte", "Registrar un reporte", VerdeAcento, Modifier.weight(1f), nuevoReporte)
            AccesoPanel("📋", "Reportes Guardados", "Ver, editar y corregir", AzulAcento, Modifier.weight(1f), verReportes)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccesoPanel("🔄", "Sincronización", "Enviar reportes en cola", OroAcento, Modifier.weight(1f), verSincronizacion)
            AccesoPanel("✅", "Historial", "Todos los reportes", VerdeAcento, Modifier.weight(1f), verHistorial)
        }

        Spacer(Modifier.height(12.dp))
        val enCola = reportes.filter { it.estado == "EN_COLA" || it.estado == "PENDIENTE" }
        TarjetaPanel(
            modifier = Modifier.fillMaxWidth(),
            acento = OroAcento,
            alPulsar = verSincronizacion,
            relleno = 14.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 4.dp)) {
                Text("📤", fontSize = 30.sp)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Reportes en cola ($cntEnCola)",
                            color = TextoClaro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        if (enCola.isEmpty()) {
                            Text("No hay reportes esperando envío", color = TextoGris, fontSize = 12.sp)
                        } else {
                            enCola.forEach { r ->
                                Text(
                                    "${r.identificadorDocumento} · ${r.tipoReporte}",
                                    color = TextoGris,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Flecha()
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        TarjetaPanel(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📊", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("Resumen de mis reportes", color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    CifraResumen("En cola", cntEnCola, OroAcento, Modifier.weight(1f), verSincronizacion)
                    Separador()
                    CifraResumen("Error / Correcc.", cntError, RojoAlerta, Modifier.weight(1f), verReportes)
                    Separador()
                    CifraResumen("Borrador", cntBorrador, TextoGris, Modifier.weight(1f), verReportes)
                    Separador()
                    CifraResumen("Sincronizado", cntSync, VerdeAcento, Modifier.weight(1f), verHistorial)
                }
            }
        }

        if (recientes.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(
                "ACTIVIDAD RECIENTE",
                color = TextoGris,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(10.dp))
            recientes.forEach { reporte ->
                FilaReciente(reporte)
                Spacer(Modifier.height(6.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        BotonVolver(alPulsar = alSalir, texto = "CERRAR SESIÓN")
    }
}

@Composable
private fun TarjetaPanel(
    modifier: Modifier = Modifier,
    acento: Color? = null,
    alPulsar: (() -> Unit)? = null,
    relleno: Dp = 16.dp,
    contenido: @Composable () -> Unit
) {
    val forma = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .then(if (alPulsar != null) Modifier.efectoPresion() else Modifier)
            .clip(forma)
            .background(Tarjeta)
            .border(1.dp, acento?.copy(alpha = 0.55f) ?: BordeTarjeta, forma)
            .then(if (alPulsar != null) Modifier.clickable { alPulsar() } else Modifier)
    ) {
        if (acento != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(acento)
            )
        }
        Box(modifier = Modifier.padding(relleno)) { contenido() }
    }
}

@Composable
private fun AvisoRechazadosFijo(rechazados: List<Reporte>, alCorregir: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "REPORTES RECHAZADOS (${rechazados.size})",
            color = TextoGris,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.height(10.dp))
        rechazados.forEach { r ->
            val forma = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .efectoPresion()
                    .clip(forma)
                    .background(Color(0xFFE53935))
                    .border(3.dp, Color(0xFFFFD700), forma)
                    .clickable { alCorregir() }
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.identificadorDocumento, color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(r.tipoReporte, color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("✕ ${nombreEstadoVisible(r.estado)}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("›", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (r.observacionSupervisor.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xE6000000))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("MOTIVO DEL RECHAZO", color = Color(0xFFFFD700), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 1.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(r.observacionSupervisor, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PantallaConBarra(
    barra: @Composable () -> Unit,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF081D16))
    ) {
        FondoLogoAnimado()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = contenido
            )
            barra()
        }
    }
}

@Composable
private fun BarraInferior(
    notificaciones: Int,
    alReportes: () -> Unit,
    alNotificaciones: () -> Unit,
    alPerfil: () -> Unit,
    fotoPerfil: @Composable () -> Unit = { FotoOperador() }
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xF20B231C))
            .border(1.dp, BordeTarjeta)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ItemBarra("🏠", "Inicio", seleccionado = true) { }
        ItemBarra("📋", "Reportes", alPulsar = alReportes)
        ItemBarra("🔔", "Notificaciones", contador = notificaciones, alPulsar = alNotificaciones)
        ItemBarra("FOTO", "Perfil", foto = fotoPerfil, alPulsar = alPerfil)
    }
}

@Composable
private fun ItemBarra(
    icono: String,
    etiqueta: String,
    seleccionado: Boolean = false,
    contador: Int = 0,
    foto: @Composable () -> Unit = { FotoOperador() },
    alPulsar: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { alPulsar() }
            .efectoPresion()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            if (icono == "FOTO") {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF1B3A5C)).border(1.5.dp, TextoGris, CircleShape)) { foto() }
            } else {
                Text(icono, fontSize = 22.sp)
            }
            if (contador > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = (-4).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE53935)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$contador", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            etiqueta,
            color = if (seleccionado) VerdeAcento else TextoGris,
            fontSize = 11.sp,
            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal
        )
        if (seleccionado) {
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(VerdeAcento)
            )
        }
    }
}

@Composable
private fun CampanaNotificaciones(cantidad: Int, alPulsar: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .clickable { alPulsar() }
            .efectoPresion(),
        contentAlignment = Alignment.Center
    ) {
        Text("🔔", fontSize = 30.sp)
        if (cantidad > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935)),
                contentAlignment = Alignment.Center
            ) {
                Text("$cantidad", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Flecha() {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(0x33FFFFFF)),
        contentAlignment = Alignment.Center
    ) {
        Text("›", color = TextoClaro, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TarjetaClimaPanel() {
    val clima = ClimaSesion.clima
    val (icono, descripcion) = descripcionClima(clima.codigo)

    var ahora by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = Date()
            delay(30_000)
        }
    }

    TarjetaPanel(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icono, fontSize = 44.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("${clima.temperatura.roundToInt()}°C", color = TextoClaro, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
                Text(descripcion, color = TextoGris, fontSize = 14.sp)
            }
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(48.dp)
                    .background(BordeTarjeta)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Hoy", color = TextoClaro, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(
                    SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault()).format(ahora),
                    color = TextoGris,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun AccesoPanel(
    icono: String,
    titulo: String,
    subtitulo: String,
    acento: Color,
    modifier: Modifier = Modifier,
    alPulsar: () -> Unit
) {
    TarjetaPanel(
        modifier = modifier.height(140.dp),
        acento = acento,
        alPulsar = alPulsar,
        relleno = 14.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(start = 4.dp)) {
            Text(icono, fontSize = 30.sp)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(titulo, color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(subtitulo, color = TextoGris, fontSize = 12.sp, lineHeight = 15.sp)
                }
                Flecha()
            }
        }
    }
}

@Composable
private fun CifraResumen(etiqueta: String, valor: Int, color: Color, modifier: Modifier, alPulsar: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { alPulsar() }
            .efectoPresion()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$valor", color = if (valor > 0) color else TextoGris, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
        Text(etiqueta, color = TextoGris, fontSize = 10.sp, lineHeight = 12.sp)
    }
}

@Composable
private fun Separador() {
    Box(
        modifier = Modifier
            .padding(vertical = 6.dp)
            .width(1.dp)
            .height(40.dp)
            .background(BordeTarjeta)
    )
}

@Composable
private fun FilaReciente(reporte: Reporte) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Tarjeta),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(reporte.identificadorDocumento, color = TextoClaro, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(reporte.tipoReporte, color = TextoGris, fontSize = 12.sp)
            }
            Text(
                "● ${nombreEstadoVisible(reporte.estado)}",
                color = colorDeEstado(reporte.estado),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun FotoOperador() {
    Image(
        painter = painterResource(R.drawable.foto_operador),
        contentDescription = "Foto del operador",
        modifier = Modifier.fillMaxSize().clip(CircleShape),
        contentScale = ContentScale.Crop
    )
}
