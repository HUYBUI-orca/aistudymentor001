package com.assignment.aistudymentor.ui.ask

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.assignment.aistudymentor.R
import com.assignment.aistudymentor.ai.AiRepository
import com.assignment.aistudymentor.ai.AiStats
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.data.QuestionRepository
import com.assignment.aistudymentor.databinding.FragmentAskBinding
import com.assignment.aistudymentor.model.Question
import com.assignment.aistudymentor.model.UserProfile
import com.assignment.aistudymentor.util.Hashing
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class AskFragment : Fragment(R.layout.fragment_ask) {

    private var _b: FragmentAskBinding? = null
    private val b get() = _b!!

    private val authRepo = AuthRepository()
    private val aiRepo = AiRepository()
    private var profile: UserProfile = UserProfile()

    private val chatAdapter = ChatAdapter()
    private val messageList = mutableListOf<ChatMessage>()
    private var selectedImage: Uri? = null

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImage = uri
            b.imgPreview.setImageURI(uri)
            b.flImagePreview.isVisible = true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentAskBinding.bind(view)

        // Handle System Windows Insets for IME / Keyboard and System Navigation Bars
        ViewCompat.setOnApplyWindowInsetsListener(b.rootAsk) { _, insets ->
            val imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime() or WindowInsetsCompat.Type.systemBars())
            b.layoutInputArea.setPadding(
                b.layoutInputArea.paddingLeft,
                b.layoutInputArea.paddingTop,
                b.layoutInputArea.paddingRight,
                imeInsets.bottom
            )
            insets
        }

        b.recyclerChat.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        b.recyclerChat.adapter = chatAdapter

        viewLifecycleOwner.lifecycleScope.launch {
            profile = authRepo.profile() ?: UserProfile()
        }

        b.btnAsk.setOnClickListener { ask() }

        b.btnPickImage.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        b.btnClearImage.setOnClickListener {
            clearSelectedImage()
        }
    }

    private fun ask() {
        val text = b.edtQuestion.text.toString().trim()
        val image = selectedImage

        if (text.length < 5 && image == null) {
            b.edtQuestion.error = "Vui lòng nhập câu hỏi hoặc đính kèm ảnh bài tập"
            return
        }

        val uid = authRepo.currentUid ?: return
        val questionRepo = QuestionRepository(uid)
        val userText = if (text.isNotBlank()) text else "(hỏi bằng ảnh)"

        // Add user message to UI
        val userMsg = ChatMessage(text = userText, imageUri = image, isUser = true)
        messageList.add(userMsg)

        // Add AI loading message to UI
        val loadingMsg = ChatMessage(text = "", isUser = false, isLoading = true)
        messageList.add(loadingMsg)

        chatAdapter.submitList(messageList.toList()) {
            b.recyclerChat.smoothScrollToPosition(messageList.size - 1)
        }

        b.edtQuestion.setText("")
        clearSelectedImage()

        if (image != null) {
            viewLifecycleOwner.lifecycleScope.launch {
                AiStats.apiCalls++
                aiRepo.askWithImage(requireContext(), profile, text.ifBlank { "Giải bài tập trong ảnh này giúp em." }, image)
                    .onSuccess { answer ->
                        replaceLoadingMessage(
                            ChatMessage(
                                text = answer.full,
                                isUser = false,
                                subject = answer.subject
                            )
                        )
                        questionRepo.save(
                            Question(
                                text = userText,
                                subject = answer.subject,
                                answer = answer.full,
                                hash = ""
                            )
                        )
                    }
                    .onFailure { error ->
                        replaceLoadingMessage(
                            ChatMessage(
                                text = error.message ?: "Đã xảy ra lỗi khi gửi ảnh.",
                                isUser = false
                            )
                        )
                    }
            }
            return
        }

        val hash = Hashing.of(text)

        viewLifecycleOwner.lifecycleScope.launch {
            val cached = questionRepo.findByHash(hash)
            if (cached != null) {
                Log.d("AiCost", "CACHE HIT - khong goi API")
                AiStats.cacheHits++

                val cacheDate = DateFormat.getDateInstance().format(Date(cached.createdAt))
                replaceLoadingMessage(
                    ChatMessage(
                        text = cached.answer,
                        isUser = false,
                        subject = cached.subject,
                        statusMessage = "Lấy từ bộ nhớ ngày $cacheDate"
                    )
                )
                return@launch
            }

            Log.d("AiCost", "CACHE MISS - goi API")
            AiStats.apiCalls++

            aiRepo.ask(profile, text)
                .onSuccess { answer ->
                    replaceLoadingMessage(
                        ChatMessage(
                            text = answer.full,
                            isUser = false,
                            subject = answer.subject
                        )
                    )
                    questionRepo.save(
                        Question(
                            text = text,
                            subject = answer.subject,
                            answer = answer.full,
                            hash = hash
                        )
                    )
                }
                .onFailure { error ->
                    replaceLoadingMessage(
                        ChatMessage(
                            text = error.message ?: "Không nhận được phản hồi từ AI.",
                            isUser = false
                        )
                    )
                }
        }
    }

    private fun replaceLoadingMessage(newMsg: ChatMessage) {
        val index = messageList.indexOfLast { !it.isUser && it.isLoading }
        if (index != -1) {
            messageList[index] = newMsg
        } else {
            messageList.add(newMsg)
        }
        chatAdapter.submitList(messageList.toList()) {
            b.recyclerChat.smoothScrollToPosition(messageList.size - 1)
        }
    }

    private fun clearSelectedImage() {
        selectedImage = null
        b.flImagePreview.isVisible = false
        b.imgPreview.setImageURI(null)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}