package com.assignment.aistudymentor.ai

import com.assignment.aistudymentor.BuildConfig
import com.assignment.aistudymentor.model.UserProfile
import com.assignment.aistudymentor.network.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import android.content.Context
import android.net.Uri
import android.util.Log
import com.assignment.aistudymentor.util.ImageUtils
import com.assignment.aistudymentor.model.QuizSet



class AiRepository {

    suspend fun ask(profile: UserProfile, question: String): Result<AiAnswer> =
        withContext(Dispatchers.IO) {
            try {
                val body = GeminiRequest(
                    contents = listOf(
                        Content(parts = listOf(
                            Part(text = PromptBuilder.forQuestion(profile, question))
                        ))
                    ),
                    generationConfig = GenerationConfig()
                )

                val res = AiClient.api.generate(
                    model  = AiClient.MODEL,
                    apiKey = BuildConfig.GEMINI_API_KEY,
                    body   = body
                )

                handleResponse(res)

            } catch (e: IOException) {
                // Không có mạng, DNS hỏng, hoặc quá thời gian chờ
                Result.failure(AiException("Mất kết nối mạng. Kiểm tra wifi rồi thử lại."))
            } catch (e: Exception) {
                Result.failure(AiException("Lỗi không xác định: " + (e.message ?: "")))
            }
        }

    // Tách riêng để bước 42 (hỏi bằng ảnh) dùng lại được, không phải chép đôi.
    internal fun handleResponse(res: Response<GeminiResponse>): Result<AiAnswer> {

        if (!res.isSuccessful) {
            val errorBody = res.errorBody()?.string() ?: ""
            val message = if (errorBody.contains("API_KEY_INVALID") || errorBody.contains("API key not valid")) {
                "Khóa API sai hoặc chưa được cấp quyền"
            } else {
                httpMessage(res.code())
            }
            return Result.failure(AiException(message))
        }

        val text = res.body()
            ?.candidates?.firstOrNull()
            ?.content?.parts?.firstOrNull()
            ?.text

        // Trường hợp dễ quên: HTTP 200 nhưng KHÔNG có nội dung.
        // Thường do bộ lọc nội dung chặn, hoặc maxOutputTokens quá nhỏ.
        if (text.isNullOrBlank()) {
            val reason = res.body()?.candidates?.firstOrNull()?.finishReason
            return Result.failure(AiException(
                "AI không trả lời được câu này" + (if (reason != null) " ($reason)" else "") +
                        ". Thử diễn đạt lại."
            ))
        }

        return Result.success(parse(text))
    }

    private fun httpMessage(code: Int): String = when (code) {
        400        -> "Yêu cầu không hợp lệ"
        401, 403   -> "Khóa API sai hoặc chưa được cấp quyền"
        404        -> "Không tìm thấy model. Kiểm tra lại hằng số MODEL."
        429        -> "Đã vượt hạn mức gọi AI. Chờ một lát rồi thử lại."
        in 500..599 -> "Máy chủ AI đang lỗi. Thử lại sau."
        else       -> "Lỗi HTTP " + code
    }

    // Tách bố cục cố định đã dặn trong prompt thành các trường riêng
    private fun parse(raw: String): AiAnswer {

        fun section(tag: String): String =
            Regex(tag + """:\s*(.*?)(?=\n[A-ZÀ-Ỹ ]{3,}:|$)""", RegexOption.DOT_MATCHES_ALL)
                .find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        return AiAnswer(
            subject    = section("MÔN").ifBlank { "Khác" },
            difficulty = section("ĐỘ KHÓ"),
            full       = raw.trim()
        )
    }
    suspend fun askWithImage(
        context: Context,
        profile: UserProfile,
        question: String,
        imageUri: Uri
    ): Result<AiAnswer> = withContext(Dispatchers.IO) {
        try {
            val bytes = ImageUtils.readScaledJpeg(context, imageUri)
            Log.d("AiCost", "Anh sau khi nen: " + bytes.size / 1024 + " KB")

            val promptText = PromptBuilder.forQuestion(
                profile,
                question.ifBlank { "Hãy đọc đề bài trong ảnh và giải giúp mình." }
            )

            val body = GeminiRequest(
                contents = listOf(
                    Content(parts = listOf(
                        Part(text = promptText),
                        Part(inlineData = InlineData(
                            mimeType = "image/jpeg",
                            data     = ImageUtils.toBase64(bytes)
                        ))
                    ))
                ),
                generationConfig = GenerationConfig()
            )

            val res = AiClient.api.generate(AiClient.MODEL, BuildConfig.GEMINI_API_KEY, body)
            handleResponse(res)

        } catch (e: IOException) {
            Result.failure(AiException("Mất kết nối mạng. Kiểm tra wifi rồi thử lại."))
        } catch (e: Exception) {
            Result.failure(AiException("Lỗi xử lý ảnh: " + (e.message ?: "")))
        }
    }

    suspend fun generateQuiz(subject: String, recent: List<String>): Result<QuizSet> =
        withContext(Dispatchers.IO) {
            try {
                val body = GeminiRequest(
                    contents = listOf(
                        Content(parts = listOf(
                            Part(text = PromptBuilder.forQuiz(subject, recent))
                        ))
                    ),
                    // temperature cao hơn một chút để 5 câu không quá giống nhau
                    generationConfig = GenerationConfig(temperature = 0.7f, maxOutputTokens = 2048)
                )

                val res = AiClient.api.generate(AiClient.MODEL, BuildConfig.GEMINI_API_KEY, body)

                if (!res.isSuccessful) {
                    return@withContext Result.failure(AiException("Lỗi HTTP " + res.code()))
                }

                val text = res.body()?.candidates?.firstOrNull()
                    ?.content?.parts?.firstOrNull()?.text

                if (text.isNullOrBlank()) Result.failure(AiException("AI không tạo được quiz."))
                else QuizParser.parse(text)

            } catch (e: IOException) {
                Result.failure(AiException("Mất kết nối mạng."))
            } catch (e: Exception) {
                Result.failure(AiException("Lỗi: " + (e.message ?: "")))
            }
        }


}