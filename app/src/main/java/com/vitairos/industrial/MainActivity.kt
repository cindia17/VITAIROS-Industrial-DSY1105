
package com.vitairos.industrial

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import com.vitairos.industrial.ui.theme.VITAIROSIndustrialTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val TIPOS_REPORTE = listOf(
    "Reporte de turno",
    "Orden de mantención",
    "Inspección de equipo",
    "Incidente o hallazgo",
    "Checklist pre-uso"
)

private val TIPOS_CON_EQUIPO = setOf(
    "Orden de mantención",
    "Inspección de equipo",
    "Checklist pre-uso"
)

private val PROCESOS = listOf(
    "Chancado primario",
    "Molienda SAG",
    "Flotación",
    "Transporte de mineral",
    "Mantención planta",
    "Subestación eléctrica"
)

private val AREAS = listOf(
    "Planta concentradora",
    "Mina rajo",
    "Taller de mantención",
    "Subestación eléctrica"
)

private val TURNOS = listOf("Turno A – Día", "Turno B – Noche", "Turno C – Relevo")

private val SEVERIDADES = listOf("Baja", "Media", "Alta")

private val VerdeNoche = Color(0xFF081D16)
private val VerdeProfundo = Color(0xFF102B23)
private val VerdeMineral = Color(0xFF1B342D)
private val Hueso = Color(0xFFFBF7F1)
private val Niebla = Color(0xFFE8EFE9)
private val Cobre = Color(0xFFDD7A52)
private val Oro = Color(0xFFD9B46C)
private val Acero = Color(0xFFAAB6B7)

private val VerdeOscuro = VerdeNoche
private val VerdeBoton = Color(0xFF00A859)
private val Blanco = Hueso

fun colorDeEstado(estado: String): Color = when (estado) {
    "APROBADO"                 -> Color(0xFF69F0AE)
    "SINCRONIZADO"             -> Color(0xFF64B5F6)
    "EN_COLA", "PENDIENTE"     -> Color(0xFFD9B46C)
    "ENVIANDO"                 -> Color(0xFF64B5F6)
    "BORRADOR"                 -> Color(0xFFAAB6B7)
    "ERROR", "RECHAZADO",
    "REQUIERE_CORRECCIÓN"      -> RojoAlerta
    else                       -> Color(0xFFAAB6B7)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            VITAIROSIndustrialTheme {
                AplicacionVitairos()
            }
        }
    }
}

@Composable
fun AplicacionVitairos() {

    var pantalla by rememberSaveable {
        mutableStateOf("carga")
    }

    var reporteSeleccionado by rememberSaveable {
        mutableIntStateOf(0)
    }

    var pantallaAnterior by rememberSaveable {
        mutableStateOf("reportes_guardados")
    }

    when (pantalla) {

        "carga" -> PantallaCarga(
            alTerminar = {
                pantalla = "bienvenida"
            }
        )

        "bienvenida" -> PantallaBienvenida(
            entrarOperador = {
                pantalla = "login_operador"
            },
            entrarSupervisor = {
                pantalla = "login_supervisor"
            }
        )

        "login_operador" -> PantallaAcceso(
            tipoUsuario = "OPERADOR",
            alVolver = {
                pantalla = "bienvenida"
            },
            alEntrar = {
                pantalla = "panel_operador"
            }
        )

        "login_supervisor" -> PantallaAcceso(
            tipoUsuario = "SUPERVISOR",
            alVolver = {
                pantalla = "bienvenida"
            },
            alEntrar = {
                pantalla = "panel_supervisor"
            }
        )

        "panel_operador" -> PanelOperador(
            nuevoReporte = {
                pantalla = "nuevo_reporte"
            },
            verReportes = {
                pantalla = "reportes_guardados"
            },
            verHistorial = {
                pantalla = "historial_reportes"
            },
            verSincronizacion = {
                pantalla = "sincronizacion"
            },
            alSalir = {
                pantalla = "bienvenida"
            }
        )

        "nuevo_reporte" -> PantallaNuevoReporte(
            alVolver = {
                pantalla = "panel_operador"
            }
        )

        "reportes_guardados" -> PantallaReportesGuardados(
            alAbrirReporte = { id ->
                reporteSeleccionado = id
                pantallaAnterior = "reportes_guardados"
                pantalla = "detalle_reporte"
            },
            alVolver = {
                pantalla = "panel_operador"
            }
        )

        "sincronizacion" -> PantallaSincronizacion(
            alVolver = {
                pantalla = "panel_operador"
            }
        )

        "historial_reportes" -> PantallaHistorialReportes(
            alVolver = {
                pantalla = "panel_operador"
            },
            alAbrirReporte = { id ->
                reporteSeleccionado = id
                pantallaAnterior = "historial_reportes"
                pantalla = "detalle_reporte"
            }
        )

        "detalle_reporte" -> PantallaDetalleReporte(
            idReporte = reporteSeleccionado,
            alVolver = { pantalla = pantallaAnterior },
            alEditar = { pantalla = "editar_reporte" }
        )

        "editar_reporte" -> PantallaEditarReporte(
            idReporte = reporteSeleccionado,
            alVolver = { pantalla = "detalle_reporte" },
            alGuardar = { pantalla = "panel_operador" }
        )

        "panel_supervisor" -> PanelSupervisor(
            consultarReportes = {
                pantalla = "revision_supervisor"
            },
            alSalir = {
                pantalla = "bienvenida"
            }
        )

        "revision_supervisor" -> PantallaRevisionSupervisor(
            alVolver = {
                pantalla = "panel_supervisor"
            }
        )
    }
}

@Composable
fun LogoVitairos() {

    Image(
        painter = painterResource(
            id = R.drawable.logo_vitairos
        ),
        contentDescription = "Logo VITAIROS",
        modifier = Modifier
            .fillMaxWidth()
            .height(135.dp),
        contentScale = ContentScale.Fit
    )
}

@Composable
fun PantallaBienvenida(
    entrarOperador: () -> Unit,
    entrarSupervisor: () -> Unit
) {

    ColumnaPantalla {

        Spacer(Modifier.height(45.dp))
        LogoVitairos()
        Spacer(Modifier.height(25.dp))

        Titulo("VITAIROS INDUSTRIAL")
        Spacer(Modifier.height(12.dp))
        TextoSecundario("Gestión de reportes industriales")
        Spacer(Modifier.height(40.dp))

        Titulo("SELECCIONE SU ACCESO")
        Spacer(Modifier.height(25.dp))

        BotonVerde("INGRESAR COMO OPERADOR") {
            entrarOperador()
        }

        Spacer(Modifier.height(18.dp))

        BotonVerde("INGRESAR COMO SUPERVISOR") {
            entrarSupervisor()
        }
    }
}

