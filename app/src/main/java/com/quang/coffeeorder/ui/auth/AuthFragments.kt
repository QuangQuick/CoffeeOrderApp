package com.quang.coffeeorder.ui.auth

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.quang.coffeeorder.R
import com.quang.coffeeorder.databinding.FragmentLoginBinding
import com.quang.coffeeorder.databinding.FragmentRegisterBinding
import com.quang.coffeeorder.ui.AuthViewModel
import com.quang.coffeeorder.ui.Navigator
import com.quang.coffeeorder.ui.setTitle
import com.quang.coffeeorder.ui.toast
import kotlinx.coroutines.launch

/** Màn hình đăng nhập: kiểm tra đầu vào, gọi AuthViewModel.login rồi vào ứng dụng theo vai trò. */
class LoginFragment : Fragment(R.layout.fragment_login) {
    private val auth: AuthViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        setTitle("Cafe Order")
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentLoginBinding.bind(view)
        b.btnLogin.setOnClickListener {
            val username = b.etUsername.text.toString()
            val password = b.etPassword.text.toString()
            if (username.isBlank() || password.isBlank()) {
                b.tilPassword.error = "Nhập đủ tên đăng nhập và mật khẩu"
                return@setOnClickListener
            }
            viewLifecycleOwner.lifecycleScope.launch {
                val user = auth.login(username, password)
                if (user == null) {
                    b.tilPassword.error = "Sai tên đăng nhập hoặc mật khẩu"
                } else {
                    b.tilPassword.error = null
                    (requireActivity() as Navigator).enterApp(user)
                }
            }
        }
        b.btnGoRegister.setOnClickListener { (requireActivity() as Navigator).showRegister() }
    }
}

/** Màn hình đăng ký tài khoản khách hàng: kiểm tra họ tên, số điện thoại, tên đăng nhập và mật khẩu (≥ 6 ký tự). */
class RegisterFragment : Fragment(R.layout.fragment_register) {
    private val auth: AuthViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        setTitle("Đăng ký tài khoản")
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentRegisterBinding.bind(view)
        b.btnRegister.setOnClickListener {
            val name = b.etFullName.text.toString()
            val phone = b.etPhone.text.toString()
            val username = b.etUsername.text.toString()
            val password = b.etPassword.text.toString()
            b.tilFullName.error = if (name.isBlank()) "Bắt buộc" else null
            b.tilPhone.error = if (phone.isBlank()) "Bắt buộc" else null
            b.tilUsername.error = if (username.isBlank()) "Bắt buộc" else null
            b.tilPassword.error = if (password.length < 6) "Mật khẩu tối thiểu 6 ký tự" else null
            if (listOf(b.tilFullName, b.tilPhone, b.tilUsername, b.tilPassword).any { it.error != null }) return@setOnClickListener

            viewLifecycleOwner.lifecycleScope.launch {
                if (auth.register(name, phone, username, password)) {
                    toast("Đăng ký thành công, hãy đăng nhập")
                    (requireActivity() as Navigator).back()
                } else {
                    b.tilUsername.error = "Tên đăng nhập đã tồn tại"
                }
            }
        }
    }
}
