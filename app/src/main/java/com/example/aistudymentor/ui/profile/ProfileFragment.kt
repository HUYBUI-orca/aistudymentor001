package com.assignment.aistudymentor.ui.profile

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.assignment.aistudymentor.R
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.databinding.FragmentProfileBinding
import com.assignment.aistudymentor.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!

    private val authRepo = AuthRepository()
    private var currentProfile: UserProfile? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentProfileBinding.bind(view)

        loadProfile()

        b.btnEditProfile.setOnClickListener {
            showEditPersonalDialog()
        }

        b.btnEditAcademic.setOnClickListener {
            showEditAcademicDialog()
        }
    }

    private fun loadProfile() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        val email = currentUser?.email ?: "student@aistudy.com"
        b.txtProfileEmail.text = email

        viewLifecycleOwner.lifecycleScope.launch {
            currentProfile = authRepo.profile()
            val p = currentProfile
            if (p != null) {
                b.txtProfileName.text = if (p.fullName.isNotBlank()) p.fullName else email.substringBefore("@").replaceFirstChar { it.uppercase() }
                b.txtFullName.text = if (p.fullName.isNotBlank()) p.fullName else "Chưa cập nhật"
                b.txtPhone.text = if (p.phone.isNotBlank()) p.phone else "Chưa cập nhật"
                b.txtAge.text = if (p.age > 0) "${p.age} tuổi" else "Chưa cập nhật"

                b.txtLevel.text = p.level.ifBlank { "Chưa cập nhật" }
                b.txtSubjects.text = if (p.subjects.isNotEmpty()) p.subjects.joinToString(", ") else "Chưa cập nhật"
                b.txtStyle.text = p.style.ifBlank { "Từng bước" }
            } else {
                b.txtProfileName.text = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                b.txtFullName.text = "Chưa cập nhật"
                b.txtPhone.text = "Chưa cập nhật"
                b.txtAge.text = "Chưa cập nhật"
                b.txtLevel.text = "Chưa cập nhật"
                b.txtSubjects.text = "Chưa cập nhật"
                b.txtStyle.text = "Chưa cập nhật"
            }
        }
    }

    private fun showEditPersonalDialog() {
        val context = requireContext()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, 0)
        }

        val edtName = EditText(context).apply {
            hint = "Họ và tên"
            setText(currentProfile?.fullName ?: "")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        }
        val edtPhone = EditText(context).apply {
            hint = "Số điện thoại"
            setText(currentProfile?.phone ?: "")
            inputType = InputType.TYPE_CLASS_PHONE
        }
        val edtAge = EditText(context).apply {
            hint = "Tuổi"
            setText(if ((currentProfile?.age ?: 0) > 0) currentProfile?.age.toString() else "")
            inputType = InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(edtName)
        layout.addView(edtPhone)
        layout.addView(edtAge)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Chỉnh sửa thông tin cá nhân")
            .setView(layout)
            .setPositiveButton("Lưu", null)
            .setNegativeButton("Hủy", null)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = edtName.text.toString().trim()
            val phone = edtPhone.text.toString().trim()
            val ageStr = edtAge.text.toString().trim()

            if (name.isBlank()) {
                edtName.error = "Họ và tên không được để trống"
                return@setOnClickListener
            }

            if (phone.isBlank() || !phone.matches(Regex("^[0-9+\\s-]{8,15}$"))) {
                edtPhone.error = "Số điện thoại không hợp lệ"
                return@setOnClickListener
            }

            val ageInt = ageStr.toIntOrNull()
            if (ageInt == null || ageInt <= 0) {
                edtAge.error = "Tuổi phải là số nguyên dương"
                return@setOnClickListener
            }

            dialog.dismiss()
            savePersonalInfo(name, phone, ageInt)
        }
    }

    private fun savePersonalInfo(name: String, phone: String, age: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            authRepo.updatePersonalInfo(name, phone, age)
                .onSuccess {
                    Toast.makeText(requireContext(), "Cập nhật thông tin thành công!", Toast.LENGTH_SHORT).show()
                    loadProfile()
                }
                .onFailure {
                    Toast.makeText(requireContext(), "Lỗi: " + (it.message ?: ""), Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun showEditAcademicDialog() {
        val levels = arrayOf("Trung học cơ sở", "Trung học phổ thông", "Đại học")
        val styles = arrayOf("Ngắn gọn", "Từng bước", "Chi tiết")

        var selectedLevel = currentProfile?.level ?: levels[1]
        var selectedStyle = currentProfile?.style ?: styles[1]

        val levelIndex = levels.indexOf(selectedLevel).coerceAtLeast(0)

        AlertDialog.Builder(requireContext())
            .setTitle("Chọn cấp học của bạn")
            .setSingleChoiceItems(levels, levelIndex) { _, which ->
                selectedLevel = levels[which]
            }
            .setPositiveButton("Tiếp theo") { _, _ ->
                val styleIndex = styles.indexOf(selectedStyle).coerceAtLeast(0)
                AlertDialog.Builder(requireContext())
                    .setTitle("Chọn phong cách giải thích")
                    .setSingleChoiceItems(styles, styleIndex) { _, which ->
                        selectedStyle = styles[which]
                    }
                    .setPositiveButton("Lưu") { _, _ ->
                        saveAcademicInfo(selectedLevel, selectedStyle)
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun saveAcademicInfo(level: String, style: String) {
        val subjects = currentProfile?.subjects ?: listOf("Toán", "Vật Lý", "Hóa Học")
        viewLifecycleOwner.lifecycleScope.launch {
            authRepo.saveOnboarding(level, subjects, style)
                .onSuccess {
                    Toast.makeText(requireContext(), "Cập nhật thông tin học tập thành công!", Toast.LENGTH_SHORT).show()
                    loadProfile()
                }
                .onFailure {
                    Toast.makeText(requireContext(), "Lỗi: " + (it.message ?: ""), Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}