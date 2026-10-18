package com.estateiq.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.chat.ChatAdapter;
import com.estateiq.mobile.chat.ChatMessage;
import com.estateiq.mobile.databinding.ActivityChatBinding;
import com.google.android.material.button.MaterialButton;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.ui.auth.LoginActivity;
import com.estateiq.mobile.ui.detail.PropertyDetailActivity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatActivity extends AppCompatActivity implements ChatAdapter.OnPropertyClickListener {

    public static final String EXTRA_PROPERTY_ID = "property_id";
    public static final String EXTRA_PROPERTY_NAME = "property_name";

    private ActivityChatBinding binding;
    private ChatAdapter chatAdapter;
    private SessionManager sessionManager;
    private ChatMessage.Session chatSession;
    private final Handler rateLimitHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);

        sessionManager = SessionManager.getInstance(this);
        if (!sessionManager.isLoggedIn()) {
            Toast.makeText(this, "Please sign in to chat with Sarthi", Toast.LENGTH_SHORT).show();
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            finish();
            return;
        }

        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        chatSession = ChatMessage.Session.getInstance();

        String propertyId = getIntent().getStringExtra(EXTRA_PROPERTY_ID);
        String propertyName = getIntent().getStringExtra(EXTRA_PROPERTY_NAME);
        if (propertyId != null) {
            chatSession.setPropertyContext(propertyId, propertyName);
        }

        setupToolbar();
        setupChatRecycler();
        setupSuggestionsRecycler();
        setupInputBar();
        setupContextChip();

        if (chatSession.isEmpty()) {
            addInitialMessage();
        } else {
            chatAdapter.setMessages(chatSession.getMessages());
            scrollToBottom();
        }
    }

    private void setupToolbar() {
        binding.toolbarChat.setTitle(R.string.chat_title);
        binding.toolbarChat.setSubtitle("· Your property guide");
        binding.toolbarChat.setNavigationOnClickListener(v -> onBackPressed());

        binding.toolbarChat.getMenu().add(0, 1001, 0, R.string.menu_clear_chat);
        binding.toolbarChat.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1001) {
                showClearChatConfirmation();
                return true;
            }
            return false;
        });
    }

    private void showClearChatConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_chat_title)
                .setMessage(R.string.clear_chat_message)
                .setPositiveButton(R.string.clear_chat_confirm, (dialog, which) -> {
                    chatSession.clear();
                    chatAdapter.setMessages(chatSession.getMessages());
                    addInitialMessage();
                    updateContextChip();
                })
                .setNegativeButton(R.string.clear_chat_cancel, null)
                .show();
    }

    private void setupChatRecycler() {
        chatAdapter = new ChatAdapter(this);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        binding.chatRecycler.setLayoutManager(lm);
        binding.chatRecycler.setAdapter(chatAdapter);
    }

    private void setupSuggestionsRecycler() {
        List<String> suggestions = new ArrayList<>();
        suggestions.add(getString(R.string.chat_suggestion_1));
        suggestions.add(getString(R.string.chat_suggestion_2));
        suggestions.add(getString(R.string.chat_suggestion_3));
        suggestions.add(getString(R.string.chat_suggestion_4));

        SuggestionAdapter suggestionAdapter = new SuggestionAdapter(suggestions, this::sendMessage);
        LinearLayoutManager lm = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        binding.suggestionRecycler.setLayoutManager(lm);
        binding.suggestionRecycler.setAdapter(suggestionAdapter);
    }

    private void setupInputBar() {
        binding.btnSend.setOnClickListener(v -> {
            String text = binding.etMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                binding.etMessage.setText("");
                sendMessage(text);
            }
        });
    }

    private void setupContextChip() {
        binding.contextChipClose.setOnClickListener(v -> {
            chatSession.clearPropertyContext();
            updateContextChip();
        });
        binding.contextChipText.setOnClickListener(v -> {
            if (chatSession.hasPropertyContext()) {
                Intent intent = new Intent(this, PropertyDetailActivity.class);
                intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, chatSession.getPropertyContextId());
                startActivity(intent);
            }
        });
        updateContextChip();
    }

    private void updateContextChip() {
        if (chatSession.hasPropertyContext()) {
            binding.contextChipContainer.setVisibility(View.VISIBLE);
            String name = chatSession.getPropertyContextName();
            String displayText = (name != null && !name.trim().isEmpty()) ? name : chatSession.getPropertyContextId();
            binding.contextChipText.setText(getString(R.string.context_chip_format, displayText) + " ↗");
        } else {
            binding.contextChipContainer.setVisibility(View.GONE);
        }
    }

    private void addInitialMessage() {
        String initialGreeting = getString(R.string.chat_initial_message);
        ChatMessage initialMsg = new ChatMessage(ChatMessage.Type.ASSISTANT_TEXT, initialGreeting);
        chatSession.addMessage(initialMsg);
        chatAdapter.addMessage(initialMsg);
    }

    private void sendMessage(String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }

        // Disable send button for 1s (rate limiting)
        binding.btnSend.setEnabled(false);
        rateLimitHandler.postDelayed(() -> {
            if (binding != null) {
                binding.btnSend.setEnabled(true);
            }
        }, 1000);

        // 1. Append user message
        ChatMessage userMsg = new ChatMessage(ChatMessage.Type.USER_TEXT, text.trim());
        chatSession.addMessage(userMsg);
        chatAdapter.addMessage(userMsg);
        trimConversation();
        scrollToBottom();

        // 2. Show typing indicator
        chatAdapter.addMessage(ChatMessage.createTyping());
        scrollToBottom();

        // 3. Build ChatRequest with last 10 previous messages
        List<ChatMessage.Pair> previousPairs = new ArrayList<>();
        for (ChatMessage msg : chatSession.getMessages()) {
            if (msg == userMsg) {
                continue; // exclude the current message from previous history
            }
            if (msg.getType() == ChatMessage.Type.USER_TEXT) {
                previousPairs.add(new ChatMessage.Pair("user", msg.getText()));
            } else if (msg.getType() == ChatMessage.Type.ASSISTANT_TEXT) {
                previousPairs.add(new ChatMessage.Pair("assistant", msg.getText()));
            }
        }

        if (previousPairs.size() > 10) {
            previousPairs = previousPairs.subList(previousPairs.size() - 10, previousPairs.size());
        }

        ChatMessage.Context context = new ChatMessage.Context(chatSession.getPropertyContextId(), previousPairs);
        ChatMessage.Request request = new ChatMessage.Request(text.trim(), context);

        String token = sessionManager.getAccessToken();
        String bearer = "Bearer " + (token != null ? token : "");

        ApiClient.getApiService().chat(bearer, request).enqueue(new Callback<ChatMessage.Response>() {
            @Override
            public void onResponse(@NonNull Call<ChatMessage.Response> call, @NonNull Response<ChatMessage.Response> response) {
                chatAdapter.removeTyping();

                if (response.isSuccessful() && response.body() != null) {
                    ChatMessage.Response chatResponse = response.body();
                    String reply = chatResponse.getReply();
                    if (reply != null && !reply.trim().isEmpty()) {
                        ChatMessage assistantMsg = new ChatMessage(ChatMessage.Type.ASSISTANT_TEXT, reply.trim());
                        chatSession.addMessage(assistantMsg);
                        chatAdapter.addMessage(assistantMsg);
                        trimConversation();
                        scrollToBottom();
                    }

                    List<String> refIds = chatResponse.getReferencedPropertyIds();
                    if (refIds != null && !refIds.isEmpty()) {
                        fetchReferencedProperties(refIds);
                    }
                } else {
                    ChatMessage errorMsg = new ChatMessage(
                            ChatMessage.Type.ASSISTANT_TEXT,
                            getString(R.string.chat_generic_error)
                    );
                    chatSession.addMessage(errorMsg);
                    chatAdapter.addMessage(errorMsg);
                    trimConversation();
                    scrollToBottom();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ChatMessage.Response> call, @NonNull Throwable t) {
                chatAdapter.removeTyping();
                ChatMessage errorMsg = new ChatMessage(
                        ChatMessage.Type.ASSISTANT_TEXT,
                        getString(R.string.chat_network_error)
                );
                chatSession.addMessage(errorMsg);
                chatAdapter.addMessage(errorMsg);
                trimConversation();
                scrollToBottom();
            }
        });
    }

    private void fetchReferencedProperties(List<String> propertyIds) {
        List<Property> loadedProperties = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger remaining = new AtomicInteger(propertyIds.size());

        for (String id : propertyIds) {
            ApiClient.getApiService().getProperty(id).enqueue(new Callback<Property>() {
                @Override
                public void onResponse(@NonNull Call<Property> call, @NonNull Response<Property> resp) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        loadedProperties.add(resp.body());
                    }
                    checkFinished();
                }

                @Override
                public void onFailure(@NonNull Call<Property> call, @NonNull Throwable t) {
                    checkFinished();
                }

                private void checkFinished() {
                    if (remaining.decrementAndGet() == 0) {
                        runOnUiThread(() -> {
                            if (!loadedProperties.isEmpty()) {
                                ChatMessage propertiesMsg = new ChatMessage(
                                        ChatMessage.Type.ASSISTANT_PROPERTIES,
                                        new ArrayList<>(loadedProperties)
                                );
                                chatSession.addMessage(propertiesMsg);
                                chatAdapter.addMessage(propertiesMsg);
                                trimConversation();
                                scrollToBottom();
                            }
                        });
                    }
                }
            });
        }
    }

    private void trimConversation() {
        while (chatSession.getMessages().size() > 50) {
            chatSession.getMessages().remove(0);
        }
        while (chatAdapter.getMessages().size() > 50) {
            chatAdapter.getMessages().remove(0);
            chatAdapter.notifyItemRemoved(0);
        }
    }

    private void scrollToBottom() {
        int count = chatAdapter.getItemCount();
        if (count > 0 && binding != null && binding.chatRecycler != null) {
            binding.chatRecycler.post(() -> binding.chatRecycler.scrollToPosition(count - 1));
        }
    }

    @Override
    public void onPropertyClick(@NonNull Property property) {
        // Automatically switch active context to the clicked property
        chatSession.setPropertyContext(property.getId(), property.getName());
        updateContextChip();

        Intent intent = new Intent(this, PropertyDetailActivity.class);
        intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, property.getId());
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        rateLimitHandler.removeCallbacksAndMessages(null);
    }

    // Suggestion chip adapter
    private static class SuggestionAdapter extends RecyclerView.Adapter<SuggestionAdapter.SuggestionVH> {

        interface OnSuggestionClickListener {
            void onSuggestionClick(String text);
        }

        private final List<String> items;
        private final OnSuggestionClickListener listener;

        SuggestionAdapter(List<String> items, OnSuggestionClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public SuggestionVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            MaterialButton btn = new MaterialButton(parent.getContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            float d = parent.getResources().getDisplayMetrics().density;
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, (int) (38 * d));
            lp.setMarginStart((int) (4 * d));
            lp.setMarginEnd((int) (6 * d));
            btn.setLayoutParams(lp);
            btn.setCornerRadius((int) (19 * d));
            btn.setStrokeWidth((int) (1 * d));
            int olive = androidx.core.content.ContextCompat.getColor(parent.getContext(), R.color.olive);
            btn.setStrokeColor(android.content.res.ColorStateList.valueOf(olive));
            btn.setTextColor(olive);
            btn.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
            btn.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (4 * d));
            return new SuggestionVH(btn);
        }

        @Override
        public void onBindViewHolder(@NonNull SuggestionVH holder, int position) {
            String text = items.get(position);
            holder.button.setText(text);
            holder.button.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSuggestionClick(text);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class SuggestionVH extends RecyclerView.ViewHolder {
            final MaterialButton button;

            SuggestionVH(MaterialButton btn) {
                super(btn);
                this.button = btn;
            }
        }
    }
}
