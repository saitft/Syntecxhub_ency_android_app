package com.syntecxhub.encryptedchat.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.syntecxhub.encryptedchat.database.ChatDatabase
import com.syntecxhub.encryptedchat.databinding.FragmentConversationListBinding
import com.syntecxhub.encryptedchat.encryption.SecureKeyStorage

class ConversationListFragment : Fragment() {

    private var _binding: FragmentConversationListBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ChatViewModel
    private lateinit var conversationAdapter: ConversationAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentConversationListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupViewModel()
        setupRecyclerView()
        observeConversations()
        setupNewChatButton()
    }

    private fun setupViewModel() {
        val database = ChatDatabase.getDatabase(requireContext())
        val keyStorage = SecureKeyStorage(requireContext())
        val factory = ChatViewModelFactory(database, keyStorage)

        viewModel = ViewModelProvider(this, factory)[ChatViewModel::class.java]
    }

    private fun setupRecyclerView() {
        conversationAdapter = ConversationAdapter { conversation ->
            (activity as? MainActivity)?.openChat(conversation.contactName)
        }

        binding.conversationRecyclerView.apply {
            adapter = conversationAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun observeConversations() {
        viewModel.getAllConversations().observe(viewLifecycleOwner) { conversations ->
            conversationAdapter.submitList(conversations)
        }
    }

    private fun setupNewChatButton() {
        binding.newChatButton.setOnClickListener {
            val dialog = NewChatDialogFragment { contactName ->
                (activity as? MainActivity)?.openChat(contactName)
            }
            dialog.show(parentFragmentManager, "new_chat_dialog")
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
