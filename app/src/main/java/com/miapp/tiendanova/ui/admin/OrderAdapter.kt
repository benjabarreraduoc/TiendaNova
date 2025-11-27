package com.miapp.tiendanova.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.JsonObject
import com.miapp.TiendaNova.databinding.ItemOrderBinding

class OrderAdapter(
    private val onAcceptClick: (JsonObject) -> Unit
) : ListAdapter<JsonObject, OrderAdapter.OrderViewHolder>(OrderDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = getItem(position)
        holder.bind(order)
    }

    inner class OrderViewHolder(private val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(order: JsonObject) {
            val id = order.get("id")?.asInt ?: 0
            val total = order.get("total")?.asDouble ?: 0.0
            val status = order.get("status")?.asString ?: "Unknown"
            
            // Intentar obtener el nombre del usuario si viene en la respuesta
            // Xano puede devolver "user_id" como un objeto si se usa Addon, o solo el ID.
            // Asumimos que podría venir algo. Si no, mostramos ID.
            // Si el usuario configuró un Addon en Xano para traer datos de usuario:
            val userName = if (order.has("_user_id_user") && !order.get("_user_id_user").isJsonNull) {
                order.get("_user_id_user").asJsonObject.get("name")?.asString ?: "Usuario #$id"
            } else {
                "Usuario ID: ${order.get("user_id")?.asString ?: "?"}"
            }

            binding.textOrderId.text = "Orden #$id"
            binding.textUser.text = userName
            binding.textTotal.text = "Total: $$total"
            binding.textStatus.text = "Estado: $status"

            binding.btnAcceptOrder.isEnabled = status == "pending"
            binding.btnAcceptOrder.setOnClickListener {
                onAcceptClick(order)
            }
        }
    }

    class OrderDiffCallback : DiffUtil.ItemCallback<JsonObject>() {
        override fun areItemsTheSame(oldItem: JsonObject, newItem: JsonObject): Boolean {
            return oldItem.get("id").asInt == newItem.get("id").asInt
        }

        override fun areContentsTheSame(oldItem: JsonObject, newItem: JsonObject): Boolean {
            return oldItem.toString() == newItem.toString()
        }
    }
}