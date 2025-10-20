package com.miapp.tiendanova.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.miapp.tiendanova.data.AuthRepository
import com.miapp.TiendaNova.databinding.ActivityLoginBinding
import com.miapp.tiendanova.ui.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val repo = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            val email = binding.inputEmail.text?.toString().orEmpty()
            val password = binding.inputPassword.text?.toString().orEmpty()
            if (email.isBlank() || password.isBlank()) {
                showError("Ingresa email y contraseña")
                return@setOnClickListener
            }
            doLogin(email, password)
        }
    }

    private fun doLogin(email: String, password: String) {
        setLoading(true)
        binding.errorText.visibility = android.view.View.GONE
        lifecycleScope.launch {
            val result = repo.login(email, password)
            setLoading(false)
            result.onSuccess {
                goToProducts()
            }.onFailure {
                showError(it.message ?: "Error de login")
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) android.view.View.VISIBLE else android.view.View.GONE
        binding.btnLogin.isEnabled = !loading
    }

    private fun showError(msg: String) {
        binding.errorText.text = msg
        binding.errorText.visibility = android.view.View.VISIBLE
    }

    private fun goToProducts() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}