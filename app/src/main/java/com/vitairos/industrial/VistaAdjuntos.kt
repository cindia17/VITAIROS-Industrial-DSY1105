package com.vitairos.industrial

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as ColorAndroid
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_PAGINAS_PDF = 10

fun esArchivoPdf(ruta: String): Boolean {
    if (ruta.endsWith(".pdf", ignoreCase = true)) return true
    return try {
        File(ruta).inputStream().use { entrada ->
            val cabecera = ByteArray(4)
            entrada.read(cabecera) == 4 && String(cabecera) == "%PDF"
        }
    } catch (e: Exception) {
        false
    }
}

private fun renderizarPdf(ruta: String, anchoPx: Int): List<Bitmap> {
    val paginas = mutableListOf<Bitmap>()
    ParcelFileDescriptor.open(File(ruta), ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            val total = minOf(renderer.pageCount, MAX_PAGINAS_PDF)
            for (i in 0 until total) {
                renderer.openPage(i).use { pagina ->
                    val alto = (anchoPx.toFloat() * pagina.height / pagina.width).toInt()
                    val bitmap = Bitmap.createBitmap(anchoPx, alto, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(ColorAndroid.WHITE)
                    pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    paginas.add(bitmap)
                }
            }
        }
    }
    return paginas
}

private fun cargarImagen(ruta: String): Bitmap? = try {
    BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = 2 })
} catch (e: Exception) {
    null
}

@Composable
fun VistaAdjuntos(archivoLocal: String) {

    val rutas = remember(archivoLocal) {
        archivoLocal.split("|").filter { it.isNotBlank() }
    }

    Titulo("ARCHIVOS ADJUNTOS (${rutas.size})")
    Spacer(Modifier.height(10.dp))

    if (rutas.isEmpty()) {
        TextoSecundario("El reporte no tiene archivos adjuntos")
        return
    }

    rutas.forEachIndexed { idx, ruta ->
        VistaAdjunto(idx, ruta)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun VistaAdjunto(idx: Int, ruta: String) {

    var esPdf by remember(ruta) { mutableStateOf<Boolean?>(null) }
    var imagenes by remember(ruta) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var error by remember(ruta) { mutableStateOf(false) }

    LaunchedEffect(ruta) {
        withContext(Dispatchers.IO) {
            if (!File(ruta).exists()) {
                error = true
                return@withContext
            }
            val pdf = esArchivoPdf(ruta)
            esPdf = pdf
            try {
                imagenes = if (pdf) renderizarPdf(ruta, 1080) else listOfNotNull(cargarImagen(ruta))
                error = imagenes.isEmpty()
            } catch (e: Exception) {
                error = true
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF102B23), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (esPdf == true) "📄" else "🖼️", fontSize = 20.sp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = when (esPdf) {
                true -> "PDF ${idx + 1} (${imagenes.size} pág.)"
                false -> "Imagen ${idx + 1}"
                null -> "Adjunto ${idx + 1}"
            },
            color = Color(0xFFE8E2D4),
            fontSize = 13.sp
        )
    }

    Spacer(Modifier.height(8.dp))

    when {
        error -> TextoError("No se pudo abrir el adjunto ${idx + 1}")
        esPdf == null -> TextoSecundario("Cargando...")
        else -> imagenes.forEach { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Adjunto ${idx + 1}",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}
