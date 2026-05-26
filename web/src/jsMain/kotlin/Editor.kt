import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLStyleElement
import org.w3c.dom.HTMLTextAreaElement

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
        id = "path-input"; type = "text"; placeholder = "/absolute/path/to/file.txt"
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
            status.textContent = "Loading…"
            runCatching { fetchFile(path) }
                .onSuccess { textarea.value = it; syncLineNumbers(textarea, lineNumbers); status.textContent = "Loaded ✓" }
                .onFailure { status.textContent = "Error: ${it.message}" }
        }
        null
    }

    saveBtn.onclick = {
        val path = pathInput.value.trim()
        if (path.isNotEmpty()) scope.launch {
            status.textContent = "Saving…"
            runCatching { postFile(path, textarea.value) }
                .onSuccess { status.textContent = "Saved ✓" }
                .onFailure { status.textContent = "Error: ${it.message}" }
        }
        null
    }
}

private fun syncLineNumbers(textarea: HTMLTextAreaElement, lineNumbers: HTMLElement) {
    val count = textarea.value.count { it == '\n' } + 1
    lineNumbers.innerHTML = (1..count).joinToString("") { "<div>$it</div>" }
}

private suspend fun fetchFile(path: String): String {
    val resp = window.fetch("/api/file?path=${encodeURIComponent(path)}").await()
    check(resp.ok) { "Server returned ${resp.status}: ${resp.statusText}" }
    val text = resp.text().await()
    return json.decodeFromString<FileContent>(text).content
}

private suspend fun postFile(path: String, content: String) {
    val body = json.encodeToString(FileContent.serializer(), FileContent(path, content))
    val headers: dynamic = js("{}")
    headers["Content-Type"] = "application/json"
    val init: dynamic = js("{}")
    init["method"] = "POST"
    init["headers"] = headers
    init["body"] = body
    val resp = window.fetch("/api/file", init).await()
    check(resp.ok) { "Server returned ${resp.status}: ${resp.statusText}" }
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