@Composable
fun PantallaAcceso(
    tipoUsuario: String,
    alVolver: () -> Unit,
    alEntrar: () -> Unit
) {

    var usuario by rememberSaveable(tipoUsuario) {
        mutableStateOf("")
    }

    var contrasena by remember(tipoUsuario) {
        mutableStateOf("")
    }

    var error by rememberSaveable(tipoUsuario) {
        mutableStateOf("")
    }

    ColumnaPantalla {

        Spacer(Modifier.height(30.dp))
        LogoVitairos()
        Spacer(Modifier.height(20.dp))
        Titulo("ACCESO $tipoUsuario")
        Spacer(Modifier.height(30.dp))

        CampoTexto(
            valor = usuario,
            alCambiar = {
                usuario = it
                error = ""
            },
            etiqueta = "Usuario"
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = contrasena,
            onValueChange = {
                contrasena = it
                error = ""
            },
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = coloresCampos()
        )

        if (error.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            TextoError(error)
        }

        Spacer(Modifier.height(30.dp))

        BotonVerde("INICIAR SESIÓN") {

            val correcto =
                if (tipoUsuario == "OPERADOR") {
                    "operador"
                } else {
                    "supervisor"
                }

            if (
                usuario.trim() == correcto &&
                contrasena == "1234"
            ) {
                alEntrar()
            } else {
                error = "Usuario o contraseña incorrectos"
            }
        }

        Spacer(Modifier.height(20.dp))
        BotonVolver(alVolver)
    }
}

