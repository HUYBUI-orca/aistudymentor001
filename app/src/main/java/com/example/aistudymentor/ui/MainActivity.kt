package com.assignment.aistudymentor.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import com.assignment.aistudymentor.R
import com.assignment.aistudymentor.data.AuthRepository
import com.assignment.aistudymentor.data.NotificationRepository
import com.assignment.aistudymentor.databinding.ActivityMainBinding
import com.assignment.aistudymentor.model.NotificationItem
import com.assignment.aistudymentor.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private var isNotifExpanded = false

    private val categoryTitles = arrayOf(
        "Nhắc nhở ôn tập các câu trả lời đã đánh dấu",
        "Thông báo lỗi lặp lại trong các câu hỏi tương tự",
        "Thông điệp động viên dựa trên hoạt động học tập",
        "Tóm tắt quá trình học tập hằng ngày hoặc hằng tuần"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Handle System Windows Insets for Status Bar padding on Toolbar
        ViewCompat.setOnApplyWindowInsetsListener(b.toolbar) { v, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.setPadding(v.paddingLeft, statusBarInset.top, v.paddingRight, v.paddingBottom)
            insets
        }

        // Handle System Windows Insets for Drawer Content Bottom Padding & Header Top Padding
        ViewCompat.setOnApplyWindowInsetsListener(b.drawerScrollView) { _, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout())
            val navBarInset = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            val headerLayout = findViewById<View>(R.id.layoutNavHeader)
            val pad20 = (20 * resources.displayMetrics.density).toInt()
            val pad24 = (24 * resources.displayMetrics.density).toInt()
            headerLayout?.setPadding(
                pad20,
                statusBarInset.top + pad24,
                pad20,
                pad24
            )

            b.drawerContentLayout.setPadding(
                0,
                0,
                0,
                navBarInset.bottom + (16 * resources.displayMetrics.density).toInt()
            )
            insets
        }

        val navHost = supportFragmentManager
            .findFragmentById(b.navHost.id) as NavHostFragment
        val navController = navHost.navController

        b.navigationView.setupWithNavController(navController)

        setupHeader()
        setupNotificationDrawerSection()

        // Handle Logout Button Click (Positioned directly below Section 3: Thông báo)
        b.btnNavLogout.setOnClickListener {
            hideKeyboard()
            b.drawerLayout.closeDrawer(GravityCompat.START)
            showLogoutConfirmationDialog()
        }

        // Automatically hide keyboard when drawer opens or slides
        b.drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerStateChanged(newState: Int) {
                if (newState == DrawerLayout.STATE_DRAGGING || newState == DrawerLayout.STATE_SETTLING) {
                    hideKeyboard()
                }
            }

            override fun onDrawerOpened(drawerView: View) {
                hideKeyboard()
                loadNotificationCounts()
            }
        })

        b.toolbar.setNavigationOnClickListener {
            hideKeyboard()
            b.drawerLayout.openDrawer(GravityCompat.START)
        }

        b.navigationView.setNavigationItemSelectedListener { item ->
            hideKeyboard()
            val handled = NavigationUI.onNavDestinationSelected(item, navController)
            if (handled) {
                b.drawerLayout.closeDrawer(GravityCompat.START)
            }
            handled
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            hideKeyboard()
            b.toolbar.title = when (destination.id) {
                R.id.askFragment -> "Hỏi bài AI"
                R.id.historyFragment -> "Lịch sử"
                R.id.dashboardFragment -> "Tiến độ học tập"
                R.id.profileFragment -> "Trang cá nhân"
                else -> destination.label ?: "AI Study Mentor"
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (b.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    b.drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun setupNotificationDrawerSection() {
        b.layoutNotifHeader.setOnClickListener {
            isNotifExpanded = !isNotifExpanded
            b.layoutNotifCategories.isVisible = isNotifExpanded
            b.imgNotifChevron.setImageResource(
                if (isNotifExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down
            )
        }

        b.btnNotifCat1.setOnClickListener { onCategoryClicked(0) }
        b.btnNotifCat2.setOnClickListener { onCategoryClicked(1) }
        b.btnNotifCat3.setOnClickListener { onCategoryClicked(2) }
        b.btnNotifCat4.setOnClickListener { onCategoryClicked(3) }

        loadNotificationCounts()
    }

    private fun loadNotificationCounts() {
        val uid = AuthRepository().currentUid ?: return
        lifecycleScope.launch {
            val list = NotificationRepository(uid).getNotifications()

            val count0 = list.count { it.category == 0 && !it.isRead }
            val count1 = list.count { it.category == 1 && !it.isRead }
            val count2 = list.count { it.category == 2 && !it.isRead }
            val count3 = list.count { it.category == 3 && !it.isRead }

            updateBadge(b.txtBadgeCat1, count0)
            updateBadge(b.txtBadgeCat2, count1)
            updateBadge(b.txtBadgeCat3, count2)
            updateBadge(b.txtBadgeCat4, count3)

            val total = count0 + count1 + count2 + count3
            updateBadge(b.txtTotalUnreadBadge, total)
        }
    }

    private fun updateBadge(badgeView: TextView, count: Int) {
        if (count > 0) {
            badgeView.text = count.toString()
            badgeView.isVisible = true
        } else {
            badgeView.isVisible = false
        }
    }

    private fun onCategoryClicked(category: Int) {
        val uid = AuthRepository().currentUid ?: return
        val catTitle = categoryTitles.getOrElse(category) { "Thông báo" }

        lifecycleScope.launch {
            val repo = NotificationRepository(uid)
            val list = repo.getNotifications().filter { it.category == category }

            if (list.isEmpty()) {
                Toast.makeText(this@MainActivity, "Chưa có thông báo mới cho mục này.", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val itemsText = list.map { "${it.title}\n${it.message}" }.toTypedArray()

            AlertDialog.Builder(this@MainActivity)
                .setTitle(catTitle)
                .setItems(itemsText, null)
                .setPositiveButton("Đóng") { _, _ ->
                    lifecycleScope.launch {
                        repo.markCategoryAsRead(category)
                        loadNotificationCounts()
                    }
                }
                .show()
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { view ->
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }

    private fun showLogoutConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Đăng xuất")
            .setMessage("Bạn có chắc chắn muốn đăng xuất không?")
            .setPositiveButton("Đăng xuất") { _, _ ->
                AuthRepository().logout()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun setupHeader() {
        val txtName = findViewById<TextView>(R.id.txtNavName)
        val txtEmail = findViewById<TextView>(R.id.txtNavEmail)

        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email ?: "student@aistudy.com"
        val name = email.substringBefore("@").replaceFirstChar { it.uppercase() }

        txtEmail?.text = email
        txtName?.text = name
    }
}