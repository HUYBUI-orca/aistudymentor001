package com.assignment.aistudymentor.model

data class Progress(
    val totalQuestions: Int = 0,
    val bySubject: List<Pair<String, Int>> = emptyList(),  // đã sắp giảm dần
    val quizAccuracy: Int = -1,                           // -1 = chưa làm quiz nào
    val bookmarked: Int = 0,
    val daysActive: Int = 0
)

object ProgressCalculator {

    fun compute(questions: List<Question>, quizzes: List<QuizResult>): Progress {

        val bySubject = questions
            .groupingBy { it.subject }.eachCount()
            .toList().sortedByDescending { it.second }

        // Tính trên TỔNG số câu, không phải trung bình của các tỉ lệ phần trăm.
        // Hai cách cho kết quả khác nhau khi các bài quiz có số câu khác nhau.
        val totalAnswered = quizzes.sumOf { it.total }
        val accuracy = if (totalAnswered == 0) -1
        else quizzes.sumOf { it.correct } * 100 / totalAnswered

        val days = questions
            .map { it.createdAt / (24L * 60 * 60 * 1000) }
            .distinct().size

        return Progress(
            totalQuestions = questions.size,
            bySubject      = bySubject,
            quizAccuracy   = accuracy,
            bookmarked     = questions.count { it.bookmarked },
            daysActive     = days
        )
    }

    // Đề bài nêu ví dụ: "You frequently ask questions about algebra equations".
    // Sinh bằng quy tắc đơn giản — KHÔNG gọi AI. Xem ghi chú bên dưới.
    fun insights(p: Progress): List<String> {
        val out = mutableListOf<String>()

        p.bySubject.firstOrNull()?.let { (subject, count) ->
            if (count >= 3) out += "Em hỏi nhiều nhất về môn " + subject + " (" + count + " câu)."
        }

        when {
            p.quizAccuracy < 0   -> out += "Em chưa làm quiz nào. Thử một bài 5 câu để tự kiểm tra."
            p.quizAccuracy < 50  -> out += "Tỉ lệ đúng đang là " + p.quizAccuracy + "%. Xem lại các câu đã đánh dấu trước khi làm tiếp."
            p.quizAccuracy >= 80 -> out += "Tỉ lệ đúng " + p.quizAccuracy + "% — rất tốt. Thử chủ đề khó hơn."
        }

        if (p.bookmarked == 0 && p.totalQuestions >= 5)
            out += "Em chưa đánh dấu câu nào. Đánh dấu những lời giải hay để ôn lại sau."

        if (p.daysActive >= 3)
            out += "Em đã học " + p.daysActive + " ngày khác nhau. Giữ nhịp này nhé."

        return out
    }
}