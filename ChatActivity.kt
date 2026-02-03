package com.yourcompany.mymessenger.presentation.chat

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.yourcompany.mymessenger.R
import com.yourcompany.mymessenger.data.model.LocalMessage
import com.yourcompany.mymessenger.di.ViewModelFactory
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ChatActivity : AppCompatActivity() {

    @Inject
    lateinit var viewModelFactory: ViewModelFactory
    private lateinit var viewModel: ChatViewModel

    // Views
    private lateinit var recyclerViewMessages: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var btnSendMessage: Button
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvConnectionStatus: TextView
    private lateinit var tvUnreadCount: TextView
    private lateinit var btnLogout: Button
    private lateinit var btnClear: Button
    private lateinit var replyContainer: LinearLayout
    private lateinit var tvReplyText: TextView
    private lateinit var tvReplyAuthor: TextView
    private lateinit var btnCancelReply: ImageButton
    private lateinit var tvChatWith: TextView
    private lateinit var btnRefresh: Button
    private lateinit var btnMarkAllRead: Button
    private lateinit var tvSyncStatus: TextView

    private lateinit var adapter: MessageAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        // Инициализация ViewModel
        viewModel = ViewModelProvider(this, viewModelFactory)[ChatViewModel::class.java]

        // Находим все View
        initViews()

        // Настройка RecyclerView
        setupRecyclerView()

        // Настройка слушателей
        setupListeners()

        // Наблюдение за LiveData
        observeViewModel()

        // Загружаем сообщения
        viewModel.loadMessages()
    }

    private fun initViews() {
        recyclerViewMessages = findViewById(R.id.recyclerViewMessages)
        etMessage = findViewById(R.id.etMessage)
        btnSendMessage = findViewById(R.id.btnSendMessage)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        progressBar = findViewById(R.id.progressBar)
        tvConnectionStatus = findViewById(R.id.tvConnectionStatus)
        tvUnreadCount = findViewById(R.id.tvUnreadCount)
        btnLogout = findViewById(R.id.btnLogout)
        btnClear = findViewById(R.id.btnClear)
        replyContainer = findViewById(R.id.llReplyContainer)
        tvReplyText = findViewById(R.id.tvReplyText)
        tvReplyAuthor = findViewById(R.id.tvReplyAuthor)
        btnCancelReply = findViewById(R.id.btnCancelReply)
        tvChatWith = findViewById(R.id.tvChatWith)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnMarkAllRead = findViewById(R.id.btnMarkAllRead)
        tvSyncStatus = findViewById(R.id.tvSyncStatus)

        // Настройка Toolbar
        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Установка названия чата
        val chatId = intent.getStringExtra("chatId") ?: "public_chat"
        val chatName = if (chatId == "public_chat") getString(R.string.public_chat) else "Private Chat"
        tvChatWith.text = "${getString(R.string.chat_with)} $chatName"
    }

    private fun setupRecyclerView() {
        adapter = MessageAdapter(object : MessageAdapter.OnMessageClickListener {
            override fun onMessageClick(message: LocalMessage) {
                // Обработка клика по сообщению
            }

            override fun onMessageLongClick(message: LocalMessage): Boolean {
                // Показать меню действий
                showMessageActions(message)
                return true
            }
        })

        recyclerViewMessages.layoutManager = LinearLayoutManager(this).apply {
            reverseLayout = true
        }
        recyclerViewMessages.adapter = adapter
        recyclerViewMessages.addItemDecoration(MessageItemDecoration())
    }

    private fun setupListeners() {
        btnSendMessage.setOnClickListener {
            val messageText = etMessage.text.toString().trim()
            if (messageText.isNotEmpty()) {
                viewModel.sendMessage(messageText)
                etMessage.text.clear()
                replyContainer.visibility = View.GONE
            }
        }

        btnCancelReply.setOnClickListener {
            replyContainer.visibility = View.GONE
            viewModel.clearReply()
        }

        btnLogout.setOnClickListener {
            viewModel.logout()
            finish()
        }

        btnClear.setOnClickListener {
            viewModel.clearChat()
        }

        btnRefresh.setOnClickListener {
            viewModel.refreshMessages()
        }

        btnMarkAllRead.setOnClickListener {
            viewModel.markAllMessagesAsRead()
        }

        swipeRefresh.setOnRefreshListener {
            viewModel.refreshMessages()
        }

        etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                btnSendMessage.performClick()
                true
            } else {
                false
            }
        }
    }

    private fun observeViewModel() {
        viewModel.messages.observe(this) { messages ->
            adapter.submitList(messages)
            if (messages.isNotEmpty()) {
                recyclerViewMessages.scrollToPosition(messages.size - 1)
            }
        }

        viewModel.isLoading.observe(this) { isLoading ->
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            swipeRefresh.isRefreshing = isLoading
        }

        viewModel.connectionStatus.observe(this) { status ->
            tvConnectionStatus.text = status
            when (status) {
                "connected" -> {
                    tvConnectionStatus.setTextColor(getColor(R.color.success))
                    tvSyncStatus.text = getString(R.string.synced)
                    tvSyncStatus.setTextColor(getColor(R.color.success))
                }
                "disconnected" -> {
                    tvConnectionStatus.setTextColor(getColor(R.color.error))
                    tvSyncStatus.text = getString(R.string.sync_error)
                    tvSyncStatus.setTextColor(getColor(R.color.error))
                }
                else -> {
                    tvConnectionStatus.setTextColor(getColor(R.color.gray_dark))
                    tvSyncStatus.text = getString(R.string.syncing)
                    tvSyncStatus.setTextColor(getColor(R.color.colorPrimary))
                }
            }
        }

        viewModel.unreadCount.observe(this) { count ->
            if (count > 0) {
                tvUnreadCount.text = count.toString()
                tvUnreadCount.visibility = View.VISIBLE
            } else {
                tvUnreadCount.visibility = View.GONE
            }
        }

        viewModel.replyMessage.observe(this) { replyMessage ->
            if (replyMessage != null) {
                tvReplyAuthor.text = replyMessage.senderName
                tvReplyText.text = replyMessage.text
                replyContainer.visibility = View.VISIBLE
            } else {
                replyContainer.visibility = View.GONE
            }
        }

        viewModel.syncStatus.observe(this) { status ->
            tvSyncStatus.text = status
        }

        viewModel.error.observe(this) { error ->
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showMessageActions(message: LocalMessage) {
        // Показать диалог с действиями
        val items = arrayOf("Reply", "Copy", "Delete", "Forward")
        AlertDialog.Builder(this)
            .setTitle("Message Actions")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> viewModel.setReplyMessage(message)
                    1 -> copyMessageToClipboard(message.text)
                    2 -> viewModel.deleteMessage(message.id)
                    3 -> forwardMessage(message)
                }
            }
            .show()
    }

    private fun copyMessageToClipboard(text: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("message", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "Message copied", Toast.LENGTH_SHORT).show()
    }

    private fun forwardMessage(message: LocalMessage) {
        // TODO: Реализовать пересылку сообщения
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}