@Composable
fun AlertaCorreccion(
    atencion: List<Reporte>,
    alCorregir: () -> Unit
) {

    val transicion = rememberInfiniteTransition(label = "alerta")

    val fondo by transicion.animateColor(
        initialValue = Color(0xFFFF1744),
        targetValue = Color(0xFFB00020),
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "fondoAlerta"
    )
    val borde by transicion.animateColor(
        initialValue = Color(0xFFFFEB3B),
        targetValue = Color.White,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "bordeAlerta"
    )
    val latido by transicion.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "latidoAlerta"
    )

    val sombra = Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = latido
                scaleY = latido
            }
            .border(3.dp, borde, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = fondo),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "⚠ ATENCIÓN ⚠",
                color = Color(0xFFFFEB3B),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                style = LocalTextStyle.current.copy(shadow = sombra)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${atencion.size} reporte(s) deben corregirse YA",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(shadow = sombra)
            )
            Spacer(Modifier.height(8.dp))
            atencion.take(3).forEach { r ->
                Text(
                    "• ${r.identificadorDocumento} — " +
                        if (r.estado == "REQUIERE_CORRECCIÓN") "RECHAZADO" else r.estado,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    style = LocalTextStyle.current.copy(shadow = sombra)
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = alCorregir,
                modifier = Modifier.fillMaxWidth().height(50.dp).efectoPresion(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEB3B))
            ) {
                Text(
                    "CORREGIR AHORA",
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun PantallaNuevoReporte(
    alVolver: () -> Unit
) {

    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    val baseDatos = remember(contexto) {
        VitairosDatabase.obtenerBaseDatos(contexto)
    }

    var identificador by rememberSaveable {
        val f = SimpleDateFormat("yyMMdd", Locale.getDefault()).format(Date())
        mutableStateOf("VIA-$f-${(1000..9999).random()}")
    }
    var tipoReporte by rememberSaveable { mutableStateOf("") }
    var proceso by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var equipo by rememberSaveable { mutableStateOf("") }
    var turno by rememberSaveable { mutableStateOf("") }
    var severidad by rememberSaveable { mutableStateOf("") }
    var ubicacion by rememberSaveable { mutableStateOf("") }
    var observaciones by rememberSaveable { mutableStateOf("") }
    var adjuntosUri by rememberSaveable { mutableStateOf("") }
    val adjuntosBitmaps = remember { mutableStateListOf<Bitmap>() }
    val adjuntosUriList = if (adjuntosUri.isBlank()) emptyList<Pair<String, String>>()
                         else adjuntosUri.split("|").map {
                             val p = it.split("::", limit = 2)
                             Pair(p[0], if (p.size > 1) p[1] else "Archivo")
                         }
    val totalAdjuntos = adjuntosBitmaps.size + adjuntosUriList.size
    val puedaAgregar = totalAdjuntos < 5
    var mensaje by rememberSaveable { mutableStateOf("") }
    var guardando by remember { mutableStateOf(false) }

    var errorEquipo by remember { mutableStateOf<String?>(null) }

    val necesitaEquipo = tipoReporte in TIPOS_CON_EQUIPO
    val esIncidente = tipoReporte == "Incidente o hallazgo"

    var ahora by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = Date()
            kotlinx.coroutines.delay(1000)
        }
    }

    val abrirCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { foto: Bitmap? ->
        if (foto != null && puedaAgregar) {
            adjuntosBitmaps.add(if (esEmulador()) fotoSimulada(contexto) else foto)
            mensaje = ""
        } else if (foto != null) {
            mensaje = "Máximo 5 adjuntos por reporte"
        } else {
            mensaje = "No se capturó ninguna fotografía"
        }
    }

    val solicitarPermisoCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            abrirCamara.launch(null)
        } else {
            mensaje = "Permiso de cámara denegado. Actívelo en Ajustes del celular."
        }
    }

    val seleccionarImagen = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val mb = obtenerTamanoMb(contexto, uri)
            when {
                mb > 10 -> mensaje = "La imagen supera el límite de 10 MB (${mb} MB)"
                !puedaAgregar -> mensaje = "Máximo 5 adjuntos por reporte"
                else -> {
                    val sep = if (adjuntosUri.isBlank()) "" else "|"
                    adjuntosUri += "${sep}${uri}::Imagen"
                    mensaje = ""
                }
            }
        }
    }

    val seleccionarPdf = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val mb = obtenerTamanoMb(contexto, uri)
            when {
                mb > 10 -> mensaje = "El PDF supera el límite de 10 MB (${mb} MB)"
                !puedaAgregar -> mensaje = "Máximo 5 adjuntos por reporte"
                else -> {
                    val sep = if (adjuntosUri.isBlank()) "" else "|"
                    adjuntosUri += "${sep}${uri}::PDF"
                    mensaje = ""
                }
            }
        }
    }

    ColumnaPantalla {

        Titulo("NUEVO REPORTE")
        Spacer(Modifier.height(10.dp))
        TextoSecundario("Registro de reporte operacional")
        Spacer(Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth().border(2.dp, Oro, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = VerdeProfundo),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "📅 " + SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(ahora),
                    color = Oro,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Text(
                    "🕒 " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(ahora),
                    color = Oro,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        CampoTexto(
            identificador,
            { identificador = it },
            "ID del reporte (ej: VIA-261019-0001)"
        )

        Spacer(Modifier.height(14.dp))

        DropdownSelector(
            valor = tipoReporte,
            opciones = TIPOS_REPORTE,
            etiqueta = "Tipo de reporte",
            alSeleccionar = { tipoReporte = it }
        )

        Spacer(Modifier.height(14.dp))

        DropdownSelector(
            valor = area,
            opciones = AREAS,
            etiqueta = "Área / Faena",
            alSeleccionar = { area = it }
        )

        Spacer(Modifier.height(14.dp))

        DropdownSelector(
            valor = proceso,
            opciones = PROCESOS,
            etiqueta = "Proceso asociado",
            alSeleccionar = { proceso = it }
        )

        Spacer(Modifier.height(14.dp))

        DropdownSelector(
            valor = turno,
            opciones = TURNOS,
            etiqueta = "Turno",
            alSeleccionar = { turno = it }
        )

        Spacer(Modifier.height(14.dp))
        CampoTexto(
            equipo,
            {
                equipo = it
                errorEquipo = if (it.trim().length < 3 && it.isNotEmpty())
                    "Mínimo 3 caracteres" else null
            },
            "Equipo / TAG (ej: CV-104)",
            error = errorEquipo
        )

        AnimatedVisibility(visible = esIncidente) {
            Column {
                Spacer(Modifier.height(14.dp))
                DropdownSelector(
                    valor = severidad,
                    opciones = SEVERIDADES,
                    etiqueta = "Severidad del incidente",
                    alSeleccionar = { severidad = it }
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        SelectorUbicacion(
            ubicacion = ubicacion,
            alObtenerUbicacion = { ubicacion = it }
        )

        Spacer(Modifier.height(14.dp))

        Text("Usuario: OPERADOR", color = Blanco)

        Spacer(Modifier.height(20.dp))

        CampoTexto(
            observaciones,
            { observaciones = it },
            "Observaciones (máx. 500 caracteres)",
            false,
            maxCaracteres = 500
        )

        Spacer(Modifier.height(25.dp))
        Titulo("DOCUMENTO O EVIDENCIA  ($totalAdjuntos/5)")
        Spacer(Modifier.height(8.dp))
        TextoSecundario("Podés agregar hasta 5 archivos (fotos, imágenes o PDFs)")
        Spacer(Modifier.height(15.dp))

        if (puedaAgregar) {
            BotonVerde("TOMAR FOTOGRAFÍA") {
                val tienePermiso = ContextCompat.checkSelfPermission(
                    contexto, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (tienePermiso) {
                    abrirCamara.launch(null)
                } else {
                    solicitarPermisoCamara.launch(Manifest.permission.CAMERA)
                }
            }
            Spacer(Modifier.height(12.dp))
            BotonVerde("SELECCIONAR IMAGEN") { seleccionarImagen.launch("image/*") }
            Spacer(Modifier.height(12.dp))
            BotonVerde("SELECCIONAR PDF") { seleccionarPdf.launch("application/pdf") }
        } else {
            TextoSecundario("Límite de 5 adjuntos alcanzado")
        }

        Spacer(Modifier.height(20.dp))

        adjuntosBitmaps.forEachIndexed { i, bmp ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(12.dp))
                Text("Foto ${i + 1}", color = Hueso, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { adjuntosBitmaps.removeAt(i) },
                    modifier = Modifier.efectoPresion(0.8f)
                ) {
                    Text("✕", color = Cobre, fontWeight = FontWeight.Bold)
                }
            }
        }

        adjuntosUriList.forEachIndexed { i, (uri, label) ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(Color(0xFF102B23), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (label == "PDF") "📄" else "🖼️", fontSize = 22.sp)
                Spacer(Modifier.width(10.dp))
                Text(label, color = Hueso, modifier = Modifier.weight(1f), fontSize = 14.sp)
                IconButton(
                    onClick = {
                        val lista = adjuntosUri.split("|").toMutableList()
                        lista.removeAt(i)
                        adjuntosUri = lista.joinToString("|")
                    },
                    modifier = Modifier.efectoPresion(0.8f)
                ) {
                    Text("✕", color = Cobre, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        if (totalAdjuntos == 0) {
            TextoSecundario("No se ha seleccionado ningún archivo")
        }

        Spacer(Modifier.height(25.dp))

        Button(
            onClick = {

                val faltaCampo = identificador.isBlank() ||
                        tipoReporte.isBlank() ||
                        area.isBlank() ||
                        proceso.isBlank()

                val faltaEquipo = necesitaEquipo && equipo.isBlank()
                val faltaSeveridad = esIncidente && severidad.isBlank()

                when {
                    faltaCampo ->
                        mensaje = "Complete identificador, tipo, área y proceso"

                    faltaEquipo ->
                        mensaje = "Ingrese el equipo o TAG"

                    faltaSeveridad ->
                        mensaje = "Seleccione la severidad del incidente"

                    totalAdjuntos == 0 ->
                        mensaje = "Debe adjuntar al menos una fotografía, imagen o PDF"

                    !guardando -> {
                        guardando = true
                        mensaje = "Guardando reporte..."

                        val idDocumento = identificador.trim()
                        val tipo = tipoReporte.trim()
                        val areaTrim = area.trim()
                        val proc = proceso.trim()
                        val turnTrim = turno.trim()
                        val eq = equipo.trim()
                        val sev = severidad.trim()
                        val ubic = ubicacion.trim()
                        val obs = observaciones.trim()
                        val fechaHora = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                        val bitmapsActuales = adjuntosBitmaps.toList()
                        val uriListActual = adjuntosUriList.toList()

                        alcance.launch {

                            val archivosGuardados = mutableListOf<File>()

                            try {
                                withContext(Dispatchers.IO) {

                                    for (bmp in bitmapsActuales) {
                                        archivosGuardados.add(
                                            guardarArchivoLocal(contexto, bmp, "", "Foto")
                                        )
                                    }
                                    for ((uri, label) in uriListActual) {
                                        archivosGuardados.add(
                                            guardarArchivoLocal(contexto, null, uri, label)
                                        )
                                    }

                                    val rutasUnidas = archivosGuardados
                                        .joinToString("|") { it.absolutePath }

                                    val reporte = Reporte(
                                        identificadorDocumento = idDocumento,
                                        tipoReporte = tipo,
                                        version = "v1",
                                        proceso = proc,
                                        fechaHora = fechaHora,
                                        usuario = "OPERADOR",
                                        observaciones = obs,
                                        archivoLocal = rutasUnidas,
                                        estado = "EN_COLA",
                                        observacionSupervisor = "",
                                        area = areaTrim,
                                        equipo = eq,
                                        turno = turnTrim,
                                        severidad = sev,
                                        ubicacion = ubic
                                    )

                                    baseDatos.reporteDao().guardarReporte(reporte)
                                }

                                Toast.makeText(
                                    contexto,
                                    "Reporte guardado exitosamente",
                                    Toast.LENGTH_LONG
                                ).show()
                                alVolver()

                            } catch (e: Exception) {
                                withContext(Dispatchers.IO) {
                                    archivosGuardados.forEach { it.delete() }
                                }
                                mensaje = "No se pudo guardar: " +
                                        (e.localizedMessage ?: "Error desconocido")
                            } finally {
                                guardando = false
                            }
                        }
                    }
                }
            },
            enabled = !guardando,
            modifier = Modifier.fillMaxWidth().height(55.dp).efectoPresion(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VerdeBoton)
        ) {
            Text(
                text = if (guardando) "GUARDANDO..." else "GUARDAR REPORTE",
                color = Blanco,
                fontWeight = FontWeight.Bold
            )
        }

        if (mensaje.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            TextoSecundario(mensaje)
        }

        Spacer(Modifier.height(25.dp))
        BotonVolver(alVolver)
    }
}

@Composable
fun PantallaReportesGuardados(
    alAbrirReporte: (Int) -> Unit,
    alVolver: () -> Unit
) {

    val app = LocalContext.current.applicationContext as Application
    val viewModel = remember { ReportesViewModel(app) }
    val reportes by viewModel.reportes.collectAsState()

    var reporteAEliminar by remember { mutableStateOf<Reporte?>(null) }

    reporteAEliminar?.let { reporte ->
        AlertDialog(
            onDismissRequest = { reporteAEliminar = null },
            title = { Text("Eliminar reporte", color = Color(0xFFFBF7F1)) },
            text = {
                Text(
                    "¿Eliminar el reporte N.º ${reporte.id} (${reporte.tipoReporte})? Esta acción no se puede deshacer.",
                    color = Color(0xFFAAB6B7)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminar(reporte)
                        reporteAEliminar = null
                    },
                    modifier = Modifier.efectoPresion(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F),
                        contentColor = Color.Black
                    )
                ) {
                    Text("ELIMINAR", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { reporteAEliminar = null },
                    modifier = Modifier.efectoPresion()
                ) {
                    Text("CANCELAR", color = Color(0xFFAAB6B7))
                }
            },
            containerColor = Color(0xFF102B23)
        )
    }

    ColumnaPantalla {

        Titulo("REPORTES GUARDADOS")
        Spacer(Modifier.height(12.dp))
        TextoSecundario("Reportes almacenados en este celular")
        Spacer(Modifier.height(25.dp))

        if (reportes.isEmpty()) {

            TextoSecundario("Todavía no hay reportes guardados")

        } else {

            Text(
                text = "Total de reportes: ${reportes.size}",
                color = Blanco,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(20.dp))

            reportes.sortedByDescending { necesitaCorreccion(it.estado) }.forEach { reporte ->

                val corregir = necesitaCorreccion(reporte.estado)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (corregir) Modifier.border(3.dp, colorParpadeoBorde(), RoundedCornerShape(12.dp))
                            else Modifier
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (corregir) Color(0xFF5C0A12) else Color(0xFF12392D)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {

                        Text(
                            "REPORTE N.º ${reporte.id}",
                            color = Blanco,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )

                        Spacer(Modifier.height(10.dp))

                        TextoDato(
                            "Documento",
                            reporte.identificadorDocumento
                        )

                        TextoDato("Tipo", reporte.tipoReporte)
                        TextoDato("Proceso", reporte.proceso)
                        TextoDato("Fecha", reporte.fechaHora)
                        TextoDato("Estado", nombreEstadoVisible(reporte.estado))

                        if (
                            reporte.observacionSupervisor.isNotBlank()
                        ) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Observación: ${reporte.observacionSupervisor}",
                                color = Color(0xFFFFB4AB),
                                fontSize = 13.sp
                            )
                        }

                        if (reporte.ubicacion.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "📍 ${reporte.ubicacion}",
                                color = Color(0xFFAAB6B7),
                                fontSize = 12.sp
                            )
                        }

                        Spacer(Modifier.height(15.dp))

                        if (necesitaCorreccion(reporte.estado)) {
                            AvisoCorreccion(reporte.estado)
                        } else {
                            Text(
                                text = "● ${nombreEstadoVisible(reporte.estado)}",
                                color = colorDeEstado(reporte.estado),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { alAbrirReporte(reporte.id) },
                                modifier = Modifier.weight(1f).height(48.dp).efectoPresion(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (corregir) AmarilloAlerta else Color(0xFF00A859)
                                )
                            ) {
                                Text(
                                    if (corregir) "CORREGIR" else "VER",
                                    color = if (corregir) Color.Black else Blanco,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            if (reporte.estado == "ERROR") {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.actualizar(reporte.copy(estado = "EN_COLA"))
                                    },
                                    modifier = Modifier.height(48.dp).efectoPresion(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFFD9B46C)
                                    )
                                ) {
                                    Text("REINTENTAR", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            if (reporte.estado in listOf(
                                    "BORRADOR", "EN_COLA", "PENDIENTE", "REQUIERE_CORRECCIÓN", "ERROR"
                                )
                            ) {
                                Button(
                                    onClick = { reporteAEliminar = reporte },
                                    modifier = Modifier.height(48.dp).efectoPresion(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD32F2F),
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text("ELIMINAR", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(15.dp))
            }
        }

        Spacer(Modifier.height(25.dp))
        BotonVolver(alVolver)
    }
}

@Composable
fun PantallaEditarReporte(
    idReporte: Int,
    alVolver: () -> Unit,
    alGuardar: () -> Unit
) {

    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    val baseDatos = remember(contexto) {
        VitairosDatabase.obtenerBaseDatos(contexto)
    }

    var reporteOriginal by remember(idReporte) {
        mutableStateOf<Reporte?>(null)
    }

    var cargando by remember(idReporte) {
        mutableStateOf(true)
    }

    var identificador by remember(idReporte) { mutableStateOf("") }
    var tipoReporte by remember(idReporte) { mutableStateOf("") }
    var proceso by remember(idReporte) { mutableStateOf("") }
    var area by remember(idReporte) { mutableStateOf("") }
    var equipo by remember(idReporte) { mutableStateOf("") }
    var turno by remember(idReporte) { mutableStateOf("") }
    var severidad by remember(idReporte) { mutableStateOf("") }
    var observaciones by remember(idReporte) { mutableStateOf("") }
    var mensaje by remember(idReporte) { mutableStateOf("") }

    var guardando by remember {
        mutableStateOf(false)
    }

    val adjuntosExistentes = remember(idReporte) { mutableStateListOf<String>() }
    val nuevasFotos = remember(idReporte) { mutableStateListOf<Bitmap>() }
    val nuevosArchivos = remember(idReporte) { mutableStateListOf<Pair<String, String>>() }
    val totalAdjuntos = adjuntosExistentes.size + nuevasFotos.size + nuevosArchivos.size
    val puedaAgregar = totalAdjuntos < 5

    val abrirCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { foto: Bitmap? ->
        when {
            foto == null -> mensaje = "No se capturó ninguna fotografía"
            !puedaAgregar -> mensaje = "Máximo 5 adjuntos por reporte"
            else -> { nuevasFotos.add(if (esEmulador()) fotoSimulada(contexto) else foto); mensaje = "" }
        }
    }

    val solicitarPermisoCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) abrirCamara.launch(null)
        else mensaje = "Permiso de cámara denegado. Actívelo en Ajustes del celular."
    }

    val seleccionarImagen = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val mb = obtenerTamanoMb(contexto, uri)
            when {
                mb > 10 -> mensaje = "La imagen supera el límite de 10 MB (${mb} MB)"
                !puedaAgregar -> mensaje = "Máximo 5 adjuntos por reporte"
                else -> { nuevosArchivos.add(uri.toString() to "Imagen"); mensaje = "" }
            }
        }
    }

    val seleccionarPdf = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val mb = obtenerTamanoMb(contexto, uri)
            when {
                mb > 10 -> mensaje = "El PDF supera el límite de 10 MB (${mb} MB)"
                !puedaAgregar -> mensaje = "Máximo 5 adjuntos por reporte"
                else -> { nuevosArchivos.add(uri.toString() to "PDF"); mensaje = "" }
            }
        }
    }

    LaunchedEffect(idReporte) {

        cargando = true

        val encontrado = withContext(Dispatchers.IO) {
            baseDatos.reporteDao().buscarReporte(idReporte)
        }

        reporteOriginal = encontrado

        if (encontrado != null) {
            identificador = encontrado.identificadorDocumento
            tipoReporte = encontrado.tipoReporte
            proceso = encontrado.proceso
            area = encontrado.area
            equipo = encontrado.equipo
            turno = encontrado.turno
            severidad = encontrado.severidad
            observaciones = encontrado.observaciones
            adjuntosExistentes.clear()
            adjuntosExistentes.addAll(encontrado.archivoLocal.split("|").filter { it.isNotBlank() })
        }

        cargando = false
    }

    ColumnaPantalla(logoRojo = reporteOriginal?.let { necesitaCorreccion(it.estado) } == true) {

        Titulo("VER Y CORREGIR REPORTE")
        Spacer(Modifier.height(15.dp))

        if (cargando) {

            CircularProgressIndicator(
                color = VerdeBoton
            )

        } else if (reporteOriginal == null) {

            TextoError("No se encontró el reporte")

        } else {

            val reporte = reporteOriginal!!

            TextoSecundario("REPORTE N.º ${reporte.id}")

            Spacer(Modifier.height(20.dp))

            TextoDato("Fecha", reporte.fechaHora)
            TextoDato("Usuario", reporte.usuario)
            TextoDato("Estado", nombreEstadoVisible(reporte.estado))

            if (reporte.estado == "RECHAZADO" || reporte.estado == "REQUIERE_CORRECCIÓN") {

                Spacer(Modifier.height(20.dp))

                AvisoCorreccion(
                    estado = reporte.estado,
                    motivo = reporte.observacionSupervisor.ifBlank {
                        "El supervisor no registró un motivo."
                    }
                )
            }

            val necesitaEquipoEditar = tipoReporte in TIPOS_CON_EQUIPO
            val esIncidenteEditar = tipoReporte == "Incidente o hallazgo"

            Spacer(Modifier.height(20.dp))

            CampoTexto(
                identificador,
                { identificador = it },
                "Identificador del documento"
            )

            Spacer(Modifier.height(14.dp))

            DropdownSelector(
                valor = tipoReporte,
                opciones = TIPOS_REPORTE,
                etiqueta = "Tipo de reporte",
                alSeleccionar = {
                    tipoReporte = it
                    if (it !in TIPOS_CON_EQUIPO) equipo = ""
                }
            )

            Spacer(Modifier.height(14.dp))

            DropdownSelector(
                valor = area,
                opciones = AREAS,
                etiqueta = "Área / Faena",
                alSeleccionar = { area = it }
            )

            Spacer(Modifier.height(14.dp))

            DropdownSelector(
                valor = proceso,
                opciones = PROCESOS,
                etiqueta = "Proceso asociado",
                alSeleccionar = { proceso = it }
            )

            Spacer(Modifier.height(14.dp))

            DropdownSelector(
                valor = turno,
                opciones = TURNOS,
                etiqueta = "Turno",
                alSeleccionar = { turno = it }
            )

            Spacer(Modifier.height(14.dp))
            CampoTexto(
                equipo,
                { equipo = it },
                "Equipo / TAG (ej: CV-104)"
            )

            AnimatedVisibility(visible = esIncidenteEditar) {
                Column {
                    Spacer(Modifier.height(14.dp))
                    DropdownSelector(
                        valor = severidad,
                        opciones = SEVERIDADES,
                        etiqueta = "Severidad del incidente",
                        alSeleccionar = { severidad = it }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            CampoTexto(
                observaciones,
                { observaciones = it },
                "Observaciones",
                false
            )

            Spacer(Modifier.height(25.dp))

            val esEditable = reporte.estado in listOf(
                "BORRADOR", "EN_COLA", "PENDIENTE", "RECHAZADO", "REQUIERE_CORRECCIÓN"
            )

            Titulo("ARCHIVOS ADJUNTOS ($totalAdjuntos/5)")
            Spacer(Modifier.height(10.dp))

            adjuntosExistentes.toList().forEachIndexed { idx, ruta ->
                val esPdf = remember(ruta) { esArchivoPdf(ruta) }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(Color(0xFF102B23), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (esPdf) "📄" else "🖼️", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (esPdf) "PDF ${idx + 1}" else "Imagen ${idx + 1}",
                        color = Hueso, fontSize = 13.sp, modifier = Modifier.weight(1f)
                    )
                    if (esEditable) {
                        IconButton(
                            onClick = { adjuntosExistentes.remove(ruta) },
                            modifier = Modifier.efectoPresion(0.8f)
                        ) {
                            Text("✕", color = Cobre, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (!esPdf) {
                    val imagen = cargarImagenLocal(ruta)
                    if (imagen != null) {
                        Spacer(Modifier.height(8.dp))
                        Image(
                            bitmap = imagen.asImageBitmap(),
                            contentDescription = "Imagen del reporte",
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            nuevasFotos.toList().forEachIndexed { i, bmp ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Foto nueva ${i + 1}", color = Hueso, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { nuevasFotos.remove(bmp) },
                        modifier = Modifier.efectoPresion(0.8f)
                    ) {
                        Text("✕", color = Cobre, fontWeight = FontWeight.Bold)
                    }
                }
            }

            nuevosArchivos.toList().forEach { archivo ->
                val (uri, etiqueta) = archivo
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(Color(0xFF102B23), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (etiqueta == "PDF") "📄" else "🖼️", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("$etiqueta nueva", color = Hueso, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { nuevosArchivos.remove(archivo) },
                        modifier = Modifier.efectoPresion(0.8f)
                    ) {
                        Text("✕", color = Cobre, fontWeight = FontWeight.Bold)
                    }
                }
                if (etiqueta != "PDF") {
                    val imagen = cargarImagenSeleccionada(uri)
                    if (imagen != null) {
                        Spacer(Modifier.height(8.dp))
                        Image(
                            bitmap = imagen.asImageBitmap(),
                            contentDescription = "Imagen nueva",
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            if (esEditable) {
                Spacer(Modifier.height(12.dp))
                if (puedaAgregar) {
                    BotonVerde("TOMAR FOTOGRAFÍA") {
                        val tienePermiso = ContextCompat.checkSelfPermission(
                            contexto, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (tienePermiso) abrirCamara.launch(null)
                        else solicitarPermisoCamara.launch(Manifest.permission.CAMERA)
                    }
                    Spacer(Modifier.height(12.dp))
                    BotonVerde("SELECCIONAR IMAGEN") { seleccionarImagen.launch("image/*") }
                    Spacer(Modifier.height(12.dp))
                    BotonVerde("SELECCIONAR PDF") { seleccionarPdf.launch("application/pdf") }
                } else {
                    TextoSecundario("Límite de 5 adjuntos alcanzado")
                }
            }

            Spacer(Modifier.height(25.dp))

            if (
                reporte.estado in listOf(
                    "BORRADOR", "EN_COLA", "PENDIENTE",
                    "RECHAZADO", "REQUIERE_CORRECCIÓN"
                )
            ) {

                val textoBoton = when (reporte.estado) {
                    "RECHAZADO", "REQUIERE_CORRECCIÓN" -> "CORREGIR Y REENVIAR"
                    else -> "GUARDAR CAMBIOS"
                }

                Button(
                    onClick = {

                        if (
                            identificador.isBlank() ||
                            tipoReporte.isBlank() ||
                            proceso.isBlank() ||
                            area.isBlank()
                        ) {

                            mensaje = "Complete identificador, tipo, área y proceso"

                        } else if (totalAdjuntos == 0) {

                            mensaje = "Debe adjuntar al menos una fotografía, imagen o PDF"

                        } else if (!guardando) {

                            guardando = true
                            mensaje = "Guardando cambios..."

                            val nuevoEstado = when (reporte.estado) {
                                "RECHAZADO", "REQUIERE_CORRECCIÓN" -> "EN_COLA"
                                "BORRADOR" -> "EN_COLA"
                                else -> reporte.estado
                            }

                            val nuevaVersion = if (reporte.estado in listOf("RECHAZADO", "REQUIERE_CORRECCIÓN")) {
                                val num = reporte.version.removePrefix("v").toIntOrNull() ?: 1
                                "v${num + 1}"
                            } else reporte.version

                            val actualizado = reporte.copy(
                                identificadorDocumento = identificador.trim(),
                                tipoReporte = tipoReporte.trim(),
                                version = nuevaVersion,
                                proceso = proceso.trim(),
                                area = area.trim(),
                                equipo = equipo.trim(),
                                turno = turno.trim(),
                                severidad = severidad.trim(),
                                observaciones = observaciones.trim(),
                                estado = nuevoEstado,
                                observacionSupervisor = ""
                            )

                            val rutasConservadas = adjuntosExistentes.toList()
                            val fotosParaGuardar = nuevasFotos.toList()
                            val archivosParaGuardar = nuevosArchivos.toList()

                            alcance.launch {

                                val guardadosAhora = mutableListOf<File>()

                                try {

                                    withContext(Dispatchers.IO) {
                                        for (bmp in fotosParaGuardar) {
                                            guardadosAhora.add(guardarArchivoLocal(contexto, bmp, "", "Foto"))
                                        }
                                        for ((uri, etiqueta) in archivosParaGuardar) {
                                            guardadosAhora.add(guardarArchivoLocal(contexto, null, uri, etiqueta))
                                        }
                                        val rutas = (rutasConservadas + guardadosAhora.map { it.absolutePath })
                                            .joinToString("|")
                                        baseDatos.reporteDao()
                                            .actualizarReporte(actualizado.copy(archivoLocal = rutas))
                                    }

                                    Toast.makeText(
                                        contexto,
                                        "Reporte editado exitosamente",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    alGuardar()

                                } catch (e: Exception) {

                                    withContext(Dispatchers.IO) {
                                        guardadosAhora.forEach { it.delete() }
                                    }
                                    mensaje = "Error: " +
                                            (e.localizedMessage
                                                ?: "No se pudo actualizar")

                                } finally {

                                    guardando = false
                                }
                            }
                        }
                    },
                    enabled = !guardando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(55.dp)
                        .efectoPresion(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VerdeBoton
                    )
                ) {

                    Text(
                        text = if (guardando) {
                            "GUARDANDO..."
                        } else {
                            textoBoton
                        },
                        color = Blanco,
                        fontWeight = FontWeight.Bold
                    )
                }

            } else {

                TextoSecundario(
                    if (reporte.estado == "APROBADO") {
                        "Este reporte fue aprobado y no se puede modificar."
                    } else {
                        "Este reporte está en revisión y no se puede modificar."
                    }
                )
            }

            if (mensaje.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                TextoSecundario(mensaje)
            }
        }

        Spacer(Modifier.height(25.dp))
        BotonVolver(alVolver)
    }
}

@Composable
fun PantallaDetalleReporte(
    idReporte: Int,
    alVolver: () -> Unit,
    alEditar: () -> Unit
) {
    val contexto = LocalContext.current
    val app = contexto.applicationContext as Application
    val viewModel = remember { ReportesViewModel(app) }
    var reporte by remember { mutableStateOf<Reporte?>(null) }

    LaunchedEffect(idReporte) {
        reporte = viewModel.buscar(idReporte)
    }

    val r = reporte

    if (r == null) {
        ColumnaPantalla {
            Titulo("DETALLE DEL REPORTE")
            Spacer(Modifier.height(30.dp))
            CircularProgressIndicator(color = Cobre, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        return
    }

    val esEditable = r.estado in listOf(
        "BORRADOR", "EN_COLA", "PENDIENTE", "RECHAZADO", "REQUIERE_CORRECCIÓN"
    )

    ColumnaPantalla {

        Titulo("DETALLE DEL REPORTE")
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(r.identificadorDocumento, color = Oro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colorDeEstado(r.estado).copy(alpha = 0.18f)
                )
            ) {
                Text(
                    nombreEstadoVisible(r.estado),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    color = colorDeEstado(r.estado),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        if (necesitaCorreccion(r.estado)) {
            Spacer(Modifier.height(14.dp))
            AvisoCorreccion(r.estado)
        }

        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = VerdeProfundo)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                TextoDato("Tipo de reporte", r.tipoReporte)
                TextoDato("Proceso", r.proceso)
                TextoDato("Área / Faena", r.area)
                if (r.turno.isNotBlank()) TextoDato("Turno", r.turno)
                if (r.equipo.isNotBlank()) TextoDato("Equipo / TAG", r.equipo)
                if (r.severidad.isNotBlank()) TextoDato("Severidad", r.severidad)
                TextoDato("Fecha y hora", r.fechaHora)
                TextoDato("Usuario", r.usuario)
                TextoDato("Versión", r.version)
                if (r.ubicacion.isNotBlank()) TextoDato("Ubicación GPS", r.ubicacion)
                if (r.observaciones.isNotBlank()) TextoDato("Observaciones", r.observaciones)
            }
        }

        if (r.observacionSupervisor.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1010))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "MOTIVO / OBSERVACIÓN SUPERVISOR",
                        color = Color(0xFFFFB4AB),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(r.observacionSupervisor, color = Hueso, fontSize = 14.sp)
                }
            }
        }

        if (r.archivoLocal.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = VerdeMineral)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("📎", fontSize = 18.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        val cntAdj = r.archivoLocal.split("|").count { it.isNotBlank() }
                        Text("${cntAdj} adjunto${if (cntAdj != 1) "s" else ""}", color = Acero, fontSize = 12.sp)
                        Text(
                            r.archivoLocal.substringAfterLast("/").substringBefore("|"),
                            color = Hueso,
                            fontSize = 13.sp,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        if (esEditable) {
            BotonVerde("EDITAR REPORTE") { alEditar() }
            Spacer(Modifier.height(12.dp))
        }

        BotonVolver(alVolver)
    }
}

private fun obtenerTamanoMb(contexto: Context, uri: Uri): Int {
    return try {
        val cursor = contexto.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            val idx = it.getColumnIndex(android.provider.OpenableColumns.SIZE)
            if (idx >= 0 && it.moveToFirst()) (it.getLong(idx) / (1024 * 1024)).toInt()
            else 0
        } ?: 0
    } catch (e: Exception) { 0 }
}

@Composable
fun cargarImagenLocal(
    ruta: String
): Bitmap? {

    return remember(ruta) {

        try {

            val opciones = BitmapFactory.Options().apply {
                inSampleSize = 2
            }

            BitmapFactory.decodeFile(ruta, opciones)

        } catch (e: Exception) {
            null
        }
    }
}

@Composable
fun TextoDato(
    nombre: String,
    valor: String,
    color: Color = Blanco
) {

    Text(
        text = "$nombre: $valor",
        color = color,
        fontSize = 14.sp
    )

    Spacer(Modifier.height(6.dp))
}

private fun esEmulador(): Boolean =
    android.os.Build.FINGERPRINT.contains("generic") ||
        android.os.Build.FINGERPRINT.contains("emulator") ||
        android.os.Build.HARDWARE.contains("ranchu") ||
        android.os.Build.HARDWARE.contains("goldfish") ||
        android.os.Build.PRODUCT.contains("sdk")

private fun fotoSimulada(contexto: Context): Bitmap =
    BitmapFactory.decodeResource(contexto.resources, R.drawable.foto_faena)

private fun guardarArchivoLocal(
    contexto: Context,
    fotografia: Bitmap?,
    archivoUri: String,
    nombreArchivo: String
): File {

    val carpeta = File(
        contexto.filesDir,
        "reportes_adjuntos"
    )

    if (!carpeta.exists() && !carpeta.mkdirs()) {
        throw IllegalStateException(
            "No se pudo crear la carpeta de adjuntos"
        )
    }

    val extension = when {

        fotografia != null -> "jpg"

        nombreArchivo == "PDF" || nombreArchivo == "PDF seleccionado" -> "pdf"

        else -> "imagen"
    }

    val archivo = File(
        carpeta,
        "${UUID.randomUUID()}.$extension"
    )

    try {

        if (fotografia != null) {

            archivo.outputStream().use { salida ->

                val correcto = fotografia.compress(
                    Bitmap.CompressFormat.JPEG,
                    90,
                    salida
                )

                if (!correcto) {
                    throw IllegalStateException(
                        "No se pudo guardar la fotografía"
                    )
                }
            }

        } else {

            val uri = Uri.parse(archivoUri)

            val entrada = contexto.contentResolver
                .openInputStream(uri)
                ?: throw IllegalStateException(
                    "No se pudo abrir el archivo seleccionado"
                )

            entrada.use { origen ->

                archivo.outputStream().use { destino ->
                    origen.copyTo(destino)
                }
            }
        }

        return archivo

    } catch (e: Exception) {

        archivo.delete()
        throw e
    }
}

@Composable
fun cargarImagenSeleccionada(
    archivoUri: String
): Bitmap? {

    val contexto = LocalContext.current

    return remember(archivoUri) {

        try {

            val uri = Uri.parse(archivoUri)

            contexto.contentResolver
                .openInputStream(uri)
                ?.use { entrada ->

                    val opciones = BitmapFactory.Options().apply {
                        inSampleSize = 4
                    }

                    BitmapFactory.decodeStream(
                        entrada,
                        null,
                        opciones
                    )
                }

        } catch (e: Exception) {
            null
        }
    }
}

@Composable
fun ColumnaPantalla(
    fondoLogo: Boolean = true,
    logoRojo: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit
) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VerdeOscuro)
    ) {

        if (fondoLogo) {
            FondoLogoAnimado(logoRojo)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = contenido
        )
    }
}

@Composable
fun BoxScope.FondoLogoAnimado(rojo: Boolean = false) {

    val transicion = rememberInfiniteTransition(label = "fondoLogos")

    val tiempo by transicion.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "tiempo"
    )

    val logo = painterResource(id = R.drawable.logo_vitairos)
    val filtro = if (rojo) ColorFilter.tint(RojoAlerta, BlendMode.SrcIn) else null

    BoxWithConstraints(modifier = Modifier.matchParentSize()) {

        val anchoPx = constraints.maxWidth.toFloat()
        val altoPx = constraints.maxHeight.toFloat()

        LOGOS_FONDO.forEach { l ->
            Image(
                painter = logo,
                contentDescription = null,
                modifier = Modifier
                    .size(l.tamano.dp)
                    .graphicsLayer {
                        val t = tiempo * l.velocidad + l.fase
                        translationX = anchoPx * l.x - size.width / 2 + sin(t) * l.amplitud.dp.toPx()
                        translationY = altoPx * l.y - size.height / 2 + cos(t) * l.amplitud.dp.toPx()
                        rotationZ = sin(t) * 20f
                        val base = 0.38f + 0.14f * sin(t * 2)
                        alpha = if (rojo) (base * 1.5f).coerceAtMost(0.8f) else base
                    },
                contentScale = ContentScale.Fit,
                colorFilter = filtro
            )
        }
    }
}

private class LogoFondo(
    val x: Float,
    val y: Float,
    val tamano: Int,
    val amplitud: Int,
    val velocidad: Int,
    val fase: Float
)

private val LOGOS_FONDO = listOf(
    LogoFondo(0.18f, 0.08f, 70, 30, 1, 0.0f),
    LogoFondo(0.75f, 0.14f, 55, 40, 2, 1.2f),
    LogoFondo(0.45f, 0.28f, 85, 25, 1, 2.5f),
    LogoFondo(0.12f, 0.42f, 60, 35, 2, 3.7f),
    LogoFondo(0.82f, 0.45f, 75, 30, 1, 4.4f),
    LogoFondo(0.40f, 0.58f, 50, 45, 3, 0.8f),
    LogoFondo(0.20f, 0.74f, 80, 30, 1, 5.1f),
    LogoFondo(0.70f, 0.72f, 60, 40, 2, 2.0f),
    LogoFondo(0.50f, 0.90f, 70, 30, 1, 3.1f),
    LogoFondo(0.88f, 0.92f, 50, 35, 3, 5.8f)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    valor: String,
    opciones: List<String>,
    etiqueta: String,
    alSeleccionar: (String) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { expandido = !expandido }
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido)
            },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            colors = coloresCampos()
        )
        ExposedDropdownMenu(
            expanded = expandido,
            onDismissRequest = { expandido = false }
        ) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        alSeleccionar(opcion)
                        expandido = false
                    }
                )
            }
        }
    }
}

@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    unaLinea: Boolean = true,
    error: String? = null,
    maxCaracteres: Int = Int.MAX_VALUE
) {

    OutlinedTextField(
        value = valor,
        onValueChange = { if (it.length <= maxCaracteres) alCambiar(it) },
        label = { Text(etiqueta) },
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 3,
        modifier = Modifier.fillMaxWidth(),
        isError = error != null,
        supportingText = when {
            error != null -> {{ Text(error, color = Color(0xFFDD7A52)) }}
            maxCaracteres < Int.MAX_VALUE -> {{
                Text(
                    "${valor.length} / $maxCaracteres",
                    color = if (valor.length >= maxCaracteres) Color(0xFFDD7A52) else Color(0xFFAAB6B7)
                )
            }}
            else -> null
        },
        colors = coloresCampos()
    )
}

