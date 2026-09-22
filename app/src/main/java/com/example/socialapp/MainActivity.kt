package com.example.socialapp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.example.socialapp.databinding.ActivityMainBinding
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.HomeFragmentScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity(), HomeFragmentScreen.BottomNavController {
    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private var bottomNavHeight = 0


    //hek the myapp_nav  and see where i defined this activity has capable of receiving value
    //i did that here
    private fun handleDeepLink(intent: Intent) {

        val postId = intent.data?.lastPathSegment ?: return
        val bundle = Bundle().apply {
            putString("postId", postId)
        }
        navController.navigate(R.id.HomeFragment, bundle)

    }


    override fun hideBottomNav() {
        binding.tabLayout.animate()
            .translationY(bottomNavHeight.toFloat()) // move it down by its height
            .setDuration(200) // smooth animation (200ms)
            .start()

    }

    override fun showBottomNav() {
        binding.tabLayout.animate()
            .translationY(0f) // move it back to original position
            .setDuration(200)
            .start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        supportActionBar?.hide()
        setContentView(binding.root)
        Log.d("DEEP_LINK", "MainActivity onCreate: ${intent.data}")


        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment

        navController = navHostFragment.navController
        handleDeepLink(intent)


        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->

            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        binding.tabLayout.post {
            bottomNavHeight = binding.tabLayout.height
        }
        binding.tabLayout.setOnItemSelectedListener {

            when (it.itemId) {
                R.id.homeTab -> navController.navigate(R.id.HomeFragment, null, navOptions {
                    popUpTo(R.id.HomeFragment) { inclusive = false }
                    launchSingleTop = true
                })

                R.id.messageTab -> navController.navigate(R.id.ContactFragment, null, navOptions {
                    popUpTo(R.id.HomeFragment) { inclusive = false }
                    launchSingleTop = true
                }
                )

                R.id.searchTab -> navController.navigate(R.id.Search_fragment, null, navOptions {
                    popUpTo(R.id.HomeFragment) { inclusive = false }
                    launchSingleTop = true
                })

                R.id.profileTab -> navController.navigate(R.id.ProfileFragment, null, navOptions {
                    popUpTo(R.id.HomeFragment) { inclusive = false }
                    launchSingleTop = true
                })
            }
            true


        }
        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (destination.id == R.id.MessageFragment) {
                binding.tabLayout.visibility = View.GONE
            } else {
                binding.tabLayout.visibility = View.VISIBLE
            }
        }

    }


    // Called when an already-existing Activity receives a new App Link Intent
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d("DEEP_LINK", "MainActivity onNewIntent: ${intent.data}")
        handleDeepLink(intent)
    }

}