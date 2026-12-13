package com.assignment.aistudymentor.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.assignment.aistudymentor.R
import com.assignment.aistudymentor.ai.AiStats
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.data.QuestionRepository
import com.assignment.aistudymentor.data.QuizRepository
import com.assignment.aistudymentor.databinding.FragmentDashboardBinding
import com.assignment.aistudymentor.databinding.ItemBarBinding
import com.assignment.aistudymentor.model.Progress
import com.assignment.aistudymentor.model.ProgressCalculator
import com.assignment.aistudymentor.ui.quiz.QuizActivity
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {

    private var _b: FragmentDashboardBinding? = null
    private val b get() = _b!!

    private val authRepo = AuthRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentDashboardBinding.bind(view)

        b.btnStartQuiz.setOnClickListener {
            val checkedId = b.chipGroupSubjects.checkedChipId
            if (checkedId == View.NO_ID) {
                Toast.makeText(requireContext(), "Vui lòng chọn môn học để làm quiz!", Toast.LENGTH_SHORT).show()
            } else {
                val selectedChip = b.chipGroupSubjects.findViewById<Chip>(checkedId)
                val selectedSubject = selectedChip?.text?.toString() ?: "Toán"
                startActivity(
                    Intent(requireContext(), QuizActivity::class.java)
                        .putExtra("subject", selectedSubject)
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) load()
    }

    private fun load() {
        val uid = authRepo.currentUid ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            val questions = QuestionRepository(uid).recent()
            val quizzes   = QuizRepository(uid).all()
            val p = ProgressCalculator.compute(questions, quizzes)

            render(p)
        }
    }

    private fun render(p: Progress) {
        b.txtTotal.text = p.totalQuestions.toString()

        b.txtAccuracy.text = if (p.quizAccuracy < 0)
            "Chưa làm quiz nào"
        else
            "Tỉ lệ đúng khi làm quiz: " + p.quizAccuracy + "%"

        // Số liệu tiết kiệm chi phí — đưa thẳng vào báo cáo
        b.txtSaving.text = if (AiStats.total == 0) ""
        else "Phiên này đã tiết kiệm " + AiStats.savedPercent + "% lượt gọi AI (" +
                AiStats.cacheHits + "/" + AiStats.total + ")"

        renderChart(p)
        renderInsights(p)
    }

    // Biểu đồ cột không cần thư viện: một View có layout_weight tỉ lệ với số liệu
    private fun renderChart(p: Progress) {
        b.chartContainer.removeAllViews()
        val max = p.bySubject.maxOfOrNull { it.second } ?: return

        p.bySubject.take(5).forEach { (subject, count) ->
            val row = ItemBarBinding.inflate(layoutInflater, b.chartContainer, false)
            row.txtLabel.text = subject
            row.txtValue.text = count.toString()

            row.viewBar.layoutParams = LinearLayout.LayoutParams(
                0, dp(18), count.toFloat() / max
            )
            b.chartContainer.addView(row.root)
        }
    }

    private fun renderInsights(p: Progress) {
        b.insightContainer.removeAllViews()

        ProgressCalculator.insights(p).forEach { line ->
            b.insightContainer.addView(TextView(requireContext()).apply {
                text = "• " + line
                setPadding(0, dp(4), 0, dp(4))
            })
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}