@Composable
fun coloresCampos() =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = Blanco,
        unfocusedTextColor = Blanco,
        focusedLabelColor = Blanco,
        unfocusedLabelColor = Blanco,
        focusedBorderColor = VerdeBoton,
        unfocusedBorderColor = Color.LightGray,
        cursorColor = Blanco
    )

@Composable
fun Titulo(texto: String) {

    Text(
        text = texto,
        color = Blanco,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}

@Composable
fun TextoSecundario(texto: String) {

    Text(
        text = texto,
        color = Color.LightGray,
        textAlign = TextAlign.Center
    )
}

@Composable
fun TextoError(texto: String) {

    Text(
        text = texto,
        color = Color(0xFFFFB4AB),
        textAlign = TextAlign.Center
    )
}

@Composable
fun BotonVerde(
    texto: String,
    colorFondo: Color = VerdeBoton,
    colorTexto: Color = Blanco,
    alPulsar: () -> Unit
) {

    Button(
        onClick = alPulsar,
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp)
            .efectoPresion(),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colorFondo
        )
    ) {

        Text(
            text = texto,
            color = colorTexto,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}

@Composable
fun BotonVolver(
    alPulsar: () -> Unit,
    texto: String = "VOLVER"
) {

    TextButton(
        onClick = alPulsar,
        modifier = Modifier.efectoPresion()
    ) {

        Text(
            text = texto,
            color = Blanco
        )
    }
}
