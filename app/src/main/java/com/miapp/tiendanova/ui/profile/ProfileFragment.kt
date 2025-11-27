package com.miapp.tiendanova.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.miapp.tiendanova.data.Prefs
import com.miapp.tiendanova.data.UserRepository
import com.miapp.TiendaNova.databinding.FragmentProfileBinding
import com.miapp.tiendanova.ui.login.LoginActivity
import com.miapp.tiendanova.ui.admin.UserEditFragment
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val userRepository = UserRepository()
    private var latestUserJson: JsonObject? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        loadUserProfile()

        binding.btnEditUser.setOnClickListener {
            openEditView()
        }

        binding.btnLogout.setOnClickListener {
            Prefs.clearAll()
            Toast.makeText(requireContext(), "Sesión cerrada", Toast.LENGTH_SHORT).show()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }
    }
    
    private fun loadUserProfile() {
        updateUI()
        lifecycleScope.launch {
            userRepository.getUserProfile().onSuccess { json ->
                latestUserJson = json
                updateUI()
            }
        }
    }

    private fun openEditView() {
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            userRepository.getUserProfile().onSuccess { json ->
                binding.progress.visibility = View.GONE
                val frag = UserEditFragment.newInstance(json.toString())
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(com.miapp.TiendaNova.R.id.fragmentContainer, frag)
                    .addToBackStack(null)
                    .commit()
            }.onFailure {
                binding.progress.visibility = View.GONE
                Toast.makeText(requireContext(), "No se pudo cargar el perfil: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun updateUI() {
        val json = latestUserJson
        val name = when {
            json?.get("name")?.asString?.isNotBlank() == true -> json.get("name").asString
            json?.get("user")?.asJsonObject?.get("name")?.asString?.isNotBlank() == true -> json.get("user").asJsonObject.get("name").asString
            else -> {
                val first = json?.get("first_name")?.asString
                    ?: json?.get("user")?.asJsonObject?.get("first_name")?.asString
                    ?: Prefs.getString("user_first_name")
                val last = json?.get("last_name")?.asString
                    ?: json?.get("user")?.asJsonObject?.get("last_name")?.asString
                    ?: Prefs.getString("user_last_name")
                listOfNotNull(first, last).joinToString(" ").ifBlank { Prefs.getUserName() ?: "" }
            }
        }
        val email = json?.get("email")?.asString
            ?: json?.get("user")?.asJsonObject?.get("email")?.asString
            ?: Prefs.getUserEmail()
        val role = json?.get("role")?.asString
            ?: json?.get("user")?.asJsonObject?.get("role")?.asString
            ?: Prefs.getUserRole()
        val phone = json?.get("phone")?.asString
            ?: json?.get("user")?.asJsonObject?.get("phone")?.asString
            ?: Prefs.getString("user_phone")
        val address = json?.get("shipping_address")?.asString
            ?: json?.get("user")?.asJsonObject?.get("shipping_address")?.asString
            ?: Prefs.getString("user_shipping_address")
        binding.textName.text = name ?: ""
        binding.textEmail.text = email ?: ""
        binding.textRole.text = role ?: ""
        binding.textPhone.text = phone ?: ""
        binding.textShippingAddress.text = address ?: ""
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
