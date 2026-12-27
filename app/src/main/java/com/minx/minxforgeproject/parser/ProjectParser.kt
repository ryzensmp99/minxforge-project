package com.minx.minxforgeproject.parser

import com.minx.minxforgeproject.model.GeneratedFile
import org.json.JSONArray
import org.json.JSONObject
import java.util.regex.Pattern

object ProjectParser {

    /**
     * Bulletproof 3-layer multi-file extractor.
     * NEVER creates or dumps GENERATED_BLUEPRINT.md.
     */
    fun parseFiles(raw: String): List<GeneratedFile> {
        val clean = raw.trim()
        if (clean.isBlank()) return emptyList()

        val extracted = mutableListOf<GeneratedFile>()

        // Layer 1: Strict or sanitized JSON parse
        val jsonFiles = parseViaJson(clean)
        extracted.addAll(jsonFiles)

        // Layer 2: Markdown File Headers (### FILE: path/to/file or File: path/to/file)
        if (extracted.isEmpty()) {
            val mdFiles = parseViaMarkdownHeaders(clean)
            extracted.addAll(mdFiles)
        }

        // Layer 3: Fault-tolerant regex streaming for truncated JSON
        if (extracted.isEmpty()) {
            val partialFiles = parsePartialJsonBlocks(clean)
            extracted.addAll(partialFiles)
        }

        // Strict sanitization: strip invalid paths, empty contents, accidental code fences, and skip any blueprint dump
        return sanitizeAndDeduplicate(extracted)
    }

    /**
     * Checks if the response appears cut off mid-JSON or mid-markdown block
     */
    fun isResponseTruncated(raw: String): Boolean {
        val t = raw.trimEnd()
        if (t.endsWith("}") || t.endsWith("]") || t.endsWith("```")) {
            // Might still be cut if unclosed quotes or unbalanced braces
            var openBraces = 0
            var insideQuote = false
            var escaped = false
            for (c in t) {
                if (escaped) {
                    escaped = false
                    continue
                }
                if (c == '\\') {
                    escaped = true
                    continue
                }
                if (c == '"') {
                    insideQuote = !insideQuote
                    continue
                }
                if (!insideQuote) {
                    if (c == '{' || c == '[') openBraces++
                    if (c == '}' || c == ']') openBraces--
                }
            }
            return insideQuote || openBraces > 0
        }
        // Cut off mid-text
        return true
    }

