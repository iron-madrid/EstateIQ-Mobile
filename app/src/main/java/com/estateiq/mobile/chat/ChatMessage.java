package com.estateiq.mobile.chat;

import com.estateiq.mobile.model.Property;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatMessage implements Serializable {

    public enum Type {
        USER_TEXT(1),
        ASSISTANT_TEXT(2),
        ASSISTANT_PROPERTIES(3),
        TYPING(4);

        private final int value;

        Type(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }

        public static Type fromValue(int value) {
            for (Type t : values()) {
                if (t.value == value) {
                    return t;
                }
            }
            return ASSISTANT_TEXT;
        }
    }

    private Type type;
    private String text;
    private String timestamp;
    private List<Property> properties;

    public ChatMessage() {
        this.timestamp = formatCurrentTime();
    }

    public ChatMessage(Type type, String text) {
        this.type = type;
        this.text = text;
        this.timestamp = formatCurrentTime();
    }

    public ChatMessage(Type type, List<Property> properties) {
        this.type = type;
        this.properties = properties != null ? properties : new ArrayList<>();
        this.timestamp = formatCurrentTime();
    }

    public static ChatMessage createTyping() {
        return new ChatMessage(Type.TYPING, "");
    }

    private static String formatCurrentTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
        return sdf.format(new Date());
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public List<Property> getProperties() {
        return properties;
    }

    public void setProperties(List<Property> properties) {
        this.properties = properties;
    }

    public static class Request implements Serializable {
        @com.google.gson.annotations.SerializedName("message")
        private String message;
        @com.google.gson.annotations.SerializedName("context")
        private Context context;

        public Request() {}
        public Request(String message, Context context) {
            this.message = message;
            this.context = context;
        }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public Context getContext() { return context; }
        public void setContext(Context context) { this.context = context; }
    }

    public static class Response implements Serializable {
        @com.google.gson.annotations.SerializedName("reply")
        private String reply;
        @com.google.gson.annotations.SerializedName("referencedPropertyIds")
        private List<String> referencedPropertyIds;

        public Response() {
            this.referencedPropertyIds = new ArrayList<>();
        }
        public Response(String reply, List<String> referencedPropertyIds) {
            this.reply = reply;
            this.referencedPropertyIds = referencedPropertyIds != null ? referencedPropertyIds : new ArrayList<>();
        }

        public String getReply() { return reply; }
        public void setReply(String reply) { this.reply = reply; }
        public List<String> getReferencedPropertyIds() { return referencedPropertyIds; }
        public void setReferencedPropertyIds(List<String> referencedPropertyIds) { this.referencedPropertyIds = referencedPropertyIds; }
    }

    public static class Context implements Serializable {
        @com.google.gson.annotations.SerializedName("propertyId")
        private String propertyId;
        @com.google.gson.annotations.SerializedName("previousMessages")
        private List<Pair> previousMessages;

        public Context() {}
        public Context(String propertyId, List<Pair> previousMessages) {
            this.propertyId = propertyId;
            this.previousMessages = previousMessages;
        }

        public String getPropertyId() { return propertyId; }
        public void setPropertyId(String propertyId) { this.propertyId = propertyId; }
        public List<Pair> getPreviousMessages() { return previousMessages; }
        public void setPreviousMessages(List<Pair> previousMessages) { this.previousMessages = previousMessages; }
    }

    public static class Pair implements Serializable {
        @com.google.gson.annotations.SerializedName("role")
        private String role;
        @com.google.gson.annotations.SerializedName("content")
        private String content;

        public Pair() {}
        public Pair(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public static class Session {
        private static Session instance;
        private final List<ChatMessage> messages = new ArrayList<>();
        private String propertyContextId = null;
        private String propertyContextName = null;

        private Session() {}

        public static synchronized Session getInstance() {
            if (instance == null) {
                instance = new Session();
            }
            return instance;
        }

        public List<ChatMessage> getMessages() { return messages; }
        public void add(ChatMessage msg) { messages.add(msg); }
        public void addMessage(ChatMessage msg) { messages.add(msg); }
        public void clear() {
            messages.clear();
            propertyContextId = null;
            propertyContextName = null;
        }
        public boolean isEmpty() { return messages.isEmpty(); }

        public void setPropertyContext(String id, String name) {
            this.propertyContextId = id;
            this.propertyContextName = name;
        }
        public String getPropertyContextId() { return propertyContextId; }
        public String getPropertyContextName() { return propertyContextName; }
        public boolean hasPropertyContext() {
            return propertyContextId != null && !propertyContextId.trim().isEmpty();
        }
        public void clearPropertyContext() {
            this.propertyContextId = null;
            this.propertyContextName = null;
        }
    }
}
