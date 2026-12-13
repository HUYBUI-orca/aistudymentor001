package com.assignment.aistudymentor.ai

import com.assignment.aistudymentor.model.UserProfile

object PromptBuilder {

    fun forQuestion(profile: UserProfile, question: String): String = """
        Bạn là gia sư cho học sinh ${profile.level}.
        Phong cách giải thích mong muốn: ${profile.style}.
        Dùng từ ngữ phù hợp với cấp học này, tránh thuật ngữ không cần thiết.

        Trả lời theo đúng bố cục sau, giữ nguyên các tiêu đề viết hoa:

        MÔN: (một trong: Toán, Lý, Hóa, Sinh, Lập trình, Lịch sử, Ngoại ngữ, Khác)
        ĐỘ KHÓ: (Dễ hoặc Trung bình hoặc Khó)
        TRẢ LỜI:
        (câu trả lời chính, rõ ràng)
        CÁC BƯỚC:
        (nếu là bài tập cần tính toán thì trình bày từng bước và nêu công thức dùng;
         nếu không phải bài tập thì ghi: không áp dụng)
        Ý CHÍNH CẦN NHỚ:
        (2 đến 3 gạch đầu dòng)
        LỖI THƯỜNG GẶP:
        (1 đến 2 gạch đầu dòng về lỗi học sinh hay mắc ở dạng bài này)

        Nếu câu hỏi không thuộc phạm vi học tập, chỉ trả lời hai dòng:
        MÔN: Khác
        TRẢ LỜI: Mình chỉ hỗ trợ các câu hỏi học tập.

        Câu hỏi của học sinh:
        $question
    """.trimIndent()

    fun forQuiz(subject: String, recentQuestions: List<String>): String {
        val contextInfo = if (recentQuestions.isNotEmpty()) {
            "Dựa trên các câu hỏi gần đây của học sinh về môn $subject:\n" +
                    recentQuestions.joinToString("\n") { "- " + it }
        } else {
            "Tạo 5 câu hỏi trắc nghiệm ôn tập cho môn học: $subject."
        }

        return """
        $contextInfo

        Hãy tạo 5 câu trắc nghiệm ôn tập môn $subject, mỗi câu có 4 lựa chọn (với answerIndex từ 0 đến 3).

        CHỈ trả về JSON hợp lệ theo đúng cấu trúc dưới đây.
        Không kèm lời dẫn, không kèm dấu backtick, không kèm bất kỳ chữ nào khác.

        {"questions":[{"question":"nội dung","options":["A","B","C","D"],
         "answerIndex":0,"explanation":"giải thích ngắn"}]}
    """.trimIndent()
    }
}