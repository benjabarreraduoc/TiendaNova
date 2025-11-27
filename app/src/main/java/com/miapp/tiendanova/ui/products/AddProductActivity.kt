package com.miapp.tiendanova.ui.products


import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.miapp.tiendanova.data.StoreRepository
import com.miapp.TiendaNova.databinding.ActivityAddProductBinding
import kotlinx.coroutines.launch
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.miapp.tiendanova.ui.components.ImageCarouselAdapter

class AddProductActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddProductBinding
    private val repo = StoreRepository()
    private val imageUris = mutableListOf<Uri>()
    private lateinit var carouselAdapter: ImageCarouselAdapter
    private var productId: Int? = null
    private var isEditMode = false

    private val pickImages = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        imageUris.clear()
        imageUris.addAll(uris)
        carouselAdapter.submitList(imageUris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Configurar carrusel
        carouselAdapter = ImageCarouselAdapter()
        binding.imagesCarousel.apply {
            layoutManager = LinearLayoutManager(this@AddProductActivity, RecyclerView.HORIZONTAL, false)
            adapter = carouselAdapter
        }
        PagerSnapHelper().attachToRecyclerView(binding.imagesCarousel)

        // Revisar si es modo edición
        val jsonStr = intent.getStringExtra(EXTRA_PRODUCT_TO_EDIT)
        if (jsonStr != null) {
            isEditMode = true
            binding.title.text = "Editar Producto"
            binding.btnSave.text = "Actualizar"
            try {
                val obj = JsonParser().parse(jsonStr).asJsonObject
                setupEditMode(obj)
            } catch (e: Exception) {
                // Error parsing
            }
        }

        binding.btnCancel.setOnClickListener { finish() }

        binding.btnPickImage.setOnClickListener { pickImages.launch("image/*") }

        binding.btnSave.setOnClickListener {
            val name = binding.inputName.text?.toString()?.trim().orEmpty()
            val priceStr = binding.inputPrice.text?.toString()?.trim().orEmpty()
            val brand = binding.inputBrand.text?.toString()?.trim().orEmpty()
            val category = binding.inputCategory.text?.toString()?.trim().orEmpty()
            val stockStr = binding.inputStock.text?.toString()?.trim().orEmpty()
            val description = binding.inputDescription.text?.toString()?.trim().orEmpty()

            if (name.isBlank() || priceStr.isBlank()) {
                showError("Ingresa nombre y precio")
                return@setOnClickListener
            }
            val price = priceStr.toDoubleOrNull()
            if (price == null || price < 0) {
                showError("Precio inválido")
                return@setOnClickListener
            }
            if (brand.isBlank()) {
                showError("Marca requerida")
                return@setOnClickListener
            }
            if (category.isBlank()) {
                showError("Categoría requerida")
                return@setOnClickListener
            }
            val stock = stockStr.toIntOrNull()
            if (stock == null || stock < 0) {
                showError("Stock inválido")
                return@setOnClickListener
            }
            val images = imageUris.map { it.toString() }
            
            if (isEditMode && productId != null) {
                editProduct(productId!!, name, price, stock, brand, category, description, images)
            } else {
                addProductMulti(name, price, stock, brand, category, description, images)
            }
        }
    }

    private fun setupEditMode(obj: JsonObject) {
        productId = obj.get("id")?.asInt
        binding.inputName.setText(obj.get("name")?.asString)
        binding.inputPrice.setText(obj.get("price")?.asString)
        binding.inputBrand.setText(obj.get("brand")?.asString)
        binding.inputCategory.setText(obj.get("category")?.asString)
        binding.inputStock.setText(obj.get("stock")?.asString)
        binding.inputDescription.setText(obj.get("description")?.asString)
        
        // Cargar imágenes existentes
        val existingImages = extractImageUrls(obj)
        if (existingImages.isNotEmpty()) {
            imageUris.clear()
            imageUris.addAll(existingImages.map { Uri.parse(it) })
            carouselAdapter.submitList(imageUris)
        }
    }

    private fun extractImageUrls(obj: JsonObject): List<String> {
        val urls = mutableListOf<String>()
        (obj.get("images") ?: obj.get("image"))?.let { el ->
            if (el.isJsonArray) {
                el.asJsonArray.forEach { item ->
                    if (item.isJsonPrimitive && item.asJsonPrimitive.isString) urls.add(item.asString)
                    else if (item.isJsonObject) {
                        val o = item.asJsonObject
                        val candidate = o.get("url")?.asString
                            ?: o.get("path")?.asString
                            ?: o.get("src")?.asString
                        if (!candidate.isNullOrBlank()) urls.add(candidate)
                    }
                }
            }
        }
        // Fallback
        if (urls.isEmpty()) {
             obj.get("imageUri")?.let { if (!it.isJsonNull) urls.add(it.asString) }
        }
        return urls
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) android.view.View.VISIBLE else android.view.View.GONE
        binding.btnSave.isEnabled = !loading
        binding.errorText.visibility = android.view.View.GONE
    }

    private fun showError(msg: String) {
        binding.errorText.text = msg
        binding.errorText.visibility = android.view.View.VISIBLE
    }

    private fun addProductMulti(name: String, price: Double, stock: Int, brand: String, category: String, description: String, images: List<String>) {
        setLoading(true)
        lifecycleScope.launch {
            // Pasamos el contentResolver para que el repositorio pueda leer las URIs y subirlas
            val result = repo.addProductMulti(name, price, stock, brand, category, description, images, contentResolver)
            setLoading(false)
            result.onSuccess { finish() }
                .onFailure { showError(it.message ?: "Error al agregar producto") }
        }
    }

    private fun editProduct(id: Int, name: String, price: Double, stock: Int, brand: String, category: String, description: String, images: List<String>) {
        setLoading(true)
        lifecycleScope.launch {
            // Pasamos el contentResolver para que el repositorio pueda leer las URIs y subirlas
            val result = repo.editProduct(id, name, price, stock, brand, category, description, images, contentResolver)
            setLoading(false)
            result.onSuccess { finish() }
                .onFailure { showError(it.message ?: "Error al editar producto") }
        }
    }

    companion object {
        const val EXTRA_PRODUCT_TO_EDIT = "extra_product_edit"
    }
}
