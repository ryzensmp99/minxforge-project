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
        // Regex pattern matches:
        // ### FILE: path/to/file.ext
        // or File: path/to/file.ext
        // followed by optional markdown code fence ```lang ... ```
        val headerPattern = Pattern.compile(
            "(?:###?\s*(?:FILE|File):?\s*|File:\s*)([a-zA-Z0-9_./\\-]+)[^\n]*\n(?:```[a-zA-Z0-9_-]*\n)?([\\s\\S]*?)(?:```|(?=###?\s*(?:FILE|File):?)|$)",
            Pattern.CASE_INSENSITIVE
        )

        val matcher = headerPattern.matcher(raw)
        while (matcher.find()) {
            val path = matcher.group(1)?.trim() ?: continue
            val content = matcher.group(2)?.trim() ?: continue
            if (path.isNotBlank() && content.isNotBlank()) {
                files.add(GeneratedFile(path, content))
            }
        }
        return files
    }

    private fun parsePartialJsonBlocks(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        // Extracts individual {"path": "...", "content": "..."} pairs even from half-broken JSON arrays
        val objectPattern = Pattern.compile(
            "\"path\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"content\"\\s*:\\s*\"((?:[^\\\"\\]|\\\\.)*)\"",
            Pattern.DOTALL
        )
        val matcher = objectPattern.matcher(raw)
        while (matcher.find()) {
            val path = matcher.group(1)?.trim() ?: continue
            val rawContent = matcher.group(2) ?: ""
            val unescapedContent = unescapeJsonString(rawContent)
            if (path.isNotBlank() && unescapedContent.isNotBlank()) {
                files.add(GeneratedFile(path, unescapedContent))
            }
        }
        return files
    }

    fun sanitizeAndDeduplicate(files: List<GeneratedFile>): List<GeneratedFile> {
        val map = linkedMapOf<String, GeneratedFile>()
        for (f in files) {
            var cleanPath = f.path.trim().replace("\\", "/")
            while (cleanPath.startsWith("/") || cleanPath.startsWith("./")) {
                cleanPath = cleanPath.removePrefix("/").removePrefix("./")
            }
            // NEVER allow GENERATED_BLUEPRINT.md
            if (cleanPath.isBlank() || cleanPath.contains("GENERATED_BLUEPRINT", ignoreCase = true)) {
                continue
            }

            var cleanContent = f.content.trim()
            if (cleanContent.startsWith("```")) {
                cleanContent = cleanContent.substringAfter("\n")
            }
            if (cleanContent.endsWith("```")) {
                cleanContent = cleanContent.substringBeforeLast("```")
            }
            cleanContent = cleanContent.trim()

            if (cleanContent.isNotBlank()) {
                map[cleanPath] = GeneratedFile(cleanPath, cleanContent)
            }
        }
        return map.values.toList()
    }

    private fun unescapeJsonString(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        val len = input.length
        while (i < len) {
            val c = input[i]
            if (c == '\\' && i + 1 < len) {
                val next = input[i + 1]
                when (next) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'u' -> {
                        if (i + 5 < len) {
                            val hex = input.substring(i + 2, i + 6)
                            try {
                                sb.append(hex.toInt(16).toChar())
                                i += 5
                            } catch (_: Throwable) {
                                sb.append(c)
                            }
                        } else {
                            sb.append(c)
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
}
