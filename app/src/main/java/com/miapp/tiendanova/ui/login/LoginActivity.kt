package com.miapp.tiendanova.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.miapp.tiendanova.data.AuthRepository
import com.miapp.tiendanova.data.Prefs
import com.miapp.TiendaNova.databinding.ActivityLoginBinding
import com.miapp.tiendanova.ui.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val repo = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Inicializar y comprobar sesión persistida antes de inflar UI
        Prefs.init(applicationContext)
        val existingToken = Prefs.getToken()
        if (!existingToken.isNullOrBlank()) {
            goToMain()
            return
        }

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

        binding.btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun doLogin(email: String, password: String) {
        setLoading(true)
        binding.errorText.visibility = android.view.View.GONE
        lifecycleScope.launch {
            val result = repo.login(email, password)
            setLoading(false)
            result.onSuccess {
                goToMain()
            }.onFailure {
                showError(it.message ?: "Error de login")
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) android.view.View.VISIBLE else android.view.View.GONE
        binding.btnLogin.isEnabled = !loading
        binding.btnRegister.isEnabled = !loading
    }

    private fun showError(msg: String) {
        binding.errorText.text = msg
        binding.errorText.visibility = android.view.View.VISIBLE
    }

    private fun goToMain() {
        val intent = Intent(this, MainActivity::class.java)
        // Pasamos el rol por si la actividad principal necesita decidir qué mostrar
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