    private fun parseViaJson(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        try {
            var candidate = raw
            // Strip leading markdown json block if wrapped in ```json ... ```
            if (candidate.startsWith("```")) {
                candidate = candidate.substringAfter("\n")
            }
            if (candidate.endsWith("```")) {
                candidate = candidate.substringBeforeLast("```")
            }
            candidate = candidate.trim()

            // Find outer { ... }
            val start = candidate.indexOf('{')
            val end = candidate.lastIndexOf('}')
            if (start != -1 && end != -1 && end > start) {
                val jsonSub = candidate.substring(start, end + 1)
                val root = JSONObject(jsonSub)
                val filesArr = root.optJSONArray("files") ?: JSONArray()
                for (i in 0 until filesArr.length()) {
                    val item = filesArr.optJSONObject(i) ?: continue
                    val path = item.optString("path", "").trim()
                    val content = item.optString("content", "")
                    if (path.isNotBlank() && content.isNotBlank()) {
                        files.add(GeneratedFile(path, content))
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return files
    }

    private fun parseViaMarkdownHeaders(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        // Matches:
        // ### FILE: path/to/file.ext
        // --- FILE: path/to/file.ext ---
        // **File:** `path/to/file.ext`
        // File: path/to/file.ext
        val headerPattern = Pattern.compile(
            """(?im)^(?:(?:#{1,6}|-{2,}|\*{1,2})\s*)?(?:FILE|PATH)\s*[:=]\s*\*{0,2}[`"']?\s*([^\r\n`"'*]+?)\s*[`"']?\*{0,2}(?:\s*-{2,})?\s*$"""
        )

        val matcher = headerPattern.matcher(raw)
        val headers = mutableListOf<Triple<String, Int, Int>>()
        while (matcher.find()) {
            val candidatePath = matcher.group(1)?.trim().orEmpty()
            if (looksLikeFilePath(candidatePath)) {
                headers.add(Triple(candidatePath, matcher.start(), matcher.end()))
            }
        }

        if (headers.isEmpty()) return files

        for (i in headers.indices) {
            val (path, _, contentStartIdx) = headers[i]
            val sectionEnd = if (i + 1 < headers.size) headers[i + 1].second else raw.length
            if (contentStartIdx >= sectionEnd) continue

            val body = raw.substring(contentStartIdx, sectionEnd).trim()
            if (body.isBlank()) continue

            val extractedContent = extractFencedOrRawBody(body)
            if (extractedContent.isNotBlank()) {
                files.add(GeneratedFile(path, extractedContent))
            }
        }

        return files
    }

    private fun extractFencedOrRawBody(body: String): String {
        val openFenceIdx = body.indexOf("```")
        if (openFenceIdx != -1) {
            val newlineAfterFence = body.indexOf('\n', openFenceIdx + 3)
            if (newlineAfterFence != -1) {
                val trimmedEnd = body.trimEnd()
                val closeFenceIdx = if (trimmedEnd.endsWith("```")) {
                    val lastFence = trimmedEnd.lastIndexOf("```")
                    if (lastFence > newlineAfterFence) lastFence else -1
                } else {
                    body.indexOf("```", newlineAfterFence + 1)
                }
                val rawBlock = if (closeFenceIdx != -1) {
                    body.substring(newlineAfterFence + 1, closeFenceIdx)
                } else {
                    body.substring(newlineAfterFence + 1)
                }
                return rawBlock.trimEnd()
            }
        }
        return body.trim()
    }

    private fun parsePartialJsonBlocks(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        try {
            val pattern = Pattern.compile(
                "\"path\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"\\s*,\\s*\"content\"\\s*:\\s*\""
            )
            val matcher = pattern.matcher(raw)
            while (matcher.find()) {
                val rawPath = matcher.group(1).orEmpty()
                val path = readJsonString(rawPath, 0)
                val contentStart = matcher.end()
                val content = readJsonString(raw, contentStart)
                if (path.isNotBlank() && content.isNotBlank()) {
                    files.add(GeneratedFile(path, content))
                }
            }
        } catch (_: Throwable) {
        }
        return files
    }

    private fun readJsonString(input: String, startIndex: Int): String {
        val sb = StringBuilder()
        var i = startIndex
        while (i < input.length) {
            val c = input[i]
            if (c == '"') {
                break
            }
            if (c == '\\') {
                if (i + 1 >= input.length) break
                val next = input[i + 1]
                when (next) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'u' -> {
                        if (i + 5 < input.length) {
                            val hex = input.substring(i + 2, i + 6)
                            val code = hex.toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 4
                            } else {
                                sb.append(next)
                            }
                        } else {
                            break
                        }
                    }
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun sanitizeAndDeduplicate(files: List<GeneratedFile>): List<GeneratedFile> {
        val deduped = LinkedHashMap<String, GeneratedFile>()
        for (file in files) {
            var path = file.path
                .trim()
                .trim('`', '"', '\'')
                .replace('\\', '/')
            while (path.startsWith("./")) {
                path = path.removePrefix("./")
            }
            path = path.trimStart('/')

            if (path.isBlank() || path.contains("..") || path.contains('\n') || path.contains('\r')) {
                continue
            }
            if (path.contains("GENERATED_BLUEPRINT", ignoreCase = true)) {
                continue
            }

            val cleanedContent = stripOuterCodeFence(file.content)
            if (cleanedContent.isBlank()) continue

            val existing = deduped[path]
            if (existing == null || cleanedContent.length >= existing.content.length) {
                deduped[path] = GeneratedFile(path = path, content = cleanedContent)
            }
        }
        return deduped.values.toList()
    }

    private fun stripOuterCodeFence(content: String): String {
        val trimmed = content.trim()
        if (!trimmed.startsWith("```")) return content
        val firstNewline = trimmed.indexOf('\n')
        if (firstNewline == -1) return content
        val lastFence = trimmed.lastIndexOf("```")
        if (lastFence <= firstNewline) return content
        val afterLastFence = trimmed.substring(lastFence + 3).trim()
        if (afterLastFence.isNotEmpty()) return content
        return trimmed.substring(firstNewline + 1, lastFence).trimEnd()
    }

    private fun looksLikeFilePath(candidate: String): Boolean {
        val trimmed = candidate.trim().trim('`', '"', '\'')
        if (trimmed.isBlank() || trimmed.length > 260) return false
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains('.')) {
            return true
        }
        val lower = trimmed.lowercase()
        return lower in KNOWN_EXTENSIONLESS_FILES
    }

    private val KNOWN_EXTENSIONLESS_FILES = setOf(
        "dockerfile",
        "makefile",
        "gradlew",
        "license",
        "procfile",
        "gemfile",
        "rakefile",
        "jenkinsfile",
        "notice",
        "readme"
    )
}
