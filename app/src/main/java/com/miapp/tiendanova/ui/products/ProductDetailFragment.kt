package com.miapp.tiendanova.ui.products

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.miapp.TiendaNova.databinding.FragmentProductDetailBinding
import coil.load
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.miapp.tiendanova.data.CartRepository
import com.miapp.tiendanova.data.Prefs
import com.miapp.tiendanova.data.StoreRepository
import com.miapp.tiendanova.ui.components.ImageCarouselAdapter
import kotlinx.coroutines.launch
import java.net.URI

class ProductDetailFragment : Fragment() {
    private var _binding: FragmentProductDetailBinding? = null
    private val binding get() = _binding!!
    private lateinit var carouselAdapter: ImageCarouselAdapter
    private var currentProduct: JsonObject? = null
    private val storeRepo = StoreRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Configurar carrusel
        carouselAdapter = ImageCarouselAdapter()
        binding.imagesCarousel.apply {
            layoutManager = LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false)
            adapter = carouselAdapter
        }
        PagerSnapHelper().attachToRecyclerView(binding.imagesCarousel)

        val jsonStr = arguments?.getString(ARG_JSON)
        if (jsonStr.isNullOrBlank()) {
            bindEmpty()
            return
        }
        val obj = try {
            JsonParser().parse(jsonStr).asJsonObject
        } catch (e: Exception) {
            null
        }
        if (obj == null) {
            bindEmpty()
            return
        }
        bindProduct(obj, jsonStr)

        binding.btnAddToCart.setOnClickListener {
            currentProduct?.let { prod ->
                CartRepository.addToCart(prod)
                Toast.makeText(requireContext(), "Producto agregado al carrito", Toast.LENGTH_SHORT).show()
            }
        }

        // Lógica Admin: Mostrar/Ocultar botones de editar/eliminar
        val role = Prefs.getUserRole()
        if (role.equals("admin", ignoreCase = true)) {
            binding.adminActions.visibility = View.VISIBLE
            
            binding.btnDelete.setOnClickListener {
                confirmDelete()
            }
            
            binding.btnEdit.setOnClickListener {
                currentProduct?.let { prod ->
                    val intent = Intent(requireContext(), AddProductActivity::class.java)
                    intent.putExtra(AddProductActivity.EXTRA_PRODUCT_TO_EDIT, prod.toString())
                    startActivity(intent)
                }
            }
        } else {
            binding.adminActions.visibility = View.GONE
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar producto")
            .setMessage("¿Estás seguro de eliminar este producto?")
            .setPositiveButton("Eliminar") { _, _ ->
                deleteProduct()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun deleteProduct() {
        val id = currentProduct?.get("id")?.asInt ?: return
        lifecycleScope.launch {
            storeRepo.deleteProduct(id).onSuccess {
                Toast.makeText(requireContext(), "Producto eliminado", Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }.onFailure {
                Toast.makeText(requireContext(), "Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bindEmpty() {
        binding.textName.text = "Sin datos"
        binding.textPrice.text = "-"
        binding.textStock.text = "-"
        binding.textBrand.text = "-"
        binding.textCategory.text = "-"
        binding.textDescription.text = "-"
        carouselAdapter.submitList(listOf(""))
        binding.btnAddToCart.isEnabled = false
    }

    private fun bindProduct(obj: JsonObject, rawJson: String) {
        currentProduct = obj
        binding.textName.text = obj.get("name")?.takeUnless { it.isJsonNull }?.asString ?: "(sin nombre)"
        binding.textPrice.text = obj.get("price")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textStock.text = obj.get("stock")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textBrand.text = obj.get("brand")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textCategory.text = obj.get("category")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textDescription.text = obj.get("description")?.takeUnless { it.isJsonNull }?.asString ?: "-"

        // Cargar imágenes del producto (soporta strings, arrays y campos anidados comunes)
        val imageUrls = extractImageUrls(obj)
        if (imageUrls.isNotEmpty()) {
            carouselAdapter.submitList(imageUrls)
        } else {
            carouselAdapter.submitList(listOf(""))
        }
    }

    private fun JsonElement?.asStringOrNull(): String? {
        val el = this ?: return null
        return if (el.isJsonPrimitive && el.asJsonPrimitive.isString) el.asString else null
    }

    private fun extractImageUrls(obj: JsonObject): List<String> {
        val urls = mutableListOf<String>()
        // Arrays comunes: image, images, pictures, photos
        val arrayKeys = listOf("image", "images", "pictures", "photos")
        for (key in arrayKeys) {
            val el = obj.get(key)
            if (el != null && el.isJsonArray) {
                el.asJsonArray.forEach { item ->
                    when {
                        item.isJsonPrimitive && item.asJsonPrimitive.isString -> urls.add(item.asString)
                        item.isJsonObject -> {
                            val o = item.asJsonObject
                            val candidate = listOf("url", "uri", "src", "href", "path")
                                .asSequence()
                                .mapNotNull { k -> o.get(k).asStringOrNull() }
                                .firstOrNull()
                            val final = normalizeUrl(candidate)
                            if (!final.isNullOrBlank()) urls.add(final)
                        }
                    }
                }
            }
        }
        // Campos de nivel superior
        val topLevel = sequenceOf(
            obj.get("imageUri").asStringOrNull(),
            obj.get("image").asStringOrNull(),
            obj.get("image_url").asStringOrNull(),
            obj.get("thumbnail").asStringOrNull(),
            obj.get("imagen").asStringOrNull(),
            obj.get("photo").asStringOrNull(),
            obj.get("picture").asStringOrNull(),
            obj.get("img").asStringOrNull()
        ).map { normalizeUrl(it) }.filterNotNull().filter { it.isNotBlank() }.toList()
        urls.addAll(topLevel)

        // Objetos anidados comunes
        val nestedParents = listOf("image", "imageUri", "thumbnail", "photo", "picture", "img")
        val nestedKeys = listOf("url", "uri", "src", "href", "path")
        for (parent in nestedParents) {
            val nested = obj.get(parent)
            if (nested != null && nested.isJsonObject) {
                val nestedObj = nested.asJsonObject
                val candidate = nestedKeys.asSequence()
                    .map { key -> nestedObj.get(key).asStringOrNull() }
                    .firstOrNull { !it.isNullOrBlank() }
                val final = normalizeUrl(candidate)
                if (!final.isNullOrBlank()) urls.add(final!!)
            }
        }
        return urls.distinct()
    }

    private fun normalizeUrl(s: String?): String? {
        if (s.isNullOrBlank()) return null
        if (s.startsWith("http")) return s
        return try {
            val base = com.miapp.TiendaNova.BuildConfig.STORE_BASE_URL
            val uri = URI(base)
            uri.scheme + "://" + uri.host + s
        } catch (e: Exception) {
            "https://x8ki-letl-twmt.n7.xano.io" + s
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_JSON = "product_json"
        fun newInstance(json: String): ProductDetailFragment {
            val f = ProductDetailFragment()
            f.arguments = Bundle().apply { putString(ARG_JSON, json) }
            return f
        }
    }
}
