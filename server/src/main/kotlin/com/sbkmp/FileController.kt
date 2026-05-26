package com.sbkmp

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.io.File
import java.nio.file.Paths

@RestController
@RequestMapping("/api")
class FileController {

    @GetMapping("/file")
    fun readFile(@RequestParam path: String): ResponseEntity<FileContent> {
        val file = resolveAndValidate(path) ?: return ResponseEntity.badRequest().build()
        if (!file.exists()) return ResponseEntity.notFound().build()
        return ResponseEntity.ok(FileContent(path = path, content = file.readText()))
    }

    @PostMapping("/file")
    fun writeFile(@RequestBody request: FileContent): ResponseEntity<ApiResult> {
        val file = resolveAndValidate(request.path) ?: return ResponseEntity.badRequest().build()
        file.parentFile?.mkdirs()
        file.writeText(request.content)
        return ResponseEntity.ok(ApiResult(success = true))
    }

    private fun resolveAndValidate(path: String): File? {
        if (path.isBlank()) return null
        val normalized = Paths.get(path).normalize().toString()
        if (normalized.contains("..")) return null
        return File(normalized)
    }

    data class FileContent(val path: String, val content: String)
    data class ApiResult(val success: Boolean)
}
