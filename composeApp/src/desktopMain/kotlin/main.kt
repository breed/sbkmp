@file:OptIn(ExperimentalFoundationApi::class)

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

fun main() = application {
    val textFieldState = rememberTextFieldState()
    var currentFile by remember { mutableStateOf<File?>(null) }

    fun openFile() {
        val dialog = FileDialog(Frame(), "Open File", FileDialog.LOAD)
        dialog.isVisible = true
        val file = dialog.files.firstOrNull() ?: return
        textFieldState.edit { replace(0, length, file.readText()) }
        currentFile = file
    }

    fun saveToFile(file: File) {
        file.writeText(textFieldState.text.toString())
        currentFile = file
    }

    fun saveAsFile() {
        val dialog = FileDialog(Frame(), "Save File", FileDialog.SAVE)
        dialog.isVisible = true
        val dir = dialog.directory ?: return
        val name = dialog.file ?: return
        saveToFile(File(dir, name))
    }

    fun saveCurrentFile() {
        currentFile?.let { saveToFile(it) } ?: saveAsFile()
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = (currentFile?.name ?: "Untitled") + " — Lined Text Editor",
        state = rememberWindowState(width = 1000.dp, height = 700.dp)
    ) {
        MenuBar {
            Menu("File") {
                Item(
                    "Open",
                    shortcut = KeyShortcut(Key.O, ctrl = true),
                    onClick = ::openFile
                )
                Item(
                    "Save",
                    shortcut = KeyShortcut(Key.S, ctrl = true),
                    onClick = ::saveCurrentFile
                )
                Item(
                    "Save As",
                    shortcut = KeyShortcut(Key.S, ctrl = true, shift = true),
                    onClick = ::saveAsFile
                )
                Separator()
                Item(
                    "Exit",
                    shortcut = KeyShortcut(Key.Q, ctrl = true),
                    onClick = ::exitApplication
                )
            }
        }

        App(
            textFieldState = textFieldState,
            modifier = Modifier.fillMaxSize()
        )
    }
}
