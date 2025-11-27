package com.miapp.tiendanova.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.JsonObject
import com.miapp.TiendaNova.databinding.ItemUserBinding

class UserAdapter(private val onItemClick: (JsonObject) -> Unit) : RecyclerView.Adapter<UserViewHolder>() {
    private val items = mutableListOf<JsonObject>()

    fun submitList(list: List<JsonObject>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item)
        holder.itemView.setOnClickListener { 
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = items.size
}

class UserViewHolder(private val binding: ItemUserBinding) : RecyclerView.ViewHolder(binding.root) {
    fun bind(obj: JsonObject) {
        val name = obj.get("name")?.asString
            ?: obj.get("username")?.asString
            ?: listOfNotNull(
                obj.get("first_name")?.asString,
                obj.get("last_name")?.asString
            ).joinToString(" ").ifBlank { null }
        binding.name.text = name ?: "(sin nombre)"

        val email = obj.get("email")?.asString
        binding.subtitle.text = email ?: "(sin email)"

        val role = obj.get("role")?.asString
            ?: obj.get("user_role")?.asString
        binding.role.text = role?.replaceFirstChar { it.uppercase() } ?: "User"
    }
}
