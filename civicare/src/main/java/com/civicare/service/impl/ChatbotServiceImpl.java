package com.civicare.service.impl;

import com.civicare.dto.ChatMessageResponse;
import com.civicare.exception.ResourceNotFoundException;
import com.civicare.model.*;
import com.civicare.repository.*;
import com.civicare.service.ChatbotService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatbotServiceImpl implements ChatbotService {

    private final ChatbotMessageRepository chatRepo;
    private final UserRepository userRepository;

    // Jalur 1: User → Bot
    @Override
    public ChatMessageResponse userSendMessage(Long userId, String message) {
        User user = findUser(userId);
        chatRepo.save(ChatbotMessage.builder()
                .user(user).sender(SenderType.USER).message(message).build());

        String botReply = generateBotReply(message);
        ChatbotMessage botMsg = chatRepo.save(ChatbotMessage.builder()
                .user(user).sender(SenderType.BOT).message(botReply).build());
        return toResponse(botMsg);
    }

    // Jalur 2: Admin → User
    @Override
    public ChatMessageResponse adminReply(Long userId, String message) {
        User user = findUser(userId);
        ChatbotMessage adminMsg = chatRepo.save(ChatbotMessage.builder()
                .user(user).sender(SenderType.ADMIN).message(message).build());
        return toResponse(adminMsg);
    }

    @Override
    public List<ChatMessageResponse> getConversation(Long userId) {
        return chatRepo.findByUserIdOrderBySentAtAsc(userId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<ChatMessageResponse> getAllConversations() {
        return chatRepo.findAllByOrderBySentAtDesc()
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    private String generateBotReply(String message) {
        String lower = message.toLowerCase();
        if (lower.contains("pengaduan") || lower.contains("lapor"))
            return "Silakan buat pengaduan resmi di menu Pengaduan. Kami akan menangani dalam 1x24 jam.";
        if (lower.contains("status"))
            return "Cek status layanan di menu 'Layanan Saya' dan pilih request yang ingin dicek.";
        if (lower.contains("jam") || lower.contains("buka"))
            return "Jam operasional: Senin–Jumat pukul 08.00–16.00 WIB.";
        if (lower.contains("halo") || lower.contains("hai"))
            return "Halo! Selamat datang di CiviCare. Ada yang bisa kami bantu?";
        return "Terima kasih atas pesan Anda. Tim kami akan segera merespons.";
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan, id: " + userId));
    }

    private ChatMessageResponse toResponse(ChatbotMessage m) {
        ChatMessageResponse res = new ChatMessageResponse();
        res.setId(m.getId()); res.setUserId(m.getUser().getId());
        res.setUserName(m.getUser().getNama()); res.setSender(m.getSender());
        res.setMessage(m.getMessage()); res.setSentAt(m.getSentAt());
        return res;
    }
}