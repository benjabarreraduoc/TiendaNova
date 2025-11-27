package com.miapp.tiendanova.ui.admin

import android.os.Bundle
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.miapp.TiendaNova.R
import com.miapp.TiendaNova.databinding.ActivityAddUserBinding
import com.miapp.tiendanova.network.RetrofitProvider
import kotlinx.coroutines.launch

class AddUserActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddUserBinding
    private val authApi = RetrofitProvider.authApi

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddUserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRoleDropdown()

        binding.buttonCreate.setOnClickListener {
            createUser()
        }

        binding.buttonCancel.setOnClickListener {
            finish() 
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun setupRoleDropdown() {
        val roles = arrayOf("user", "admin")
        val adapter = ArrayAdapter(this, R.layout.list_item, roles)
        binding.inputRole.setAdapter(adapter)
    }

    private fun createUser() {
        val firstName = binding.inputFirstName.text.toString().trim()
        val lastName = binding.inputLastName.text.toString().trim()
        val email = binding.inputEmail.text.toString().trim()
        val password = binding.inputPassword.text.toString()
        val role = binding.inputRole.text.toString().trim()
        val phone = binding.inputPhone.text.toString().trim()
        val shippingAddress = binding.inputShippingAddress.text.toString().trim()

        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty() || password.isEmpty() || role.isEmpty()) {
            Toast.makeText(this, "Completa al menos nombre, apellido, email, contraseña y rol", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val body: MutableMap<String, Any> = mutableMapOf(
                    "first_name" to firstName,
                    "last_name" to lastName,
                    "name" to "$firstName $lastName",
                    "email" to email,
                    "password" to password,
                    "role" to role,
                    "avatar" to "https://picsum.photos/800"
                )
                if (phone.isNotEmpty()) {
                    body["phone"] = phone
                }
                if (shippingAddress.isNotEmpty()) {
                    body["shipping_address"] = shippingAddress
                }

                val json = authApi.signup(body)
                Toast.makeText(this@AddUserActivity, "Usuario creado con éxito", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@AddUserActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
