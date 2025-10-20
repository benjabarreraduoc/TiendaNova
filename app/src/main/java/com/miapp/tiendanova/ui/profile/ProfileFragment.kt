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
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val userRepository = UserRepository()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Cargar información del usuario desde el backend
        loadUserProfile()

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
        // Mostrar información guardada localmente primero
        updateUI()
        
        // Intentar obtener información actualizada del backend
        lifecycleScope.launch {
            userRepository.getUserProfile()
                .onSuccess {
                    // Actualizar UI con la información más reciente
                    updateUI()
                }
                .onFailure {
                    // Si falla, mantener la información local
                    // No mostrar error ya que la información local puede ser suficiente
                }
        }
    }
    
    private fun updateUI() {
        val name = Prefs.getUserName()
        val email = Prefs.getUserEmail()
        binding.nameText.text = "Nombre: ${name ?: "(sin nombre)"}"
        binding.emailText.text = "Correo: ${email ?: "(sin correo)"}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}