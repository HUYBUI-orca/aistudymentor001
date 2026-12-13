package com.assignment.aistudymentor.ui.quiz

import android.os.Bundle
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.assignment.aistudymentor.R
import com.assignment.aistudymentor.ai.AiRepository
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.data.QuestionRepository
import com.assignment.aistudymentor.data.QuizRepository
import com.assignment.aistudymentor.databinding.ActivityQuizBinding
import com.assignment.aistudymentor.model.QuizItem
import com.assignment.aistudymentor.model.QuizResult
import com.assignment.aistudymentor.model.QuizSet
import kotlinx.coroutines.launch

class QuizActivity : AppCompatActivity() {

    private lateinit var b: ActivityQuizBinding
    private val authRepo = AuthRepository()
    private val aiRepo   = AiRepository()

    private var quiz: QuizSet = QuizSet()
    private var subject  = "Toán"
    private var index    = 0
    private var correct  = 0
    private var answered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(b.root)

        subject = intent.getStringExtra("subject") ?: "Toán"
        title = "Quiz " + subject

        b.btnNext.setOnClickListener { next() }

        loadQuiz()
    }

    private fun loadQuiz() {
        val uid = authRepo.currentUid ?: return

        b.progress.isVisible = true
        lifecycleScope.launch {
            // Lấy vài câu gần đây cùng môn để AI ra đề sát với thứ học sinh đang học
            val recent = QuestionRepository(uid).recent(20)
                .filter { it.subject == subject }
                .take(5)
                .map { it.text }

            aiRepo.generateQuiz(subject, recent)
                .onSuccess {
                    quiz = it
                    b.progress.isVisible = false
                    showQuestion()
                }
                .onFailure {
                    b.progress.isVisible = false
                    Toast.makeText(this@QuizActivity, it.message ?: "Không thể tạo quiz cho môn học này.", Toast.LENGTH_LONG).show()
                    finish()
                }
        }
    }

    private fun showQuestion() {
        val item = quiz.questions[index]
        answered = false

        b.txtProgress.text  = "Câu " + (index + 1) + " / " + quiz.questions.size
        b.txtQuestion.text  = item.question
        b.txtFeedback.isVisible = false
        b.btnNext.isVisible = false

        b.radioGroup.setOnCheckedChangeListener(null)   // gỡ listener cũ trước khi dựng lại
        b.radioGroup.removeAllViews()

        item.options.forEachIndexed { i, option ->
            b.radioGroup.addView(RadioButton(this).apply {
                text = option
                id   = i
                textSize = 16f
                setPadding(8, 14, 8, 14)
            })
        }

        b.radioGroup.setOnCheckedChangeListener { _, checkedId ->
            // Chặn đổi đáp án sau khi đã chấm, nếu không điểm sẽ cộng nhiều lần
            if (answered) return@setOnCheckedChangeListener
            answered = true
            check(item, checkedId)
        }
    }

    private fun check(item: QuizItem, chosen: Int) {
        val isRight = chosen == item.answerIndex
        if (isRight) correct++

        // Phản hồi ngay — đúng yêu cầu "Instant feedback after each attempt"
        b.txtFeedback.isVisible = true
        b.txtFeedback.text = if (isRight)
            "Chính xác. " + item.explanation
        else
            "Chưa đúng. Đáp án là: " + item.options[item.answerIndex] +
                    "\n" + item.explanation

        b.txtFeedback.setBackgroundColor(
            ContextCompat.getColor(this, if (isRight) R.color.right_bg else R.color.wrong_bg)
        )
        b.btnNext.isVisible = true
        b.btnNext.text = if (index == quiz.questions.size - 1) "Xem kết quả" else "Câu tiếp theo"
    }

    private fun next() {
        if (index < quiz.questions.size - 1) {
            index++
            showQuestion()
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        val uid = authRepo.currentUid ?: return
        val total = quiz.questions.size

        lifecycleScope.launch {
            QuizRepository(uid).saveResult(
                QuizResult(subject = subject, total = total, correct = correct)
            )

            AlertDialog.Builder(this@QuizActivity)
                .setTitle("Kết quả")
                .setMessage("Đúng " + correct + " / " + total +
                        " (" + (correct * 100 / total) + "%)")
                .setPositiveButton("Đóng") { _, _ -> finish() }
                .setCancelable(false)
                .show()
        }
    }
}