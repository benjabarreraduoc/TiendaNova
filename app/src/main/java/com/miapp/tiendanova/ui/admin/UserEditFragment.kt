package com.miapp.tiendanova.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentResultListener
import android.widget.ArrayAdapter
import com.miapp.TiendaNova.R
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.miapp.TiendaNova.databinding.FragmentUserEditBinding
import com.miapp.tiendanova.network.RetrofitProvider
import com.miapp.tiendanova.data.Prefs
import kotlinx.coroutines.launch
import android.util.Log

class UserEditFragment : Fragment() {
    private var _binding: FragmentUserEditBinding? = null
    private val binding get() = _binding!!
    private val authApi = RetrofitProvider.authApi
    private var currentUser: JsonObject? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentUserEditBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val userJson = arguments?.getString(ARG_JSON)
        if (!userJson.isNullOrBlank()) {
            try {
                currentUser = JsonParser().parse(userJson).asJsonObject
            } catch (_: Exception) {}
        }
        currentUser?.let { fillInputs(it) }

        setupRoleDropdown()
        val role = Prefs.getUserRole()
        if (!role.equals("admin", ignoreCase = true)) {
            binding.labelRole.visibility = View.GONE
            binding.inputRole.visibility = View.GONE
        }
        binding.btnSave.setOnClickListener { saveUser() }
    }

    private fun fillInputs(user: JsonObject) {
        binding.inputName.setText(user.get("name")?.asString ?: "")
        binding.inputEmail.setText(user.get("email")?.asString ?: "")
        binding.inputRole.setText(user.get("role")?.asString ?: "")
        binding.inputPhone.setText(user.get("phone")?.asString ?: "")
        binding.inputShippingAddress.setText(user.get("shipping_address")?.asString ?: "")
    }

    private fun saveUser() {
        val user = currentUser ?: return
        val id = user.get("id")?.asInt ?: return
        val name = binding.inputName.text?.toString()?.trim().orEmpty()
        val email = binding.inputEmail.text?.toString()?.trim().orEmpty()
        val role = binding.inputRole.text?.toString()?.trim().orEmpty()
        val phoneStr = binding.inputPhone.text?.toString()?.trim().orEmpty()
        val address = binding.inputShippingAddress.text?.toString()?.trim().orEmpty()
        val password = binding.inputPassword.text?.toString()?.trim().orEmpty()

        if (name.isBlank() || email.isBlank()) {
            Toast.makeText(requireContext(), "Nombre y email son obligatorios", Toast.LENGTH_SHORT).show()
            return
        }

        val body = mutableMapOf<String, Any>()
        body["name"] = name
        body["email"] = email
        val parts = name.split(" ").filter { it.isNotBlank() }
        if (parts.isNotEmpty()) body["first_name"] = parts.first()
        if (parts.size > 1) body["last_name"] = parts.drop(1).joinToString(" ")
        val normalizedRole = role.lowercase()
        val myRole = Prefs.getUserRole()
        if (myRole.equals("admin", ignoreCase = true)) {
            if (normalizedRole == "admin" || normalizedRole == "user") body["role"] = normalizedRole
        }
        if (phoneStr.isNotBlank()) {
            val phoneVal: Any = phoneStr.toLongOrNull() ?: phoneStr
            body["phone"] = phoneVal
        }
        if (address.isNotBlank()) body["shipping_address"] = address
        if (password.isNotBlank()) body["password"] = password
        

        if (name.isBlank() || email.isBlank()) {
            Toast.makeText(requireContext(), "Nombre y email son obligatorios", Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnSave.isEnabled = false
        lifecycleScope.launch {
            try {
                val resp = authApi.editUser(id, body)
                binding.btnSave.isEnabled = true
                if (resp.isSuccessful) {
                    user.addProperty("name", name)
                    user.addProperty("email", email)
                    if (myRole.equals("admin", ignoreCase = true) && role.isNotBlank()) user.addProperty("role", normalizedRole)
                    if (phoneStr.isNotBlank()) user.addProperty("phone", phoneStr)
                    if (address.isNotBlank()) user.addProperty("shipping_address", address)
                    parentFragmentManager.setFragmentResult(RESULT_KEY, bundleOf(ARG_JSON to user.toString()))
                    Toast.makeText(requireContext(), "Usuario guardado", Toast.LENGTH_SHORT).show()
                    requireActivity().supportFragmentManager.popBackStack()
                } else {
                    val err = try { resp.errorBody()?.string() } catch (_: Exception) { null }
                    Log.e("UserEdit", "editUser failed code=${resp.code()} body=${err ?: ""}")
                    Toast.makeText(requireContext(), "Error al guardar: ${resp.code()} ${err ?: ""}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                binding.btnSave.isEnabled = true
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupRoleDropdown() {
        val roles = arrayOf("user", "admin")
        val adapter = ArrayAdapter(requireContext(), R.layout.list_item, roles)
        binding.inputRole.setAdapter(adapter)
        binding.inputRole.threshold = 0
        binding.inputRole.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) binding.inputRole.showDropDown() }
        binding.inputRole.setOnClickListener { binding.inputRole.showDropDown() }
        binding.inputRole.setOnTouchListener { _, _ ->
            binding.inputRole.showDropDown()
            false
        }
        binding.inputRole.setKeyListener(null)
        binding.inputRole.setOnItemClickListener { _, _, pos, _ ->
            binding.inputRole.setText(roles[pos], false)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_JSON = "user_json"
        const val RESULT_KEY = "user_edit_result"
        fun newInstance(json: String): UserEditFragment {
            val f = UserEditFragment()
            f.arguments = Bundle().apply { putString(ARG_JSON, json) }
            return f
        }
    }
}
