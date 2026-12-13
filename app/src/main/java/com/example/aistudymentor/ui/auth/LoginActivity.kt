package com.assignment.aistudymentor.ui.auth

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.databinding.ActivityLoginBinding
import com.assignment.aistudymentor.ui.MainActivity
import com.google.firebase.FirebaseNetworkException
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityLoginBinding
    private val repo = AuthRepository()

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Handle Window Insets for Status Bar and IME (Soft Keyboard)
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.rootLogin) { _, insets ->
            val sysInsets = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or androidx.core.view.WindowInsetsCompat.Type.ime())
            val pad24 = (24 * resources.displayMetrics.density).toInt()
            b.layoutLoginContent.setPadding(
                pad24,
                sysInsets.top + pad24,
                pad24,
                sysInsets.bottom + pad24
            )
            insets
        }

        // Dismiss keyboard on tapping empty area outside input fields
        b.rootLogin.setOnTouchListener { _, _ ->
            hideKeyboard()
            false
        }

        b.btnLogin.setOnClickListener {
            hideKeyboard()
            doLogin()
        }

        b.txtGoRegister.setOnClickListener {
            hideKeyboard()
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        if (repo.currentUid != null) goMain()
    }

    private fun doLogin() {
        val email = b.edtEmail.text.toString().trim()
        val password = b.edtPassword.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.edtEmail.error = "Email không hợp lệ"
            return
        }
        if (password.isEmpty()) {
            b.edtPassword.error = "Chưa nhập mật khẩu"
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            repo.login(email, password)
                .onSuccess { goMain() }
                .onFailure {
                    Toast.makeText(this@LoginActivity, friendly(it), Toast.LENGTH_LONG).show()
                }
            setLoading(false)
        }
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun setLoading(loading: Boolean) {
        b.progress.isVisible = loading
        b.btnLogin.isEnabled = !loading
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { view ->
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }

    private fun friendly(e: Throwable): String = when (e) {
        is FirebaseNetworkException -> "Không có kết nối mạng"
        else -> "Email hoặc mật khẩu không đúng"
    }
}