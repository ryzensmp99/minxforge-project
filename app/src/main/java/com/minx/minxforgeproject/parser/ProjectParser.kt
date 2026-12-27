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

        // Layer 3: Fault-tolerant streaming parser for truncated JSON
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
        try {
            var candidate = raw
            if (candidate.startsWith("```")) {
                candidate = candidate.substringAfter("\n")
            }
            if (candidate.endsWith("```")) {
                candidate = candidate.substringBeforeLast("```")
            }
            candidate = candidate.trim()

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
        val headerRegex = Pattern.compile(
            "(?m)^(?:###\\s*FILE:|---\\s*FILE:|FILE:|\\*\\*File:?\\*\\*)\\s*`?([^`\\r\\n]+?)`?(?:\\s*---)?\\s*$"
        )
        val matcher = headerRegex.matcher(raw)
        val matches = mutableListOf<Pair<String, IntRange>>()
        while (matcher.find()) {
            val path = matcher.group(1)?.trim() ?: continue
            matches.add(path to (matcher.start()..matcher.end()))
        }

        for (i in matches.indices) {
            val (path, range) = matches[i]
            val startIdx = range.last + 1
            val endIdx = if (i + 1 < matches.size) matches[i + 1].second.first else raw.length
            if (startIdx >= endIdx) continue
            val block = stripOuterCodeFence(raw.substring(startIdx, endIdx))
            if (path.isNotBlank() && block.isNotBlank()) {
                files.add(GeneratedFile(path, block))
            }
        }
        return files
    }

    private fun parsePartialJsonBlocks(raw: String): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        var idx = 0
        val len = raw.length
        while (idx < len) {
            val pathKeyIdx = raw.indexOf("\"path\"", idx)
            if (pathKeyIdx == -1) break

            val pathValueStart = findJsonStringStartAfterColon(raw, pathKeyIdx + 6)
            if (pathValueStart == -1) {
                idx = pathKeyIdx + 6
                continue
            }
            val pathDecoded = readJsonStringAt(raw, pathValueStart)
            if (pathDecoded == null) {
                idx = pathValueStart + 1
                continue
            }
            val (path, afterPathIdx) = pathDecoded

            val contentKeyIdx = raw.indexOf("\"content\"", afterPathIdx)
            if (contentKeyIdx == -1) break

            val nextPathKeyIdx = raw.indexOf("\"path\"", afterPathIdx)
            if (nextPathKeyIdx != -1 && nextPathKeyIdx < contentKeyIdx) {
                idx = nextPathKeyIdx
                continue
            }

            val contentValueStart = findJsonStringStartAfterColon(raw, contentKeyIdx + 9)
            if (contentValueStart == -1) {
                idx = contentKeyIdx + 9
                continue
            }
            val contentDecoded = readJsonStringAt(raw, contentValueStart)
            if (contentDecoded == null) {
                break
            }
            val (content, afterContentIdx) = contentDecoded
            if (path.isNotBlank() && content.isNotBlank()) {
                files.add(GeneratedFile(path, content))
            }
            idx = afterContentIdx
        }
        return files
    }

    private fun findJsonStringStartAfterColon(s: String, fromIndex: Int): Int {
        var i = fromIndex
        while (i < s.length && s[i].isWhitespace()) i++
        if (i >= s.length || s[i] != ':') return -1
        i++
        while (i < s.length && s[i].isWhitespace()) i++
        return if (i < s.length && s[i] == '"') i else -1
    }

    private fun readJsonStringAt(s: String, quoteIndex: Int): Pair<String, Int>? {
        if (quoteIndex < 0 || quoteIndex >= s.length || s[quoteIndex] != '"') return null
        val sb = StringBuilder()
        var i = quoteIndex + 1
        while (i < s.length) {
            val c = s[i]
            if (c == '"') {
                return sb.toString() to (i + 1)
            }
            if (c == '\\') {
                if (i + 1 >= s.length) return null
                when (val esc = s[i + 1]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (i + 5 >= s.length) return null
                        val hex = s.substring(i + 2, i + 6)
                        val code = hex.toIntOrNull(16) ?: return null
                        sb.append(code.toChar())
                        i += 4
                    }
                    else -> sb.append(esc)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return null
    }
}
