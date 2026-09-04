package com.example.socialapp

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.socialapp.adapters.ChatAdapter
import com.example.socialapp.data.Chat
import com.example.socialapp.databinding.FragmentChatBinding
import com.google.firebase.firestore.FirebaseFirestore

// TODO: Rename parameter arguments, choose names that match
// the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
private const val ARG_PARAM1 = "param1"
private const val ARG_PARAM2 = "param2"

/**
 * A simple [Fragment] subclass.
 * Use the [ChatFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class ChatFragment : Fragment() {

    private lateinit var adapter: ChatAdapter
    private val contactItem = mutableListOf<Chat>()

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment

        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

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

//        val localContactItem = Chat("", "WharjeBoss", "missed my call yesterday", 10, 2)
//
//        // creating contact collection and adding dummy documents
//        FirebaseFirestore.getInstance().collection("Contact").add(
//            localContactItem
//        ).addOnSuccessListener {
//            Toast.makeText(requireContext(), "Posted contact successfully", Toast.LENGTH_SHORT)
//                .show()
//
//        }.addOnFailureListener { e ->
//            Log.e("Context Error", "Error :  ${e.message}", e)
//            Toast.makeText(requireContext(), "Exception message: ${e.message}", Toast.LENGTH_LONG).show()
//
//        }


        adapter = ChatAdapter(contactItem) // initialization of the class level declared adapter
        binding.rvContact.layoutManager = LinearLayoutManager(context)
        binding.rvContact.adapter = adapter
        retrieveContactPosts()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null

    }

    fun retrieveContactPosts() {
        // retrieving documents back to app
        FirebaseFirestore.getInstance().collection("Contact")
            .get()
            .addOnSuccessListener { querySnapshot ->
                val convertedDocumentToContactObject =
                    querySnapshot.toObjects(Chat::class.java)
                Log.d("Contact Debug", "Fetched ${convertedDocumentToContactObject.size} contacts")

                val contactItemSize = contactItem.size
                contactItem.addAll(convertedDocumentToContactObject)
                adapter.notifyItemRangeInserted(
                    contactItemSize,
                    convertedDocumentToContactObject.size
                )

            }.addOnFailureListener {
                Log.e("Contact Error", "Error while fetching new contacts")
            }

    }


}
