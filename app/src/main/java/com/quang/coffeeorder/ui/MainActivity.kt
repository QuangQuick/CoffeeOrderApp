package com.quang.coffeeorder.ui

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import androidx.activity.viewModels
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.User
import com.quang.coffeeorder.databinding.ActivityMainBinding
import com.quang.coffeeorder.domain.Account
import com.quang.coffeeorder.ui.auth.LoginFragment
import com.quang.coffeeorder.ui.auth.RegisterFragment

/**
 * Giao diện điều hướng mà Fragment và Account dùng để yêu cầu Activity chuyển màn hình,
 * giúp Fragment không phụ thuộc trực tiếp vào MainActivity.
 */
interface Navigator {
    /** Mở màn hình đăng ký. */
    fun showRegister()
    /** Quay lại màn hình trước. */
    fun back()
    /** Vào ứng dụng sau khi đăng nhập thành công. */
    fun enterApp(user: User)
    /**
     * Dựng thanh điều hướng dưới theo vai trò: menuRes là menu, firstItem là tab mở đầu,
     * factory trả về Fragment cho từng tab.
     */
    fun setupRoleNav(menuRes: Int, firstItem: Int, factory: (Int) -> Fragment?)
}

/** Activity duy nhất của ứng dụng: chứa thanh công cụ, vùng hiển thị Fragment và thanh điều hướng dưới. */
class MainActivity : AppCompatActivity(), Navigator {

    private lateinit var binding: ActivityMainBinding
    private val session: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        // Lần đầu mở app, hoặc tiến trình bị hệ thống giết (mất phiên đăng nhập) -> về màn hình đăng nhập
        val user = session.user
        if (savedInstanceState == null || user == null) {
            showLogin()
        } else {
            // Xoay màn hình: dựng lại thanh điều hướng theo vai trò
            Account.from(user).openHome(this)
        }
    }

    /** Về màn hình đăng nhập: ẩn thanh điều hướng, xóa ngăn xếp quay lại. */
    private fun showLogin() {
        binding.bottomNav.isVisible = false
        binding.toolbar.subtitle = null
        invalidateOptionsMenu()
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.commit { replace(R.id.container, LoginFragment()) }
    }

    /** Mở đăng ký và cho phép quay lại bằng nút Back. */
    override fun showRegister() {
        supportFragmentManager.commit {
            replace(R.id.container, RegisterFragment())
            addToBackStack(null)
        }
    }

    override fun back() {
        supportFragmentManager.popBackStack()
    }

    /** Lưu phiên đăng nhập rồi để lớp Account (đa hình) mở màn hình chính đúng vai trò. */
    override fun enterApp(user: User) {
        session.user = user
        invalidateOptionsMenu()
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        Account.from(user).openHome(this)
    }

    /** Xóa menu cũ, nạp menu theo vai trò và đổi Fragment khi chọn tab. */
    override fun setupRoleNav(menuRes: Int, firstItem: Int, factory: (Int) -> Fragment?) {
        val nav = binding.bottomNav
        nav.menu.clear()
        nav.inflateMenu(menuRes)
        nav.isVisible = true
        binding.toolbar.subtitle = session.user?.let { "${it.fullName} · ${Account.from(it).roleTitle}" }
        nav.setOnItemSelectedListener { item ->
            val fragment = factory(item.itemId)
            if (fragment != null) {
                supportFragmentManager.commit { replace(R.id.container, fragment) }
                supportActionBar?.title = item.title
                true
            } else {
                false
            }
        }
        nav.selectedItemId = firstItem
    }

    /** Nạp menu thanh công cụ (nút Đăng xuất). */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_toolbar, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.action_logout)?.isVisible = session.user != null
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) {
            confirm("Bạn muốn đăng xuất?", "Đăng xuất") { logout() }
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    /** Đăng xuất: xóa phiên, giỏ hàng và về màn hình đăng nhập. */
    private fun logout() {
        session.logout()
        showLogin()
    }
}
