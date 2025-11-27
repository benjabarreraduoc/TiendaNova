package com.miapp.tiendanova.ui.admin

import android.app.AlertDialog
import androidx.fragment.app.FragmentResultListener
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.miapp.TiendaNova.databinding.FragmentUserDetailsBinding
import com.miapp.tiendanova.network.RetrofitProvider
import kotlinx.coroutines.launch

class UserDetailsFragment : Fragment() {

    private var _binding: FragmentUserDetailsBinding? = null
    private val binding get() = _binding!!
    private val authApi = RetrofitProvider.authApi
    private var currentUser: JsonObject? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val userJson = arguments?.getString("user_json")
        if (userJson != null) {
            currentUser = JsonParser().parse(userJson).asJsonObject
            updateUI(currentUser!!)
        }

        parentFragmentManager.setFragmentResultListener(UserEditFragment.RESULT_KEY, viewLifecycleOwner, FragmentResultListener { _, bundle ->
            val updated = bundle.getString("user_json")
            if (!updated.isNullOrBlank()) {
                try {
                    currentUser = JsonParser().parse(updated).asJsonObject
                    updateUI(currentUser!!)
                    Toast.makeText(requireContext(), "Usuario actualizado", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {}
            }
        })

        binding.btnEditUser.setOnClickListener {
            currentUser?.let { user ->
                val frag = UserEditFragment.newInstance(user.toString())
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(com.miapp.TiendaNova.R.id.fragmentContainer, frag)
                    .addToBackStack(null)
                    .commit()
            }
        }

        binding.btnToggleBlock.setOnClickListener {
            currentUser?.let { user ->
                val id = user.get("id").asInt
                val currentStatus = user.get("status")?.asString ?: "active"
                val newStatus = if (currentStatus == "blocked") "active" else "blocked"
                toggleBlockUser(id, newStatus)
            }
        }

        binding.btnDeleteUser.setOnClickListener {
            currentUser?.let { user ->
                val id = user.get("id").asInt
                confirmDelete(id)
            }
        }
    }

    private fun updateUI(user: JsonObject) {
        binding.textName.text = user.get("name")?.asString ?: "N/A"
        binding.textEmail.text = user.get("email")?.asString ?: "N/A"
        binding.textRole.text = user.get("role")?.asString ?: "N/A"
        binding.textId.text = user.get("id")?.asString ?: "N/A"
        binding.textPhone.text = user.get("phone")?.asString ?: "N/A"
        binding.textShippingAddress.text = user.get("shipping_address")?.asString ?: "N/A"

        val status = user.get("status")?.asString ?: "active"
        binding.textStatus.text = status
        if (status == "blocked") {
            binding.btnToggleBlock.text = "Desbloquear Usuario"
        } else {
            binding.btnToggleBlock.text = "Bloquear Usuario"
        }
    }

    

    private fun toggleBlockUser(id: Int, newStatus: String) {
        lifecycleScope.launch {
            try {
                val body = mutableMapOf<String, Any>("status" to newStatus, "is_blocked" to (newStatus == "blocked"))
                val response = authApi.editUser(id, body)
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), "Estado actualizado a $newStatus", Toast.LENGTH_SHORT).show()
                    // Actualizar UI localmente
                    currentUser?.addProperty("status", newStatus)
                    updateUI(currentUser!!)
                } else {
                    val err = try { response.errorBody()?.string() } catch (_: Exception) { null }
                    Toast.makeText(requireContext(), "Error al actualizar: ${response.code()} ${err ?: ""}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(id: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar Usuario")
            .setMessage("¿Estás seguro de eliminar este usuario permanentemente?")
            .setPositiveButton("Eliminar") { _, _ ->
                deleteUser(id)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun deleteUser(id: Int) {
        lifecycleScope.launch {
            try {
                val response = authApi.deleteUser(id)
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), "Usuario eliminado", Toast.LENGTH_SHORT).show()
                    requireActivity().supportFragmentManager.popBackStack()
                } else {
                    Toast.makeText(requireContext(), "Error al eliminar: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(userJson: String): UserDetailsFragment {
            val fragment = UserDetailsFragment()
            val args = Bundle()
            args.putString("user_json", userJson)
            fragment.arguments = args
            return fragment
        }
    }
}
