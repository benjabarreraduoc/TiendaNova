package com.miapp.tiendanova.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationBarView
import com.miapp.TiendaNova.R
import com.miapp.TiendaNova.databinding.ActivityMainBinding
import com.miapp.tiendanova.ui.products.ProductListFragment
import com.miapp.tiendanova.ui.products.ProductDetailFragment
import com.miapp.tiendanova.ui.profile.ProfileFragment

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNav.setOnItemSelectedListener(onItemSelectedListener)
        val initialJson = intent.getStringExtra(EXTRA_PRODUCT_JSON)
        if (initialJson != null) {
            openProducts()
            openProductDetail(initialJson)
        } else {
            binding.bottomNav.selectedItemId = R.id.nav_products
        }
    }

    private val onItemSelectedListener = NavigationBarView.OnItemSelectedListener { item ->
        when (item.itemId) {
            R.id.nav_products -> {
                openProducts(); true
            }
            R.id.nav_logout -> {
                openProfile(); true
            }
            else -> false
        }
    }

    private fun openProducts() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ProductListFragment())
            .commit()
    }

    private fun openProfile() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ProfileFragment())
            .commit()
    }

    private fun openProductDetail(json: String) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(json))
            .addToBackStack(null)
            .commit()
    }

    companion object {
        const val EXTRA_PRODUCT_JSON = "extra_product_json"
    }
}