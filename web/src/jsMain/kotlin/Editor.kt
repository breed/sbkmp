import kotlinx.browser.document
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLStyleElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.xhr.XMLHttpRequest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Serializable
data class FileContent(val path: String, val content: String)

external fun encodeURIComponent(value: String): String

private val scope = MainScope()
private val json = Json { ignoreUnknownKeys = true }

fun main() {
    document.addEventListener("DOMContentLoaded", { buildUI() })
}

private fun buildUI() {
    injectStyles()

    val pathInput = (document.createElement("input") as HTMLInputElement).apply {
        id = "path-input"; type = "text"; placeholder = "filename.txt"
    }
    val loadBtn = document.createElement("button").also { it.textContent = "Load" } as HTMLElement
    val saveBtn = document.createElement("button").also { it.textContent = "Save" } as HTMLElement
    val status = document.createElement("span").also { it.id = "status" } as HTMLElement

    val toolbar = document.createElement("div").also { it.id = "toolbar" } as HTMLElement
    toolbar.append(pathInput, loadBtn, saveBtn, status)

    val lineNumbers = document.createElement("div").also { it.id = "line-numbers" } as HTMLElement
    val textarea = (document.createElement("textarea") as HTMLTextAreaElement).apply {
        id = "content"; spellcheck = false
    }
    val editor = document.createElement("div").also { it.id = "editor" } as HTMLElement
    editor.append(lineNumbers, textarea)

    val app = document.getElementById("app") as HTMLElement
    app.append(toolbar, editor)

    textarea.addEventListener("input", { syncLineNumbers(textarea, lineNumbers) })
    textarea.addEventListener("scroll", { lineNumbers.scrollTop = textarea.scrollTop })
    syncLineNumbers(textarea, lineNumbers)

    loadBtn.onclick = {
        val path = pathInput.value.trim()
        if (path.isNotEmpty()) scope.launch {
            setStatus(status, "Loading…", "#888")
            runCatching { fetchFile(path) }
                .onSuccess {
                    textarea.value = it
                    syncLineNumbers(textarea, lineNumbers)
                    setStatus(status, "Loaded ✓", "#4ec94e")
                }
                .onFailure { setStatus(status, "Error: ${it.message}", "#f44747") }
        }
        null
    }

    saveBtn.onclick = {
        val path = pathInput.value.trim()
        if (path.isNotEmpty()) scope.launch {
            setStatus(status, "Saving…", "#888")
            runCatching { postFile(path, textarea.value) }
                .onSuccess { setStatus(status, "Saved ✓", "#4ec94e") }
                .onFailure { setStatus(status, "Error: ${it.message}", "#f44747") }
        }
        null
    }
}

private fun setStatus(el: HTMLElement, text: String, color: String) {
    el.textContent = text
    el.asDynamic().style.color = color
}

private fun syncLineNumbers(textarea: HTMLTextAreaElement, lineNumbers: HTMLElement) {
    val count = textarea.value.count { it == '\n' } + 1
    lineNumbers.innerHTML = (1..count).joinToString("") { "<div>$it</div>" }
}

private suspend fun fetchFile(path: String): String = suspendCancellableCoroutine { cont ->
    val xhr = XMLHttpRequest()
    xhr.open("GET", "/api/file?path=${encodeURIComponent(path)}")
    xhr.onload = {
        if (xhr.status.toInt() in 200..299) {
            try {
                cont.resume(json.decodeFromString<FileContent>(xhr.responseText).content)
            } catch (e: Exception) {
                cont.resumeWithException(e)
            }
        } else {
            cont.resumeWithException(Exception("Server returned ${xhr.status}: ${xhr.statusText}"))
        }
        Unit
    }
    xhr.onerror = {
        cont.resumeWithException(Exception("Network error"))
        Unit
    }
    xhr.send()
}

private suspend fun postFile(path: String, content: String): Unit = suspendCancellableCoroutine { cont ->
    val body = json.encodeToString(FileContent.serializer(), FileContent(path, content))
    val xhr = XMLHttpRequest()
    xhr.open("POST", "/api/file")
    xhr.setRequestHeader("Content-Type", "application/json")
    xhr.onload = {
        if (xhr.status.toInt() in 200..299) {
            cont.resume(Unit)
        } else {
            cont.resumeWithException(Exception("Server returned ${xhr.status}: ${xhr.statusText}"))
        }
        Unit
    }
    xhr.onerror = {
        cont.resumeWithException(Exception("Network error"))
        Unit
    }
    xhr.send(body)
}

private fun injectStyles() {
    val style = (document.createElement("style") as HTMLStyleElement)
    style.textContent = """
        * { box-sizing: border-box; margin: 0; padding: 0; }
        html, body, #app { height: 100%; display: flex; flex-direction: column; }
        body { background: #1e1e1e; font-family: 'Consolas', 'Menlo', monospace; font-size: 14px; }
        #toolbar {
            display: flex; align-items: center; gap: 8px;
            padding: 8px 12px; background: #252526;
            border-bottom: 1px solid #3e3e3e; flex-shrink: 0;
        }
        #path-input {
            flex: 1; padding: 5px 10px; background: #3c3c3c; color: #ccc;
            border: 1px solid #555; border-radius: 4px;
            font-family: inherit; font-size: 13px; outline: none;
        }
        #path-input:focus { border-color: #0078d4; }
        button {
            padding: 5px 14px; border: none; border-radius: 4px;
            cursor: pointer; font-size: 13px; font-weight: 500;
        }
        button:nth-of-type(1) { background: #0078d4; color: #fff; }
        button:nth-of-type(1):hover { background: #106ebe; }
        button:nth-of-type(2) { background: #107c10; color: #fff; }
        button:nth-of-type(2):hover { background: #0b6a0b; }
        #status { font-size: 12px; color: #888; }
        #app { flex: 1; overflow: hidden; }
        #editor { display: flex; flex: 1; overflow: hidden; height: calc(100% - 41px); }
        #line-numbers {
            min-width: 52px; padding: 8px 0;
            text-align: right; color: #4e4e4e;
            background: #252526; border-right: 1px solid #3e3e3e;
            overflow: hidden; user-select: none; flex-shrink: 0;
        }
        #line-numbers div { line-height: 1.6; padding-right: 10px; }
        #content {
            flex: 1; padding: 8px; background: #1e1e1e; color: #d4d4d4;
            border: none; resize: none; outline: none;
            font-family: inherit; font-size: 14px; line-height: 1.6;
            caret-color: #aeafad;
        }
    """.trimIndent()
    document.head!!.appendChild(style)
}
