package com.miapp.tiendanova.ui.admin

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.miapp.TiendaNova.R
import com.miapp.TiendaNova.databinding.FragmentAdminUsersBinding
import com.miapp.tiendanova.data.Prefs
import com.miapp.tiendanova.data.UserRepository
import kotlinx.coroutines.launch
import androidx.core.widget.addTextChangedListener
import com.google.gson.JsonObject

class AdminUsersFragment : Fragment() {
    private var _binding: FragmentAdminUsersBinding? = null
    private val binding get() = _binding!!
    private val repo = UserRepository()
    private lateinit var adapter: UserAdapter
    private var allUsers: List<JsonObject> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val role = Prefs.getUserRole()
        if (!role.equals("admin", ignoreCase = true)) {
            Toast.makeText(requireContext(), "Solo admin puede ver usuarios", Toast.LENGTH_SHORT).show()
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, com.miapp.tiendanova.ui.products.ProductListFragment())
                .commit()
            return
        }
        
        // Botón para ver pedidos
        binding.btnViewOrders.setOnClickListener {
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, AdminOrdersFragment())
                .addToBackStack(null)
                .commit()
        }
        
        adapter = UserAdapter { user ->
            val fragment = UserDetailsFragment.newInstance(user.toString())
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }
        binding.recyclerUsers.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerUsers.adapter = adapter

        binding.fabAddUser.setOnClickListener {
            val intent = Intent(requireContext(), AddUserActivity::class.java)
            startActivity(intent)
        }

        setupSearch()
        loadUsers()
    }

    private fun loadUsers() {
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            repo.listUsers()
                .onSuccess { list ->
                    allUsers = list
                    adapter.submitList(list)
                }
                .onFailure {
                    Toast.makeText(requireContext(), composeErrorMsg(it), Toast.LENGTH_LONG).show()
                }
            binding.progress.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        loadUsers()
    }

    private fun setupSearch() {
        binding.inputSearch.addTextChangedListener { text ->
            val q = text?.toString()?.trim().orEmpty().lowercase()
            if (q.isBlank()) {
                adapter.submitList(allUsers)
            } else {
                val filtered = allUsers.filter { obj ->
                    val name = obj.get("name")?.asString ?: ""
                    val email = obj.get("email")?.asString ?: ""
                    val role = obj.get("role")?.asString ?: ""
                    (name + " " + email + " " + role).lowercase().contains(q)
                }
                adapter.submitList(filtered)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    private fun composeErrorMsg(err: Throwable): String {
        return "No se pudo listar los usuarios. Error: ${err.message}"
    }
}