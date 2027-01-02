package com.example.socialapp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import androidx.lifecycle.Lifecycle
import com.example.socialapp.databinding.ActivityMainBinding
import com.example.socialapp.feature_socialApp.config.NavigationArgs
import com.example.socialapp.feature_socialApp.feature_conversations.presentation.ConversationViewModel
import com.example.socialapp.feature_socialApp.feature_homeFragment.presentation.HomeFragmentScreen
import com.example.socialapp.feature_socialApp.feature_terms.presentation.TermsGate
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity(), HomeFragmentScreen.BottomNavController {

    @Inject
    lateinit var termsGate: TermsGate
    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private var bottomNavHeight = 0

    private val viewModel : ConversationViewModel by viewModels()


    //check the myapp_nav  and see where i defined this activity has capable of receiving value
    //i did that here
    private fun handleDeepLink(intent: Intent) {

        val postId = intent.data?.lastPathSegment ?: return
        val bundle = Bundle().apply {
            putString("postId", postId)
            // Forward the extras to HomeFragment as navigation arguments.
            // Shared links have no extras, so openComments defaults to false.
            putBoolean("openComments", intent.getBooleanExtra(NavigationArgs.OPEN_COMMENTS, false))
            intent.getStringExtra(NavigationArgs.COMMENT_ID)?.let { putString("commentId", it) }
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
        termsGate.check(this)




        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment

        navController = navHostFragment.navController

        navController.addOnDestinationChangedListener { _, destination, _ ->
            //R.id.HomeFragment is a navigation destination
            //R.id.homeTab is the ID of a tab item.
            val tabId = when (destination.id) {
                R.id.HomeFragment -> R.id.homeTab
                R.id.ConversationFragment -> R.id.conversationsTab
                R.id.Search_fragment -> R.id.searchTab
                R.id.ProfileFragment -> R.id.profileTab
                else -> null
            }
            tabId?.let { binding.tabLayout.menu.findItem(it)?.isChecked = true }
        }

        // Only handle the link on a fresh start; rotation would otherwise replay it
        if (savedInstanceState == null ) {
            handleDeepLink(intent)
        }


        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            val ime = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                maxOf(systemBars.bottom, ime.bottom)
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

                R.id.conversationsTab -> navController.navigate(R.id.ConversationFragment, null, navOptions {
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

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED){
                launch {
                    viewModel.uiState.collect { conversationState ->
                        val totalUnReadMessagesCount  = conversationState.conversations.sumOf { conversation ->
                            conversation.unReadMessagesCount
                        }

                        val badge = binding.tabLayout.getOrCreateBadge(R.id.conversationsTab)
                        badge.number = totalUnReadMessagesCount
                        badge.isVisible = totalUnReadMessagesCount > 0

                        Log.d("UNREAD_BADGE", "Total unread: $totalUnReadMessagesCount")
                    }
                }

            }
        }


        //Handling callback event
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true){
                override fun handleOnBackPressed() {
                    if (navController.currentDestination?.id != R.id.HomeFragment) {

                        navController.navigate(
                            R.id.HomeFragment,
                            null,
                            navOptions {
                                popUpTo(R.id.HomeFragment) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        )

                        binding.tabLayout.selectedItemId = R.id.homeTab

                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        )

    }


    // Called when an already-existing Activity receives a new App Link Intent
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d("DEEP_LINK", "MainActivity onNewIntent: ${intent.data}")
        handleDeepLink(intent)
    }

}