package com.aegiswg.vpn.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI

sealed class UrlValidationResult {
    data class Valid(val normalizedUrl: String, val suggestedName: String) : UrlValidationResult()
    data class Invalid(val message: String) : UrlValidationResult()
}

object ConfigUrlImporter {

    private const val MAX_CONFIG_BYTES = 64 * 1024
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_REDIRECTS = 5

    fun validateUrl(rawUrl: String): UrlValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return UrlValidationResult.Invalid("Введите ссылку на файл .conf")
        }
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return UrlValidationResult.Invalid("Некорректный формат ссылки")
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") {
            return UrlValidationResult.Invalid("Поддерживаются только ссылки http:// и https://")
        }
        if (uri.host.isNullOrBlank()) {
            return UrlValidationResult.Invalid("В ссылке отсутствует домен или IP-адрес")
        }
        return UrlValidationResult.Valid(
            normalizedUrl = trimmed,
            suggestedName = suggestProfileNameFromUrl(trimmed)
        )
    }

    fun suggestProfileNameFromUrl(url: String): String {
        return try {
            val uri = URI(url.trim())
            val lastSegment = uri.path
                ?.substringAfterLast('/')
                ?.substringBefore('?')
                ?.substringBefore('#')
                ?.removeSuffix(".conf")
                ?.trim()
                .orEmpty()
            if (lastSegment.isNotEmpty()) {
                lastSegment.take(32)
            } else {
                uri.host?.removePrefix("www.")?.take(32) ?: "URL-профиль"
            }
        } catch (_: Exception) {
            "URL-профиль"
        }
    }

    suspend fun downloadConfig(rawUrl: String): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val validated = when (val res = validateUrl(rawUrl)) {
                    is UrlValidationResult.Valid -> res
                    is UrlValidationResult.Invalid -> error(res.message)
                }

                var currentUrl = validated.normalizedUrl
                var redirects = 0

                while (true) {
                    val conn = (URI(currentUrl).toURL().openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                        instanceFollowRedirects = false
                        setRequestProperty("Accept", "text/plain, application/octet-stream, */*")
                        setRequestProperty("User-Agent", "AegisWG-Android/1.1")
                    }

                    try {
                        val code = conn.responseCode
                        if (code in 301..308 && redirects < MAX_REDIRECTS) {
                            val location = conn.getHeaderField("Location")
                                ?: error("Сервер вернул перенаправление без адреса")
                            val nextUri = URI(currentUrl).resolve(location).toString()
                            when (val nextValid = validateUrl(nextUri)) {
                                is UrlValidationResult.Valid -> currentUrl = nextValid.normalizedUrl
                                is UrlValidationResult.Invalid -> error(nextValid.message)
                            }
                            redirects++
                            continue
                        }

                        if (code !in 200..299) {
                            error("Сервер вернул ошибку HTTP $code")
                        }

                        val content = conn.inputStream.use { input ->
                            val out = ByteArrayOutputStream()
                            val buffer = ByteArray(4096)
                            var total = 0
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                total += read
                                if (total > MAX_CONFIG_BYTES) {
                                    error("Файл слишком большой (максимум 64 КБ)")
                                }
                                out.write(buffer, 0, read)
                            }
                            out.toString(Charsets.UTF_8.name())
                        }

                        if (content.isBlank()) {
                            error("По ссылке получен пустой ответ")
                        }

                        return@runCatching validated.suggestedName to content
                    } finally {
                        conn.disconnect()
                    }
                }

                @Suppress("UNREACHABLE_CODE")
                error("Слишком много перенаправлений")
            }
        }
}
