package com.assignment.aistudymentor.ui.history

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.assignment.aistudymentor.R
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.data.QuestionRepository
import com.assignment.aistudymentor.databinding.FragmentHistoryBinding
import com.assignment.aistudymentor.model.Question
import com.assignment.aistudymentor.util.Hashing
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class HistoryFragment : Fragment(R.layout.fragment_history) {

    private var _b: FragmentHistoryBinding? = null
    private val b get() = _b!!

    private val authRepo = AuthRepository()
    private var repo: QuestionRepository? = null

    private lateinit var adapter: QuestionAdapter

    private var all: List<Question> = emptyList()   // dữ liệu gốc, không đụng tới
    private var subjectFilter: String? = null

    private var onlyBookmarked = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentHistoryBinding.bind(view)

        val uid = authRepo.currentUid ?: return
        repo = QuestionRepository(uid)

        adapter = QuestionAdapter(
            onBookmark = { q -> toggleBookmark(q) },
            onOpen     = { q -> showAnswer(q) }
        )

        b.recycler.layoutManager = LinearLayoutManager(requireContext())
        b.recycler.adapter = adapter

        b.edtSearch.doAfterTextChanged { applyFilters() }

        load()
    }

    // Tải lại mỗi lần quay về tab này, để câu vừa hỏi xuất hiện ngay
    override fun onResume() {
        super.onResume()
        if (_b != null) load()
    }

    private fun load() {
        viewLifecycleOwner.lifecycleScope.launch {
            all = repo?.recent() ?: emptyList()
            buildSubjectChips()
            applyFilters()
        }
    }

    private fun buildSubjectChips() {
        b.chipSubjects.removeAllViews()

        b.chipSubjects.addView(Chip(requireContext()).apply {
            text = "★ Đã đánh dấu (" + all.count { it.bookmarked } + ")"
            isCheckable = true
            isChecked = onlyBookmarked
            setOnClickListener {
                onlyBookmarked = isChecked
                applyFilters()
            }
        })


        // Dựng chip từ chính dữ liệu, không viết cứng danh sách môn
        all.map { it.subject }.distinct().sorted().forEach { name ->
            val count = all.count { it.subject == name }
            b.chipSubjects.addView(Chip(requireContext()).apply {
                text = name + " (" + count + ")"
                isCheckable = true
                isChecked = (subjectFilter == name)
                setOnClickListener {
                    subjectFilter = if (isChecked) name else null
                    applyFilters()
                }
            })
        }
    }

    private fun applyFilters() {
        // Dùng lại đúng hàm chuẩn hóa đã viết ở bước 14 -> tìm được cả khi gõ không dấu
        val term = Hashing.normalize(b.edtSearch.text.toString())

        val shown = all.filter { q ->
            val matchText = term.isEmpty() ||
                    Hashing.normalize(q.text).contains(term) ||
                    Hashing.normalize(q.answer).contains(term)

            val matchSubject = subjectFilter == null || q.subject == subjectFilter

            matchText && matchSubject

            val matchMark = !onlyBookmarked || q.bookmarked
            matchText && matchSubject && matchMark
        }



        adapter.submitList(shown)
        b.txtEmpty.isVisible = shown.isEmpty()
        b.txtCount.text = "Hiện " + shown.size + " / " + all.size + " câu hỏi"
    }

    private fun toggleBookmark(q: Question) {
        viewLifecycleOwner.lifecycleScope.launch {
            repo?.setBookmark(q.id, !q.bookmarked)
            // Cập nhật danh sách trong bộ nhớ rồi vẽ lại — không cần tải lại toàn bộ
            all = all.map { if (it.id == q.id) it.copy(bookmarked = !q.bookmarked) else it }
            applyFilters()
        }
    }

    private fun showAnswer(q: Question) {
        AlertDialog.Builder(requireContext())
            .setTitle(q.subject)
            .setMessage(q.answer)
            .setPositiveButton("Đóng", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}