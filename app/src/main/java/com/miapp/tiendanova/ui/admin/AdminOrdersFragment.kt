package com.miapp.tiendanova.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.miapp.TiendaNova.databinding.FragmentAdminOrdersBinding
import com.miapp.tiendanova.network.RetrofitProvider
import kotlinx.coroutines.launch

class AdminOrdersFragment : Fragment() {
    private var _binding: FragmentAdminOrdersBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: OrderAdapter
    private val api = RetrofitProvider.storeApi

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerOrders.layoutManager = LinearLayoutManager(requireContext())
        adapter = OrderAdapter { order ->
            acceptOrder(order)
        }
        binding.recyclerOrders.adapter = adapter

        loadOrders()
    }

    private fun loadOrders() {
        lifecycleScope.launch {
            try {
                val response = api.listOrders()
                if (response.isSuccessful) {
                    val list = response.body()?.map { it.asJsonObject } ?: emptyList()
                    // Mostrar primero las pendientes
                    val sorted = list.sortedByDescending { it.get("created_at")?.asLong ?: 0 }
                    adapter.submitList(sorted)
                } else {
                    Toast.makeText(requireContext(), "Error cargando pedidos: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun acceptOrder(order: JsonObject) {
        val id = order.get("id")?.asInt ?: return
        lifecycleScope.launch {
            try {
                val itemsEl = order.get("items")
                val idCounts = mutableMapOf<Int, Int>()
                if (itemsEl != null) {
                    if (itemsEl.isJsonArray) {
                        itemsEl.asJsonArray.forEach { el ->
                            var pid = 0
                            var qty = 1
                            try {
                                if (el.isJsonPrimitive) {
                                    val prim = el.asJsonPrimitive
                                    pid = if (prim.isNumber) prim.asInt else prim.asString.toIntOrNull() ?: 0
                                } else if (el.isJsonObject) {
                                    val obj = el.asJsonObject
                                    pid = obj.get("id")?.asInt ?: obj.get("product_id")?.asInt ?: 0
                                    qty = obj.get("quantity")?.asInt ?: obj.get("qty")?.asInt ?: 1
                                }
                            } catch (_: Exception) {}
                            if (pid != 0 && qty > 0) idCounts[pid] = (idCounts[pid] ?: 0) + qty
                        }
                    } else if (itemsEl.isJsonPrimitive && itemsEl.asJsonPrimitive.isString) {
                        val s = itemsEl.asString
                        var handled = false
                        try {
                            val parsedEl = try { com.google.gson.JsonParser().parse(s) } catch (_: Exception) { null }
                            if (parsedEl != null && parsedEl.isJsonArray) {
                                parsedEl.asJsonArray.forEach { el ->
                                    val pid = try { if (el.isJsonPrimitive) el.asInt else el.asJsonObject.get("id").asInt } catch (_: Exception) { 0 }
                                    if (pid != 0) idCounts[pid] = (idCounts[pid] ?: 0) + 1
                                }
                                handled = true
                            }
                        } catch (_: Exception) {}
                        if (!handled) {
                            s.split(',').mapNotNull { it.trim().toIntOrNull() }.forEach { pid ->
                                idCounts[pid] = (idCounts[pid] ?: 0) + 1
                            }
                        }
                    } else if (itemsEl.isJsonObject) {
                        val obj = itemsEl.asJsonObject
                        val nested = obj.get("items")
                        if (nested != null && nested.isJsonArray) {
                            nested.asJsonArray.forEach { el ->
                                val pid = try { if (el.isJsonPrimitive) el.asInt else el.asJsonObject.get("id").asInt } catch (_: Exception) { 0 }
                                if (pid != 0) idCounts[pid] = (idCounts[pid] ?: 0) + 1
                            }
                        }
                    }
                }

                if (idCounts.isNotEmpty()) {
                    val productsResp = api.listProducts()
                    if (!productsResp.isSuccessful) {
                        Toast.makeText(requireContext(), "No se pudo listar productos: ${productsResp.code()}", Toast.LENGTH_SHORT).show()
                    } else {
                        val products = productsResp.body() ?: JsonArray()
                        for ((pid, count) in idCounts) {
                            val prod = products.firstOrNull { it.isJsonObject && it.asJsonObject.get("id")?.asInt == pid }?.asJsonObject
                            val currentStock = prod?.get("stock")?.let {
                                try { it.asInt } catch (_: Exception) { it.asString.toIntOrNull() ?: 0 }
                            } ?: 0
                            val newStock = (currentStock - count).coerceAtLeast(0)
                            val resp = api.editProduct(pid, mutableMapOf<String, Any>("stock" to newStock))
                            if (!resp.isSuccessful) {
                                Toast.makeText(requireContext(), "Fallo al actualizar stock de #$pid: ${resp.code()}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                val body = mutableMapOf<String, Any>("status" to "accepted")
                val response = api.editOrder(id, body)
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), "Pedido aceptado y stock actualizado", Toast.LENGTH_SHORT).show()
                    loadOrders()
                } else {
                    Toast.makeText(requireContext(), "Error al aceptar: ${response.code()}", Toast.LENGTH_SHORT).show()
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
}
