package com.example.be.core.admin.chat.service;

import com.example.be.core.admin.chat.model.AdminChatResponse;
import com.example.be.core.admin.chat.model.TinNhanResponse;

import java.util.List;
import java.util.Map;

public interface AdminChatService {

    List<AdminChatResponse> getAllConversations(String type, String status, String keyword);
    Map<String, Long> getConversationStats();
    Map<String, Long> getConversationStats(String type);

    List<TinNhanResponse> getMessagesByConversation(String id);

    List<TinNhanResponse> getMessagesBySessionId(String sessionId);

    boolean acceptConversation(String id);

    boolean closeConversation(String id);

    boolean deleteConversation(String id);

    void sendMessage(String conversationId, String text, String senderType, String sessionId, String imageBase64);

    String summarizeConversation(String id);

    List<String> getDynamicWelcomeSuggestions(String sessionId);

    boolean markAsRead(String id);

    Map<String, Object> getCustomerInsights(String conversationId);

    Map<String, Object> updateCustomerNote(String conversationId, String note);
}
