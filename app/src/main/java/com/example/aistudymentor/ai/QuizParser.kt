package com.assignment.aistudymentor.ai

import com.assignment.aistudymentor.model.QuizSet
import com.google.gson.Gson

object QuizParser {

    fun parse(raw: String): Result<QuizSet> = try {

        // 1. Model rất hay bọc JSON trong ```json ... ``` dù đã dặn là không.
        //    Cắt lấy đoạn từ dấu { đầu tiên tới dấu } cuối cùng.
        val start = raw.indexOf('{')
        val end   = raw.lastIndexOf('}')
        if (start < 0 || end <= start) throw IllegalArgumentException("Không tìm thấy JSON")

        val set = Gson().fromJson(raw.substring(start, end + 1), QuizSet::class.java)

        // 2. Kiểm tra dữ liệu TRƯỚC khi tin. AI có thể trả answerIndex = 7,
        //    hoặc 3 lựa chọn thay vì 4. Không lọc là app tắt ngay trước mặt người chấm.
        val valid = set.questions.filter {
            it.question.isNotBlank() &&
                    it.options.size == 4 &&
                    it.answerIndex in 0..3
        }

        if (valid.isEmpty()) Result.failure(AiException("AI trả về quiz không hợp lệ. Thử lại."))
        else Result.success(QuizSet(valid))

    } catch (e: Exception) {
        Result.failure(AiException("Không đọc được dữ liệu quiz. Thử lại."))
    }
}