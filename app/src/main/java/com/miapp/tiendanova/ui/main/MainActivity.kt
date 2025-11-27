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
import com.miapp.tiendanova.data.Prefs
import com.miapp.tiendanova.ui.admin.AdminUsersFragment
import android.view.Menu
import androidx.lifecycle.lifecycleScope
import com.miapp.tiendanova.data.UserRepository
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.bottomNav.setOnItemSelectedListener(onItemSelectedListener)
        ensureAdminTab()
        lifecycleScope.launch {
            val repo = UserRepository()
            repo.getUserProfile()
                .onSuccess { ensureAdminTab() }
                .onFailure { /* ignorar, mantenemos rol local */ }
        }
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
            R.id.nav_cart -> {
                openCart(); true
            }
            R.id.nav_profile -> {
                openProfile(); true
            }
            R.id.nav_admin_users -> {
                openAdminUsers(); true
            }
            else -> false
        }
    }

    private fun openProducts() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ProductListFragment())
            .commit()
    }

    private fun openCart() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, CartFragment())
            .addToBackStack(null)
            .commit()
    }

    private fun openProfile() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ProfileFragment())
            .commit()
    }

    private fun openAdminUsers() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, AdminUsersFragment())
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

    private fun ensureAdminTab() {
        val role = Prefs.getUserRole()
        val exists = binding.bottomNav.menu.findItem(R.id.nav_admin_users) != null
        if (role.equals("admin", ignoreCase = true) && !exists) {
            binding.bottomNav.menu.add(Menu.NONE, R.id.nav_admin_users, Menu.NONE, "Admin")
                .setIcon(android.R.drawable.ic_menu_manage)
        }
    }
}
