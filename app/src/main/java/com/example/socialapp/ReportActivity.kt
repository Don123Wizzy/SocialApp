package com.example.socialapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import com.example.socialapp.databinding.ActivityReportBinding

class ReportActivity : AppCompatActivity() {
    private lateinit var binding: ActivityReportBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        supportActionBar?.hide()
        setContentView(binding.root)


        binding.btnSendReport.setOnClickListener {

            val issueReport = binding.etReportAnIssue.text.toString().trim()


            if (issueReport.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_SENDTO).apply {


                    data = "mailto".toUri()  // allows only email apps to pop out
                    putExtra(Intent.EXTRA_EMAIL, "adejare669@gmail.com")
                    putExtra(Intent.EXTRA_SUBJECT, "App issue report")
                    putExtra(Intent.EXTRA_TEXT, issueReport)

                }
                if (intent.resolveActivity(packageManager) != null) {
                    startActivity(intent)
                } else {
                    Toast.makeText(
                        this@ReportActivity,
                        "No email app found on this device",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else {
                Toast.makeText(this@ReportActivity, "input field required", Toast.LENGTH_SHORT)
                    .show()
            }


        }
    }
}