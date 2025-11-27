package com.miapp.tiendanova.ui.products

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.JsonObject
import com.miapp.TiendaNova.R
import com.miapp.TiendaNova.databinding.FragmentProductListBinding
import com.miapp.tiendanova.data.Prefs
import com.miapp.tiendanova.data.UserRepository
import kotlinx.coroutines.launch

class ProductListFragment : Fragment() {
    private var _binding: FragmentProductListBinding? = null
    private val binding get() = _binding!!

    private val viewModel = ProductListViewModel()
    private val adapter = ProductAdapter { obj -> openDetail(obj) }
    private var allProducts: List<JsonObject> = emptyList()
    private var currentQuery: String = ""
    private val userRepository = UserRepository()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
        binding.inputSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) { }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilter(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) { }
        })

        observeViewModel()
        
        updateFabVisibility()

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(requireContext(), AddProductActivity::class.java))
        }

        lifecycleScope.launch {
            userRepository.getUserProfile()
                .onSuccess { 
                    updateFabVisibility()
                }
                // Omitimos error toast para no molestar al usuario si falla silenciosamente
        }

        viewModel.loadProducts()
    }
    
    private fun updateFabVisibility() {
        val role = Prefs.getUserRole()
        if (role.equals("admin", ignoreCase = true)) {
            binding.fabAdd.visibility = View.VISIBLE
        } else {
            binding.fabAdd.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        // No recargar productos aquí para evitar llamadas excesivas (Error 429)
    }

    private fun observeViewModel() {
        viewModel.products.observe(viewLifecycleOwner) { list ->
            allProducts = list ?: emptyList()
            applyFilter(currentQuery)
            binding.errorText.visibility = View.GONE
        }
        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        }
        viewModel.error.observe(viewLifecycleOwner) { msg ->
            binding.errorText.isVisible = !msg.isNullOrBlank()
            binding.errorText.text = msg
        }
    }

    private fun applyFilter(query: String) {
        currentQuery = query
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) allProducts else allProducts.filter { matchesQuery(it, q) }
        adapter.submitList(filtered)
    }

    private fun matchesQuery(obj: JsonObject, q: String): Boolean {
        return listOfNotNull(
            obj.get("name")?.asString,
            obj.get("title")?.asString,
            obj.get("brand")?.asString,
            obj.get("category")?.asString,
            obj.get("description")?.asString
        ).any { it.contains(q, ignoreCase = true) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun openDetail(obj: JsonObject) {
        val frag = ProductDetailFragment.newInstance(obj.toString())
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, frag)
            .addToBackStack(null)
            .commit()
    }
}