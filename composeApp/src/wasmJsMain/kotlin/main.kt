@file:OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.CanvasBasedWindow
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.js.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data class FileContent(val path: String, val content: String)

@Serializable
private data class ApiResult(val success: Boolean)

private val http = HttpClient(Js) {
    install(ContentNegotiation) { json() }
}

fun main() {
    CanvasBasedWindow("Lined Text Editor") {
        val textState = rememberTextFieldState()
        var filename by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("") }
        var statusColor by remember { mutableStateOf(Color.Gray) }
        val scope = rememberCoroutineScope()

        Column(Modifier.fillMaxSize()) {
            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = filename,
                        onValueChange = { filename = it },
                        placeholder = { Text("filename.txt") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        scope.launch {
                            status = "Loading…"; statusColor = Color.Gray
                            runCatching {
                                http.get("/api/file") { parameter("path", filename) }
                                    .body<FileContent>()
                            }.onSuccess {
                                textState.edit { replace(0, length, it.content) }
                                status = "Loaded ✓"; statusColor = Color(0xFF388E3C)
                            }.onFailure {
                                status = "Error: ${it.message}"; statusColor = Color(0xFFD32F2F)
                            }
                        }
                    }) { Text("Load") }
                    Button(onClick = {
                        scope.launch {
                            status = "Saving…"; statusColor = Color.Gray
                            runCatching {
                                http.post("/api/file") {
                                    contentType(ContentType.Application.Json)
                                    setBody(FileContent(filename, textState.text.toString()))
                                }.body<ApiResult>()
                            }.onSuccess {
                                status = "Saved ✓"; statusColor = Color(0xFF388E3C)
                            }.onFailure {
                                status = "Error: ${it.message}"; statusColor = Color(0xFFD32F2F)
                            }
                        }
                    }) { Text("Save") }
                    Text(status, color = statusColor)
                }
            }

            App(textFieldState = textState, modifier = Modifier.fillMaxSize())
        }
    }
}
