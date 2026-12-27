package com.minx.minxforgeproject.parser

import com.minx.minxforgeproject.model.GeneratedFile
import org.json.JSONArray
import org.json.JSONObject
import java.util.regex.Pattern

object ProjectParser {

    private val MARKDOWN_FILE_HEADER_PATTERN = Pattern.compile(
        "(?m)^(?:#{1,4}\\s*(?:FILE|File)\\s*:|---\\s*FILE\\s*:|\\*\\*(?:FILE|File)\\s*:|//\\s*FILE\\s*:)\\s*([^\\r\\n\\-*`]+?)(?:\\s*---|\\*\\*)?\\s*\\r?\\n```[a-zA-Z0-9_+.-]*\\r?\\n([\\s\\S]*?)\\r?\\n```"
    )

    private val PARTIAL_FILE_BLOCK_PATTERN = Pattern.compile(
        "\"path\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])+)\"\\s*,\\s*\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)(?:\"|$)"
    )

    fun parseFiles(raw: String): List<GeneratedFile> {
        val clean = raw.trim()
        if (clean.isBlank()) return emptyList()

        val extracted = mutableListOf<GeneratedFile>()

        // Layer 1: Strict or repaired JSON parse
        extracted.addAll(parseViaJson(clean))

        // Layer 2: Markdown file headers with fenced code blocks
        if (extracted.isEmpty()) {
            extracted.addAll(parseViaMarkdownHeaders(clean))
        }

        // Layer 3: Fault-tolerant streaming parser for truncated JSON
        if (extracted.isEmpty()) {
            extracted.addAll(parsePartialJsonBlocks(clean))
        }

        return sanitizeAndDeduplicate(extracted)
    }

    fun isResponseTruncated(raw: String): Boolean {
        val t = raw.trimEnd()
        if (t.isBlank()) return false
        if (t.endsWith("}") || t.endsWith("]") || t.endsWith("```")) {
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
        return true
    }

    fun sanitizeAndDeduplicate(files: List<GeneratedFile>): List<GeneratedFile> {
        val deduped = LinkedHashMap<String, GeneratedFile>()
        for (file in files) {
            val normalizedPath = file.path
                .trim()
                .trim('`', '"', '\'')
                .replace("\\", "/")
                .trimStart('/')
            if (normalizedPath.isBlank()) continue
            if (normalizedPath.contains("..")) continue
            if (normalizedPath.contains("GENERATED_BLUEPRINT", ignoreCase = true)) continue

            val cleanedContent = stripOuterCodeFence(file.content)
            if (cleanedContent.isBlank()) continue

            deduped[normalizedPath] = GeneratedFile(
                path = normalizedPath,
                content = cleanedContent
            )
        }
        return deduped.values.toList()
    }

    private fun stripOuterCodeFence(rawContent: String): String {
        var text = rawContent.trim()
        if (text.startsWith("```") && text.endsWith("```") && text.indexOf('\n') != -1) {
            val firstNewline = text.indexOf('\n')
            val lastFence = text.lastIndexOf("```")
            if (lastFence > firstNewline) {
                text = text.substring(firstNewline + 1, lastFence).trim()
            }
        }
        return text
    }

    private fun parseViaJson(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        val candidate = stripJsonFence(raw)

        val objectStart = candidate.indexOf('{')
        val objectEnd = candidate.lastIndexOf('}')
        if (objectStart != -1 && objectEnd > objectStart) {
            val jsonSub = repairTrailingCommas(candidate.substring(objectStart, objectEnd + 1))
            try {
                val root = JSONObject(jsonSub)
                val filesArr = root.optJSONArray("files") ?: JSONArray()
                extractFromJsonArray(filesArr, files)
            } catch (_: Throwable) {
            }
        }

        if (files.isEmpty()) {
            val arrStart = candidate.indexOf('[')
            val arrEnd = candidate.lastIndexOf(']')
            if (arrStart != -1 && arrEnd > arrStart) {
                val arrSub = repairTrailingCommas(candidate.substring(arrStart, arrEnd + 1))
                try {
                    extractFromJsonArray(JSONArray(arrSub), files)
                } catch (_: Throwable) {
                }
            }
        }

        return files
    }

    private fun extractFromJsonArray(filesArr: JSONArray, out: MutableList<GeneratedFile>) {
        for (i in 0 until filesArr.length()) {
            val item = filesArr.optJSONObject(i) ?: continue
            val path = item.optString("path", "").ifBlank { item.optString("file", "") }
            val content = item.optString("content", "").ifBlank { item.optString("code", "") }
            if (path.isNotBlank() && content.isNotBlank()) {
                out.add(GeneratedFile(path = path, content = content))
            }
        }
    }

    private fun parseViaMarkdownHeaders(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        val matcher = MARKDOWN_FILE_HEADER_PATTERN.matcher(raw)
        while (matcher.find()) {
            val path = matcher.group(1)?.trim().orEmpty()
            val content = matcher.group(2).orEmpty()
            if (path.isNotBlank() && content.isNotBlank()) {
                files.add(GeneratedFile(path = path, content = content))
            }
        }
        return files
    }

    private fun parsePartialJsonBlocks(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        val matcher = PARTIAL_FILE_BLOCK_PATTERN.matcher(raw)
        while (matcher.find()) {
            val rawPath = matcher.group(1).orEmpty()
            val rawContent = matcher.group(2).orEmpty()
            val path = unescapeJsonString(rawPath)
            val content = unescapeJsonString(rawContent)
            if (path.isNotBlank() && content.isNotBlank()) {
                files.add(GeneratedFile(path = path, content = content))
            }
        }
        return files
    }

    private fun stripJsonFence(raw: String): String {
        var candidate = raw.trim()
        if (candidate.startsWith("```")) {
            val firstNl = candidate.indexOf('\n')
            if (firstNl != -1) {
                candidate = candidate.substring(firstNl + 1)
            }
        }
        if (candidate.endsWith("```")) {
            candidate = candidate.substringBeforeLast("```")
        }
        return candidate.trim()
    }

    private fun repairTrailingCommas(json: String): String {
        return json
            .replace(Regex(",\\s*\\}"), "}")
            .replace(Regex(",\\s*\\]"), "]")
    }

    private fun unescapeJsonString(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (c == '\\' && i + 1 < input.length) {
                when (val next = input[i + 1]) {
                    'n' -> {
                        sb.append('\n')
                        i += 2
                    }
                    'r' -> {
                        sb.append('\r')
                        i += 2
                    }
                    't' -> {
                        sb.append('\t')
                        i += 2
                    }
                    '"' -> {
                        sb.append('"')
                        i += 2
                    }
                    '\\' -> {
                        sb.append('\\')
                        i += 2
                    }
                    '/' -> {
                        sb.append('/')
                        i += 2
                    }
                    'u' -> {
                        if (i + 5 < input.length) {
                            val hex = input.substring(i + 2, i + 6)
                            try {
                                sb.append(hex.toInt(16).toChar())
                                i += 6
                            } catch (_: Throwable) {
                                sb.append(c)
                                i++
                            }
                        } else {
                            sb.append(c)
                            i++
                        }
                    }
                    else -> {
                        sb.append(next)
                        i += 2
                    }
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}
