package com.example.socialapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.data.Notification
import com.example.socialapp.adapters.NotificationAdapter
import com.example.socialapp.databinding.ActivityNotificationBinding
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.DocumentChange.Type.ADDED

import com.google.firebase.firestore.FirebaseFirestore

class NotificationActivity : AppCompatActivity() {
    private lateinit var binding : ActivityNotificationBinding
    private lateinit var adapter: NotificationAdapter
    var notification = mutableListOf<Notification>()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()


//        adapter = NotificationAdapter(notification)
//        binding.RcNotification.layoutManager = LinearLayoutManager(this)
//        binding.RcNotification.adapter = adapter



        FirebaseFirestore.getInstance().collection("Notification")
            .orderBy("following", Query.Direction.DESCENDING)
            .addSnapshotListener { listener, error ->
                if (listener != null){
                    val documentChanges = listener.documentChanges
                    for (documentChange in documentChanges){
                        if (documentChange.type == ADDED){
                            val addedDocument = documentChange.document.toObject(Notification::class.java)
                            notification.add(addedDocument)
                            adapter.notifyItemInserted(0)
                        }
                    }
                }else{
                    Toast.makeText(this, "${error?.message}",Toast.LENGTH_SHORT ).show()
                }

        }
    }
}