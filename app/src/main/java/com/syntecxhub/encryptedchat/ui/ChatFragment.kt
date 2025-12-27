package com.syntecxhub.encryptedchat.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.syntecxhub.encryptedchat.database.ChatDatabase
import com.syntecxhub.encryptedchat.databinding.FragmentChatBinding
import com.syntecxhub.encryptedchat.encryption.SecureKeyStorage

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ChatViewModel
    private lateinit var messageAdapter: MessageAdapter

    companion object {
        private const val ARG_CONTACT_NAME = "contact_name"

        fun newInstance(contactName: String): ChatFragment {
            return ChatFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_CONTACT_NAME, contactName)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val contactName = arguments?.getString(ARG_CONTACT_NAME) ?: return
        setupViewModel(contactName)
        setupRecyclerView()
        setupMessageInput()
        setupBackButton()
        observeMessages()
    }

    private fun setupViewModel(contactName: String) {
        val database = ChatDatabase.getDatabase(requireContext())
        val keyStorage = SecureKeyStorage(requireContext())
        val factory = ChatViewModelFactory(database, keyStorage)

        viewModel = ViewModelProvider(this, factory)[ChatViewModel::class.java]
        viewModel.setCurrentContact(contactName)
        binding.contactNameTextView.text = contactName
    }

    private fun setupRecyclerView() {
        messageAdapter = MessageAdapter(
            onDeleteClick = { message ->
                viewModel.deleteMessage(message.id) { error ->
                    showError(error)
                }
            },
            getFormattedTime = { timestamp -> viewModel.getFormattedTime(timestamp) }
        )

        binding.messagesRecyclerView.apply {
            adapter = messageAdapter
            layoutManager = LinearLayoutManager(requireContext()).apply {
                reverseLayout = true
            }
        }
    }

    private fun setupMessageInput() {
        binding.sendButton.setOnClickListener {
            val messageText = binding.messageEditText.text.toString().trim()
            if (messageText.isEmpty()) {
                showError("Message cannot be empty")
                return@setOnClickListener
            }

            viewModel.sendMessage(messageText) { error ->
                showError(error)
            }
            binding.messageEditText.text.clear()
        }

        binding.clearHistoryButton.setOnClickListener {
            val contactName = binding.contactNameTextView.text.toString()
            viewModel.clearConversation(contactName) { error ->
                showError(error)
            }
        }
    }

    private fun setupBackButton() {
        binding.backButton.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun observeMessages() {
        viewModel.getMessagesWithContact().observe(viewLifecycleOwner) { messages ->
            messageAdapter.submitList(messages.reversed())
            if (messages.isNotEmpty()) {
                binding.messagesRecyclerView.scrollToPosition(0)
            }
        }
    }

    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
