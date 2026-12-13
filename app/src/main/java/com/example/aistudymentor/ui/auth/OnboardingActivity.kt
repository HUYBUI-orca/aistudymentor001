package com.assignment.aistudymentor.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.databinding.ActivityOnboardingBinding
import com.assignment.aistudymentor.ui.MainActivity
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class OnboardingActivity : AppCompatActivity() {

    private lateinit var b: ActivityOnboardingBinding
    private val repo = AuthRepository()

    private val levels = listOf("Trung học cơ sở", "Trung học phổ thông", "Đại học")
    private val styles = listOf("Ngắn gọn", "Chi tiết", "Từng bước")
    private val allSubjects = listOf(
        "Toán", "Lý", "Hóa", "Sinh", "Lập trình", "Lịch sử", "Ngoại ngữ"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Handle Status Bar & Camera Cutout System Insets to prevent title overlap
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.rootOnboarding) { _, insets ->
            val sysInsets = insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars() or androidx.core.view.WindowInsetsCompat.Type.displayCutout()
            )
            val pad24 = (24 * resources.displayMetrics.density).toInt()
            b.layoutOnboardingContent.setPadding(
                pad24,
                sysInsets.top + pad24,
                pad24,
                sysInsets.bottom + pad24
            )
            insets
        }

        b.spLevel.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, levels
        )
        b.spStyle.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, styles
        )

        // Dựng chip từ danh sách môn, không viết cứng trong XML
        allSubjects.forEach { name ->
            b.chipSubjects.addView(Chip(this).apply {
                text = name
                isCheckable = true
            })
        }

        b.btnContinue.setOnClickListener { save() }
    }

    private fun save() {
        val chosen = allSubjects.filterIndexed { i, _ ->
            (b.chipSubjects.getChildAt(i) as Chip).isChecked
        }

        if (chosen.isEmpty()) {
            Toast.makeText(this, "Chọn ít nhất 1 môn", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            repo.saveOnboarding(
                level    = levels[b.spLevel.selectedItemPosition],
                subjects = chosen,
                style    = styles[b.spStyle.selectedItemPosition]
            ).onSuccess {
                startActivity(Intent(this@OnboardingActivity, MainActivity::class.java))
                // Đóng cả chồng màn hình phía sau để nút Back không quay lại màn đăng ký
                finishAffinity()
            }.onFailure {
                Toast.makeText(this@OnboardingActivity,
                    "Không lưu được: " + (it.message ?: ""), Toast.LENGTH_LONG).show()
            }
            setLoading(false)
        }
    }

    private fun setLoading(loading: Boolean) {
        b.progress.isVisible      = loading
        b.btnContinue.isEnabled   = !loading
    }
}