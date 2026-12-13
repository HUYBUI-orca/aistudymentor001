package com.assignment.aistudymentor.ui.auth

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.databinding.ActivityRegisterBinding
import com.assignment.aistudymentor.util.PasswordRules
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var b: ActivityRegisterBinding
    private val repo = AuthRepository()

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Handle System Windows Insets for Back Button & Soft Keyboard
        ViewCompat.setOnApplyWindowInsetsListener(b.rootRegisterContainer) { _, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val imeInset = insets.getInsets(WindowInsetsCompat.Type.ime() or WindowInsetsCompat.Type.systemBars())

            val lp = b.btnBack.layoutParams as android.widget.RelativeLayout.LayoutParams
            lp.topMargin = statusBarInset.top + (12 * resources.displayMetrics.density).toInt()
            b.btnBack.layoutParams = lp

            val pad24 = (24 * resources.displayMetrics.density).toInt()
            b.layoutRegisterContent.setPadding(
                pad24,
                (8 * resources.displayMetrics.density).toInt(),
                pad24,
                imeInset.bottom + pad24
            )
            insets
        }

        // Dismiss keyboard when tapping empty area outside input fields
        b.rootRegister.setOnTouchListener { _, _ ->
            hideKeyboard()
            false
        }

        b.btnBack.setOnClickListener {
            hideKeyboard()
            onBackPressedDispatcher.onBackPressed()
        }

        // Cập nhật thanh độ mạnh ngay khi người dùng gõ
        b.edtPassword.doAfterTextChanged { text ->
            val p = text?.toString().orEmpty()
            b.barStrength.progress = PasswordRules.strength(p)
            b.txtStrength.text = PasswordRules.problemWith(p) ?: "Mật khẩu đạt yêu cầu"
        }

        b.btnRegister.setOnClickListener {
            hideKeyboard()
            doRegister()
        }
    }

    private fun doRegister() {
        val email = b.edtEmail.text.toString().trim()
        val password = b.edtPassword.text.toString()
        val confirm = b.edtConfirm.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.edtEmail.error = "Email không hợp lệ"
            return
        }
        PasswordRules.problemWith(password)?.let {
            b.edtPassword.error = it
            return
        }
        if (password != confirm) {
            b.edtConfirm.error = "Hai mật khẩu không khớp"
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            repo.register(email, password)
                .onSuccess {
                    startActivity(Intent(this@RegisterActivity, OnboardingActivity::class.java))
                    finish()
                }
                .onFailure {
                    Toast.makeText(this@RegisterActivity, friendly(it), Toast.LENGTH_LONG).show()
                }
            setLoading(false)
        }
    }

    private fun setLoading(loading: Boolean) {
        b.progress.isVisible = loading
        b.btnRegister.isEnabled = !loading
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { view ->
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }

    private fun friendly(e: Throwable): String = when (e) {
        is FirebaseAuthUserCollisionException -> "Email này đã được đăng ký"
        is FirebaseAuthWeakPasswordException -> "Mật khẩu quá yếu"
        is FirebaseNetworkException -> "Không có kết nối mạng"
        else -> "Đăng ký thất bại: " + (e.message ?: "")
    }
}