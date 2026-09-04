package com.example.socialapp

import android.app.Activity
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.socialapp.databinding.ActivitySettingsBinding
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        supportActionBar?.hide()
        setContentView(binding.root)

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



        binding.btnTheme.setOnClickListener {
            var selectedItemIndex = -1 // The -1 value means we have not picked anything

            AlertDialog.Builder(this)
                .setTitle("Choose theme")
                .setSingleChoiceItems(
                    arrayOf("System Default", "Light Mode", "Dark Mode"),
                    -1
                ) { dialogInterface, which -> // we using this "which" parameter to have access to the outer selectedItemIndex variable

                    selectedItemIndex = which // as seen now for the above statement (so here the selectedItemIndex presence is felt inside the function and can be used for further actions)

                }.setPositiveButton("Ok") { dialogInterface, which -> // (This which is used for identifying the nature of the action buttons(ok, cancel or neutral) picked they each have their values -1,-2,-3)

                    val sharedPref = getSharedPreferences("userThemePref", MODE_PRIVATE) // This is one is used to creating a mini storage known as userThemePref
                    sharedPref.edit { putInt("app_theme", selectedItemIndex) }

                    when (selectedItemIndex) {
                        0 -> {
                            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                            recreate()
                        }
                        1 -> {
                            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                            recreate()
                        }

                        2 -> {
                            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                            recreate()
                        }
                    }
                }.setNegativeButton("Cancel") {
                    dialogInterface, which ->
                    dialogInterface.dismiss()
                }.show()

        }
    }
}