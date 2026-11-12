package de.ktdevelopment.musetobeat

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "musetobeat",
        state = rememberWindowState(width = 1066.dp, height = 800.dp),
    ) {
        App()
    }
}