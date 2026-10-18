package com.estateiq.mobile.chat;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.estateiq.mobile.R;
import com.estateiq.mobile.databinding.ItemChatBubbleBinding;
import com.estateiq.mobile.model.Property;
import com.google.android.material.card.MaterialCardView;
import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnPropertyClickListener {
        void onPropertyClick(@NonNull Property property);
    }

    private final List<ChatMessage> messages = new ArrayList<>();
    private final OnPropertyClickListener propertyClickListener;

    public ChatAdapter(OnPropertyClickListener propertyClickListener) {
        this.propertyClickListener = propertyClickListener;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getType().getValue();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ChatMessage.Type type = ChatMessage.Type.fromValue(viewType);

        switch (type) {
            case USER_TEXT: {
                ItemChatBubbleBinding b = ItemChatBubbleBinding.inflate(inflater, parent, false);
                b.layoutUser.setVisibility(View.VISIBLE);
                return new UserVH(b);
            }
            case ASSISTANT_PROPERTIES: {
                LinearLayout container = new LinearLayout(parent.getContext());
                container.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                container.setOrientation(LinearLayout.VERTICAL);
                float density = parent.getResources().getDisplayMetrics().density;
                container.setPadding((int) (16 * density), (int) (4 * density), (int) (32 * density), (int) (4 * density));
                return new PropertiesVH(container);
            }
            case TYPING: {
                ItemChatBubbleBinding b = ItemChatBubbleBinding.inflate(inflater, parent, false);
                b.layoutTyping.setVisibility(View.VISIBLE);
                return new TypingVH(b);
            }
            case ASSISTANT_TEXT:
            default: {
                ItemChatBubbleBinding b = ItemChatBubbleBinding.inflate(inflater, parent, false);
                b.layoutAssistant.setVisibility(View.VISIBLE);
                return new AssistantVH(b);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        if (holder instanceof UserVH) {
            ((UserVH) holder).bind(message);
        } else if (holder instanceof AssistantVH) {
            ((AssistantVH) holder).bind(message);
        } else if (holder instanceof PropertiesVH) {
            ((PropertiesVH) holder).bind(message, propertyClickListener);
        } else if (holder instanceof TypingVH) {
            ((TypingVH) holder).bind();
        }
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder instanceof TypingVH) {
            ((TypingVH) holder).stopAnimation();
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void setMessages(List<ChatMessage> newMessages) {
        this.messages.clear();
        if (newMessages != null) {
            this.messages.addAll(newMessages);
        }
        notifyDataSetChanged();
    }

    public void addMessage(ChatMessage message) {
        if (message == null) return;
        this.messages.add(message);
        notifyItemInserted(this.messages.size() - 1);
    }

    public void removeTyping() {
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getType() == ChatMessage.Type.TYPING) {
                messages.remove(i);
                notifyItemRemoved(i);
            }
        }
    }

    public boolean isTyping() {
        for (ChatMessage m : messages) {
            if (m.getType() == ChatMessage.Type.TYPING) {
                return true;
            }
        }
        return false;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    // ViewHolders
    static class UserVH extends RecyclerView.ViewHolder {
        private final ItemChatBubbleBinding binding;

        UserVH(ItemChatBubbleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ChatMessage msg) {
            binding.tvUserMessage.setText(msg.getText());
            binding.tvUserTimestamp.setText(msg.getTimestamp());
        }
    }

    static class AssistantVH extends RecyclerView.ViewHolder {
        private final ItemChatBubbleBinding binding;

        AssistantVH(ItemChatBubbleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ChatMessage msg) {
            String text = msg.getText();
            if (text != null && text.contains("**")) {
                String formatted = text.replaceAll("\\*\\*(.*?)\\*\\*", "<b>$1</b>")
                                       .replace("\n", "<br/>");
                binding.tvAssistantMessage.setText(android.text.Html.fromHtml(formatted, android.text.Html.FROM_HTML_MODE_COMPACT));
            } else {
                binding.tvAssistantMessage.setText(text);
            }
            binding.tvAssistantTimestamp.setText(msg.getTimestamp());
        }
    }

    static class PropertiesVH extends RecyclerView.ViewHolder {
        private final LinearLayout container;

        PropertiesVH(LinearLayout container) {
            super(container);
            this.container = container;
        }

        void bind(ChatMessage msg, OnPropertyClickListener listener) {
            container.removeAllViews();
            if (msg.getProperties() == null || msg.getProperties().isEmpty()) {
                return;
            }

            Context context = container.getContext();
            for (Property property : msg.getProperties()) {
                View cardView = createPropertyCard(context, property, listener);
                container.addView(cardView);
            }
        }

        private View createPropertyCard(Context context, Property property, OnPropertyClickListener listener) {
            MaterialCardView card = new MaterialCardView(context);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardLp.setMargins(0, 0, 0, dpToPx(context, 8));
            card.setLayoutParams(cardLp);
            card.setRadius(dpToPx(context, 12));
            card.setStrokeWidth(dpToPx(context, 1));
            card.setStrokeColor(ContextCompat.getColor(context, R.color.cream));
            card.setCardElevation(dpToPx(context, 1));
            card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.white));
            card.setClickable(true);
            card.setFocusable(true);

            TypedValue outValue = new TypedValue();
            context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
            card.setForeground(ContextCompat.getDrawable(context, outValue.resourceId));

            LinearLayout rootLayout = new LinearLayout(context);
            rootLayout.setOrientation(LinearLayout.HORIZONTAL);
            rootLayout.setGravity(Gravity.CENTER_VERTICAL);
            rootLayout.setPadding(
                    dpToPx(context, 10),
                    dpToPx(context, 10),
                    dpToPx(context, 10),
                    dpToPx(context, 10)
            );
            rootLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));

            // Image
            ImageView ivThumb = new ImageView(context);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(
                    dpToPx(context, 56),
                    dpToPx(context, 56)
            );
            ivThumb.setLayoutParams(ivLp);
            ivThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);

            Glide.with(context)
                    .load(property.getImage())
                    .placeholder(R.drawable.placeholder_property)
                    .error(R.drawable.placeholder_property)
                    .transition(com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions.withCrossFade())
                    .transform(new CenterCrop(), new RoundedCorners(dpToPx(context, 8)))
                    .into(ivThumb);

            rootLayout.addView(ivThumb);

            // Middle info
            LinearLayout infoLayout = new LinearLayout(context);
            infoLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            );
            infoLp.setMarginStart(dpToPx(context, 12));
            infoLayout.setLayoutParams(infoLp);

            TextView tvName = new TextView(context);
            tvName.setText(property.getName());
            tvName.setTextColor(ContextCompat.getColor(context, R.color.charcoal));
            tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setMaxLines(1);
            tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);
            infoLayout.addView(tvName);

            String locText = property.getLocation() != null ? property.getLocation() : "";
            if (property.getCity() != null && !property.getCity().isEmpty()) {
                locText = locText.isEmpty() ? property.getCity() : locText + ", " + property.getCity();
            }
            if (!locText.isEmpty()) {
                TextView tvLoc = new TextView(context);
                tvLoc.setText(locText);
                tvLoc.setTextColor(ContextCompat.getColor(context, R.color.stone));
                tvLoc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                tvLoc.setMaxLines(1);
                tvLoc.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams locLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                locLp.topMargin = dpToPx(context, 2);
                tvLoc.setLayoutParams(locLp);
                infoLayout.addView(tvLoc);
            }

            TextView tvPrice = new TextView(context);
            tvPrice.setText(property.getPriceLabel());
            tvPrice.setTextColor(ContextCompat.getColor(context, R.color.olive));
            tvPrice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvPrice.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams priceLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            priceLp.topMargin = dpToPx(context, 2);
            tvPrice.setLayoutParams(priceLp);
            infoLayout.addView(tvPrice);

            rootLayout.addView(infoLayout);

            // Match badge if available
            if (property.getAiMatch() != null && property.getAiMatch().getScore() > 0) {
                TextView tvBadge = new TextView(context);
                tvBadge.setText(property.getAiMatch().getScore() + "% Match");
                tvBadge.setTextColor(ContextCompat.getColor(context, R.color.white));
                tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
                tvBadge.setBackground(ContextCompat.getDrawable(context, R.drawable.badge_olive));
                tvBadge.setPadding(
                        dpToPx(context, 8),
                        dpToPx(context, 4),
                        dpToPx(context, 8),
                        dpToPx(context, 4)
                );
                LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                badgeLp.setMarginStart(dpToPx(context, 8));
                tvBadge.setLayoutParams(badgeLp);
                rootLayout.addView(tvBadge);
            }

            card.addView(rootLayout);

            if (listener != null) {
                card.setOnClickListener(v -> listener.onPropertyClick(property));
            }

            return card;
        }

        private static int dpToPx(Context context, int dp) {
            return (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    dp,
                    context.getResources().getDisplayMetrics()
            );
        }
    }

    static class TypingVH extends RecyclerView.ViewHolder {
        private final ItemChatBubbleBinding binding;
        private final List<Animator> animators = new ArrayList<>();

        TypingVH(ItemChatBubbleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind() {
            startAnimation();
        }

        void startAnimation() {
            stopAnimation();
            animateDot(binding.dot1, 0);
            animateDot(binding.dot2, 200);
            animateDot(binding.dot3, 400);
        }

        private void animateDot(View dot, long delay) {
            ObjectAnimator anim = ObjectAnimator.ofFloat(dot, "alpha", 0.3f, 1.0f, 0.3f);
            anim.setDuration(900);
            anim.setStartDelay(delay);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setRepeatMode(ValueAnimator.RESTART);
            anim.start();
            animators.add(anim);
        }

        void stopAnimation() {
            for (Animator a : animators) {
                a.cancel();
            }
            animators.clear();
        }
    }
}
