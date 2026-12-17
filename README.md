# VITAIROS Industrial AI — App móvil de captura en terreno

**Asignatura:** DSY1105 · Desarrollo de Aplicaciones Móviles  
**Institución:** Duoc UC  
**Evaluación:** Proyecto final — Versión 1.6  
**Integrantes:**
- Cindia Maldonado
- Héctor Eduardo Contreras

**Profesor:** Javier Sánchez

---

## Descripción

Aplicación Android nativa desarrollada en **Kotlin + Jetpack Compose** para la captura offline de reportes operacionales industriales. Permite registrar inspecciones, mantenciones e incidentes de equipos en terreno, guardarlos localmente y sincronizarlos al servidor cuando exista conexión.

## Funcionalidades implementadas

- **Login simulado** con perfiles Operador y Supervisor
- **Dashboard del operador** con tiles de estado en tiempo real (En cola / Error / Borrador / En revisión / Aprobados)
- **Nuevo reporte** con formulario validado: tipo, proceso, área, turno, equipo/TAG, severidad, observaciones (500 caracteres), ubicación GPS
- **Cámara** con permiso en tiempo de ejecución + selección de imagen desde galería + adjunto PDF
- **GPS/Ubicación** con permisos en tiempo de ejecución
- **Persistencia local offline-first** con Room (SQLite)
- **Arquitectura MVVM** con `AndroidViewModel` y `StateFlow`
- **Estados del reporte:** Borrador → En cola → Enviando → En revisión → Aprobado (final, no se puede modificar ni rechazar) / Requiere corrección / Error
- **Cola de sincronización** con barra de progreso y **auto-retry de 3 intentos** (5 s / 15 s / 30 s) antes de marcar ERROR
- **Reintentar** reportes en error individualmente desde la lista
- **Pantalla de Detalle** (solo lectura) y **edición** de reportes no sincronizados
- **Historial** filtrable de todos los reportes y sus estados
- **Panel del Supervisor** para revisar y marcar "Requiere corrección" con nota
- **Animaciones**: `AnimatedVisibility`, `animateColorAsState`, `LinearProgressIndicator`
- **Identificador automático** formato `VIA-YYMMDD-NNNN` (editable)

## Stack tecnológico

| Componente | Versión |
|---|---|
| Kotlin | 2.2.10 |
| Jetpack Compose BOM | 2026.02.01 |
| Room | 2.8.4 |
| AGP | 9.4.1 |
| Gradle | 9.6.0 |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 37 |

## Pasos para ejecutar

1. Clonar este repositorio
2. Abrir en **Android Studio** (versión Ladybug o superior)
3. Esperar sincronización de Gradle
4. Conectar emulador o dispositivo Android 8.0+ (API 26+)
5. Ejecutar con **Run ▶**

> Los permisos de cámara y ubicación se solicitan la primera vez que se usan.

## Correcciones y mejoras recientes

### v1.2 — Adjuntos múltiples (19/10/2026)
- **Arreglado:** El formulario "Nuevo Reporte" ahora permite adjuntar **hasta 5 archivos** por reporte (antes solo permitía 1)
- **Arreglado:** Se pueden mezclar fotos de cámara, imágenes de galería y PDFs en el mismo reporte
- **Agregado:** Validación de **10 MB máximo por archivo** — si se supera, la app informa el tamaño exacto antes de continuar
- **Agregado:** Contador en tiempo real "X/5 adjuntos" visible durante la creación del reporte
- **Agregado:** Botón ✕ para eliminar archivos individuales de la lista antes de guardar
- **Mejorado:** Pantalla de Detalle muestra todos los adjuntos con vista previa de imágenes
- **Mejorado:** Lista de reportes muestra la cantidad de adjuntos por reporte

## Arquitectura

```
com.vitairos.industrial/
├── MainActivity.kt          — Navegación + todas las pantallas Compose
├── Reporte.kt               — Entidad Room (modelo de datos)
├── ReporteDao.kt            — DAO Room (consultas)
├── VitairosDatabase.kt      — Base de datos Room (migraciones v1→v5)
├── ReportesViewModel.kt     — ViewModel MVVM con StateFlow
├── GestorUbicacion.kt       — Composable GPS con permisos
└── PantallaSincronizacion.kt — Cola de envíos + auto-retry
```

## Paleta de colores VITAIROS

| Color | Hex | Uso |
|---|---|---|
| Verde noche | `#081D16` | Fondo principal |
| Verde profundo | `#102B23` | Tarjetas y barra |
| Cobre | `#DD7A52` | Acción principal / Error |
| Oro | `#D9B46C` | Acento / En cola |
| Hueso | `#FBF7F1` | Texto principal |
| Acero | `#AAB6B7` | Texto secundario |

## Entrega (EFT)

- **APK final firmado (release):** [`entrega/VITAIROS_Industrial_v1.6_final.apk`](entrega/VITAIROS_Industrial_v1.6_final.apk) — versión 1.6, firma APK Signature Scheme v2.
- **Informe final:** [`entrega/Informe_Final_VITAIROS_DSY1105.docx`](entrega/Informe_Final_VITAIROS_DSY1105.docx) — roles, evolución del proyecto en 11 intentos, cambios y pruebas unitarias.
- Versiones anteriores: [`entrega/VITAIROS_Industrial_v1.5_final.apk`](entrega/VITAIROS_Industrial_v1.5_final.apk), [`entrega/VITAIROS_Industrial_v1.4_final.apk`](entrega/VITAIROS_Industrial_v1.4_final.apk), [`entrega/VITAIROS_Industrial_v1.3_release.apk`](entrega/VITAIROS_Industrial_v1.3_release.apk) e [`entrega/Informe_DSY1105_VITAIROS_v2.docx`](entrega/Informe_DSY1105_VITAIROS_v2.docx).

### v1.6 — Proyecto final (17/12/2026)
- **Arreglado:** un reporte aprobado queda en estado Aprobado y ya no se puede rechazar, editar ni eliminar
- Los reportes enviados se muestran como "En revisión" hasta que el supervisor decide
- Contadores separados de En revisión y Aprobados en paneles, historial y sincronización

### v1.5 (29/11/2026)
- Paneles del operador y del supervisor rediseñados con tarjetas, campana de notificaciones y barra inferior
- Perfiles simulados con foto para operador y supervisor
- Reportes en cola y reportes rechazados visibles en el panel del operador, sin parpadeo
- El supervisor aprueba o rechaza (con motivo) desde su panel
- Al editar un reporte se pueden cambiar las fotos y PDF adjuntos
- Clima en tarjeta, sin ventana emergente y sin nieve

### v1.4 (29/11/2026)
- Efecto visual y vibración al presionar todos los botones
- Alertas rojas parpadeantes para reportes rechazados o con error; los que hay que corregir aparecen primero
- El supervisor ve fotos y PDF adjuntos; los reportes rechazados se destacan en rojo oscuro con letras doradas
- Aviso de éxito al guardar, editar, aprobar o rechazar
- Fondo con logos VITAIROS animados
- Fecha y hora en vivo en Nuevo reporte
- Clima simulado con recomendaciones (bloqueador solar, hidratación, abrigo) al entrar a los paneles
- **Pruebas unitarias:** 10 pruebas Kotest 5.9.1 en `app/src/test/java/com/vitairos/industrial/ReporteTest.kt`

```
.\gradlew :app:testDebugUnitTest --no-configuration-cache   # pruebas unitarias
.\gradlew :app:assembleRelease --no-configuration-cache     # APK release firmado
```
