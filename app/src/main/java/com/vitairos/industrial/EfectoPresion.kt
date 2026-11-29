package com.vitairos.industrial

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback

fun Modifier.efectoPresion(escalaPresionado: Float = 0.92f): Modifier = composed {
    var presionado by remember { mutableStateOf(false) }
    val escala by animateFloatAsState(if (presionado) escalaPresionado else 1f, label = "escalaPresion")
    val opacidad by animateFloatAsState(if (presionado) 0.75f else 1f, label = "opacidadPresion")
    val haptico = LocalHapticFeedback.current

    this
        .graphicsLayer {
            scaleX = escala
            scaleY = escala
            alpha = opacidad
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                presionado = true
                haptico.performHapticFeedback(HapticFeedbackType.LongPress)
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
                presionado = false
            }
        }
}
