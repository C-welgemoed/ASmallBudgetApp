package com.example.budgetapp

import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.budgetapp.databinding.ActivityMainBinding
import com.example.budgetapp.ui.addexpense.AddExpenseFragment
import com.example.budgetapp.ui.analytics.AnalyticsFragment
import com.example.budgetapp.ui.expenses.ExpensesFragment

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavigation()

        // Load initial fragment
        if (savedInstanceState == null) {
            loadFragment(ExpensesFragment())
            binding.bottomNavigation.selectedItemId = R.id.nav_expenses
        }

        // Handle back stack changes
        supportFragmentManager.addOnBackStackChangedListener {
            updateBottomNavigationSelection()
        }

        // ✅ Replace deprecated onBackPressed with dispatcher
        onBackPressedDispatcher.addCallback(this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (supportFragmentManager.backStackEntryCount > 0) {
                        supportFragmentManager.popBackStack()
                    } else {
                        // Allow normal system back (finish activity)
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            // Clear back stack when navigating between main tabs
            clearBackStack()

            when (item.itemId) {
                R.id.nav_expenses -> {
                    loadFragment(ExpensesFragment())
                    true
                }
                R.id.nav_add_expense -> {
                    loadFragment(AddExpenseFragment())
                    true
                }
                R.id.nav_analytics -> {
                    loadFragment(AnalyticsFragment())
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun clearBackStack() {
        while (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStackImmediate()
        }
    }

    private fun updateBottomNavigationSelection() {
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
        when (currentFragment) {
            is ExpensesFragment -> binding.bottomNavigation.selectedItemId = R.id.nav_expenses
            is AddExpenseFragment -> binding.bottomNavigation.selectedItemId = R.id.nav_add_expense
            is AnalyticsFragment -> binding.bottomNavigation.selectedItemId = R.id.nav_analytics
        }
    }
}
