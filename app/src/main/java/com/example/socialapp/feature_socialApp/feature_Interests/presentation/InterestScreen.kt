package com.example.socialapp.feature_socialApp.feature_Interests.presentation

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.socialapp.MainActivity
import com.example.socialapp.R
import com.example.socialapp.databinding.ActivityInterestBinding
import com.example.socialapp.feature_socialApp.feature_Interests.domain.error.Error
import com.example.socialapp.feature_socialApp.feature_discover_users.presentation.DiscoveryScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class InterestScreen : AppCompatActivity() {
    private val viewModel: InterestViewModel by viewModels()

    //mapping chip id to my enum constant
    private val chipInterestMap = mapOf(
        R.id.technologyChip to Interest.TECHNOLOGY,
        R.id.footballChip to Interest.FOOTBALL,
        R.id.musicChip to Interest.MUSIC,
        R.id.gamingChip to Interest.GAMING,
        R.id.fitnessChip to Interest.FITNESS,
        R.id.moviesChip to Interest.MOVIES,
        R.id.booksChip to Interest.BOOKS,
        R.id.businessChip to Interest.BUSINESS,
        R.id.travelChip to Interest.TRAVEL,
        R.id.fashionChip to Interest.FASHION,
        R.id.photographyChip to Interest.PHOTOGRAPHY,
        R.id.entrepreneurshipChip to Interest.ENTREPRENEURSHIP,
        R.id.artChip to Interest.ART,
        R.id.scienceChip to Interest.SCIENCE,
        R.id.foodChip to Interest.FOOD

    )
    private lateinit var binding: ActivityInterestBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInterestBinding.inflate(layoutInflater)

        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                view.paddingBottom
            )

            insets
        }
        supportActionBar?.hide()


        binding.interestChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->


            val selectedChipSize = checkedIds.size
            for (i in 0 until group.childCount) {

                val chip = group.getChildAt(i)


                if (selectedChipSize == 5 && !checkedIds.contains(chip.id)) {
                    chip.isEnabled = false
                } else {
                    chip.isEnabled = true
                }


            }

            // The conversion of the android hip id (e.g technologyChip) to my enum constant)
            val selectedInterest = checkedIds.mapNotNull {
                chipInterestMap[it]
            }.toSet()
            viewModel.onEvents(InterestEvents.InterestsChanged(selectedInterest))
        }

        binding.continueButton.setOnClickListener {
            viewModel.onEvents(InterestEvents.Continue)
        }

        binding.skipButton.setOnClickListener {
            showSkipInterestDialog()
        }
        binding.errorActionButton.setOnClickListener {
            viewModel.onEvents(InterestEvents.Continue)
        }





        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { interestState ->
                        if (interestState.selectedInterest.size in 3..5) {
                            binding.continueButtonAndProgressBar.isEnabled = true
                            binding.continueButton.isEnabled = true
                        } else {
                            binding.continueButtonAndProgressBar.isEnabled = false
                            binding.continueButton.isEnabled = false
                        }

                        when (interestState.continueButtonState) {
                            ContinueButtonState.Idle -> {
                                binding.continueButton.visibility = View.VISIBLE
                                binding.continueButtonProgress.visibility = View.GONE
                            }

                            ContinueButtonState.IsLoading -> {
                                binding.continueButton.isEnabled = false
                                binding.continueButtonProgress.visibility = View.VISIBLE
                            }

                            ContinueButtonState.Success -> {
                                binding.continueButton.visibility = View.VISIBLE
                                binding.continueButtonProgress.visibility = View.GONE
                                viewModel.onNavigationHandled()
                                val intent =
                                    Intent(this@InterestScreen, DiscoveryScreen::class.java)
                                startActivity(intent)
                            }
                        }

                        when (interestState.error) {
                            Error.Network -> {
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.mainContentLayout.visibility = View.GONE
                                binding.errorTitleTextView.setText(R.string.error_network_title)
                                binding.errorMessageTextView.setText(R.string.error_network_message)
                                binding.errorActionButton.setText(R.string.error_try_again)
                            }

                            Error.PermissionDenied -> {
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.mainContentLayout.visibility = View.GONE
                                binding.errorTitleTextView.setText(R.string.error_permission_denied_title)
                                binding.errorMessageTextView.setText(R.string.error_permission_denied_message)
                                binding.errorActionButton.setText(R.string.error_try_again)
                            }

                            Error.Unknown -> {
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.mainContentLayout.visibility = View.GONE
                                binding.errorTitleTextView.setText(R.string.error_unknown_title)
                                binding.errorMessageTextView.setText(R.string.error_unknown_message)
                                binding.errorActionButton.setText(R.string.error_try_again)

                            }

                            Error.UserNotAuthenticated -> {
                                binding.errorLayout.visibility = View.VISIBLE
                                binding.mainContentLayout.visibility = View.GONE
                                binding.errorTitleTextView.setText(R.string.error_user_not_found_title)
                                binding.errorMessageTextView.setText(R.string.error_user_not_found_message)
                                binding.errorActionButton.setText(R.string.error_back_to_login)

                            }

                            Error.None -> {
                                binding.errorLayout.visibility = View.GONE
                                binding.mainContentLayout.visibility = View.VISIBLE
                            }


                        }
                    }
                }
            }
        }


    }

    private fun showSkipInterestDialog() {
        AlertDialog.Builder(this)
            .setTitle("Skip interests?")
            .setMessage("Skipping this step means we won't be able to use your interests to help you discover people with similar interests.")
            .setNegativeButton("Go back", null)
            .setPositiveButton("Continue anyway") { dialog, _ ->
                val intent = Intent(this@InterestScreen, MainActivity::class.java)
                startActivity(intent)
                dialog.dismiss()
            }.show()

    }
}