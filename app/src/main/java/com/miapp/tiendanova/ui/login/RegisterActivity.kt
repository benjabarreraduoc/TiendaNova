package com.miapp.tiendanova.ui.login

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.miapp.TiendaNova.databinding.ActivityRegisterBinding
import com.miapp.tiendanova.data.AuthRepository
import com.miapp.tiendanova.ui.main.MainActivity
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private val repo = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener {
            val name = binding.inputName.text?.toString().orEmpty()
            val lastName = binding.inputLastName.text?.toString().orEmpty()
            val email = binding.inputEmail.text?.toString().orEmpty()
            val password = binding.inputPassword.text?.toString().orEmpty()
            val address = binding.inputAddress.text?.toString().orEmpty()
            val phone = binding.inputPhone.text?.toString().orEmpty()

            if (name.isBlank() || lastName.isBlank() || email.isBlank() || password.isBlank() || address.isBlank() || phone.isBlank()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            doRegister(name, email, password, lastName, address, phone)
        }
    }

    private fun doRegister(
        name: String,
        email: String,
        password: String,
        lastName: String,
        address: String,
        phone: String
    ) {
        setLoading(true)
        lifecycleScope.launch {
            val result = repo.signup(name, email, password, lastName, address, phone)
            setLoading(false)
            result.onSuccess {
                Toast.makeText(this@RegisterActivity, "Registro exitoso", Toast.LENGTH_SHORT).show()
                goToMain()
            }.onFailure {
                showErrorDialog(it.message ?: "Error desconocido")
            }
        }
    }

    private fun showErrorDialog(message: String) {
        // Usamos el estilo completo de androidx.appcompat para evitar el error de referencia
        AlertDialog.Builder(this, androidx.appcompat.R.style.Theme_AppCompat_Light_Dialog_Alert)
            .setTitle("Error de Registro")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun setLoading(loading: Boolean) {
        binding.btnRegister.isEnabled = !loading
        binding.progress.visibility = if (loading) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun goToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}