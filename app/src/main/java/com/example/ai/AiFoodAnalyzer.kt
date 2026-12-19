package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AiFoodAnalysis(
    val mealName: String,
    val portion: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val confidence: String,
    val notes: String
)

object AiFoodAnalyzer {

    private val MODELS = listOf("gemini-2.5-flash", "gemini-2.0-flash")

    fun resolveApiKey(savedUserKey: String): String {
        val user = savedUserKey.trim()
        if (user.isNotEmpty() && user != "MY_GEMINI_API_KEY") return user
        val builtIn = runCatching { BuildConfig.GEMINI_API_KEY.trim() }.getOrDefault("")
        return if (builtIn.isNotEmpty() && builtIn != "MY_GEMINI_API_KEY") builtIn else ""
    }

    suspend fun analyzeFoodPhoto(
        photoPath: String,
        apiKey: String
    ): Result<AiFoodAnalysis> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("AI analizi için Gemini API anahtarı gerekli.")
            )
        }
        val base64 = MealPhotoManager.encodePhotoBase64(photoPath)
            ?: return@withContext Result.failure(
                IllegalStateException("Fotoğraf okunamadı. Lütfen başka bir fotoğraf dene.")
            )

        val prompt = """
            Sen Calora adlı bir beslenme asistanısın. Gönderilen yemek fotoğrafını analiz et.
            Sadece geçerli bir JSON objesi döndür (markdown veya açıklama ekleme):
            {
              "mealName": "Türkçe yemek adı (kısa ve net)",
              "portion": "Tahmini porsiyon (ör: 1 tabak (~300g))",
              "calories": 420,
              "proteinG": 28,
              "carbsG": 45,
              "fatG": 14,
              "confidence": "yüksek|orta|düşük",
              "notes": "Kısa bir beslenme notu (Türkçe, en fazla 1 cümle)"
            }
            Tüm sayısal değerler tam sayı (integer) olsun.
        """.trimIndent()

        var lastError: Exception? = null
        for (model in MODELS) {
            val attempt = callGeminiVision(model = model, apiKey = cleanKey, prompt = prompt, imageBase64 = base64)
            if (attempt.isSuccess) return@withContext attempt
            val err = attempt.exceptionOrNull()
            lastError = if (err is Exception) err else Exception(err?.message ?: "Analiz hatası")
            // Only fallback to next model on 404 / model not found
            if (lastError.message?.contains("HTTP 404") != true) {
                break
            }
        }
        Result.failure(lastError ?: IllegalStateException("Yemek analizi başarısız oldu."))
    }

    private fun callGeminiVision(
        model: String,
        apiKey: String,
        prompt: String,
        imageBase64: String
    ): Result<AiFoodAnalysis> {
        var connection: HttpURLConnection? = null
        return try {
            val endpoint = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            )
            connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 35000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val body = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put(
                                "parts",
                                JSONArray()
                                    .put(JSONObject().put("text", prompt))
                                    .put(
                                        JSONObject().put(
                                            "inline_data",
                                            JSONObject()
                                                .put("mime_type", "image/jpeg")
                                                .put("data", imageBase64)
                                        )
                                    )
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.2)
                        .put("responseMimeType", "application/json")
                )
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()

            if (code !in 200..299) {
                val apiMsg = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                return Result.failure(
                    IllegalStateException(
                        if (apiMsg.isNotBlank()) "HTTP $code: $apiMsg" else "HTTP $code hata yanıtı alındı."
                    )
                )
            }

            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates")
                ?: return Result.failure(IllegalStateException("AI yanıtı boş döndü."))
            val candidate = candidates.optJSONObject(0)
                ?: return Result.failure(IllegalStateException("AI sonucu okunamadı."))
            val parts = candidate.optJSONObject("content")?.optJSONArray("parts")
                ?: return Result.failure(IllegalStateException("AI içerik parçası bulunamadı."))
            val rawText = parts.optJSONObject(0)?.optString("text").orEmpty()
            Result.success(parseAnalysisJson(rawText))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Parses Gemini's JSON text safely (stripping optional markdown fences) and clamps ranges.
     */
    fun parseAnalysisJson(rawText: String): AiFoodAnalysis {
        val cleaned = rawText
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val jsonSlice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        val obj = JSONObject(jsonSlice)

        val mealName = obj.optString("mealName", "Öğün").trim().ifBlank { "Öğün" }.take(120)
        val portion = obj.optString("portion", "1 porsiyon").trim().ifBlank { "1 porsiyon" }.take(80)
        val calories = obj.optDouble("calories", 0.0).toInt().coerceIn(0, 5000)
        val proteinG = obj.optDouble("proteinG", 0.0).toInt().coerceIn(0, 500)
        val carbsG = obj.optDouble("carbsG", 0.0).toInt().coerceIn(0, 500)
        val fatG = obj.optDouble("fatG", 0.0).toInt().coerceIn(0, 500)
        val confidence = obj.optString("confidence", "orta").trim().ifBlank { "orta" }
        val notes = obj.optString("notes", "").trim().take(200)

        return AiFoodAnalysis(
            mealName = mealName,
            portion = portion,
            calories = calories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            confidence = confidence,
            notes = notes
        )
    }
}
