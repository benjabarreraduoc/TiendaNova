package com.miapp.tiendanova.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.miapp.TiendaNova.R
import com.miapp.TiendaNova.databinding.FragmentCartBinding
import com.miapp.tiendanova.data.CartRepository
import com.miapp.tiendanova.ui.products.ProductDetailFragment
import kotlinx.coroutines.launch

class CartFragment : Fragment() {
    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: CartAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerCart.layoutManager = LinearLayoutManager(requireContext())
        
        adapter = CartAdapter(
            onDeleteClick = { productToDelete ->
                CartRepository.removeFromCart(productToDelete)
            },
            onItemClick = { product ->
                openDetail(product)
            }
        )
        binding.recyclerCart.adapter = adapter

        CartRepository.cartItems.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
            updateTotal(items)
            // Habilitar/deshabilitar botón de pago según si el carrito está vacío
            binding.btnPayCart.isEnabled = items.isNotEmpty()
        }

        binding.btnClearCart.setOnClickListener {
            CartRepository.clearCart()
        }

        binding.btnPayCart.setOnClickListener {
            payCart()
        }
    }

    private fun payCart() {
        lifecycleScope.launch {
            binding.btnPayCart.isEnabled = false // Evitar doble click
            val result = CartRepository.payCart()
            result.onSuccess {
                Toast.makeText(requireContext(), "Solicitud de pedido enviada al administrador", Toast.LENGTH_LONG).show()
                // El carrito se vacía automáticamente en el repositorio si tiene éxito
            }.onFailure { e ->
                Toast.makeText(requireContext(), "Error al enviar pedido: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.btnPayCart.isEnabled = true
            }
        }
    }

    private fun updateTotal(items: List<com.google.gson.JsonObject>) {
        var total = 0.0
        items.forEach { obj ->
            val price = obj.get("price")?.takeUnless { it.isJsonNull }?.asDouble ?: 0.0
            total += price
        }
        binding.textTotal.text = "Total: $total"
    }

    private fun openDetail(obj: com.google.gson.JsonObject) {
        val frag = ProductDetailFragment.newInstance(obj.toString())
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, frag)
            .addToBackStack(null)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}