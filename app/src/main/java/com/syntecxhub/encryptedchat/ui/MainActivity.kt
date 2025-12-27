package com.syntecxhub.encryptedchat.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.commit
import com.syntecxhub.encryptedchat.R
import com.syntecxhub.encryptedchat.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                replace(R.id.fragment_container, ConversationListFragment())
            }
        }
    }

    fun openChat(contactName: String) {
        supportFragmentManager.commit {
            replace(R.id.fragment_container, ChatFragment.newInstance(contactName))
            addToBackStack(null)
        }
    }
}
