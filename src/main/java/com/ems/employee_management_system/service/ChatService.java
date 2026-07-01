package com.ems.employee_management_system.service;

import com.ems.employee_management_system.dto.ChatMessageDTO;
import com.ems.employee_management_system.dto.SendMessageRequest;
import com.ems.employee_management_system.entity.ChatMessage;
import com.ems.employee_management_system.entity.MessageType;
import com.ems.employee_management_system.entity.User;
import com.ems.employee_management_system.repository.ChatMessageRepository;
import com.ems.employee_management_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Value("${ems.upload-dir:uploads/chat}")
    private String uploadDir;

    public ChatService(ChatMessageRepository chatMessageRepository,
                       UserRepository userRepository,
                       NotificationService notificationService) {

        this.chatMessageRepository = chatMessageRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public ChatMessageDTO sendTextMessage(String senderUsername,
                                          SendMessageRequest request) {

        if (request.getReceiverId() == null) {
            throw new RuntimeException("Receiver is required");
        }

        if (request.getContent() == null || request.getContent().isBlank()) {
            throw new RuntimeException("Message cannot be empty");
        }

        User sender = getUserByUsername(senderUsername);
        User receiver = getUserById(request.getReceiverId());

        if (sender.getId().equals(receiver.getId())) {
            throw new RuntimeException("You cannot send a message to yourself");
        }

        ChatMessage message = new ChatMessage();

        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(request.getContent());
        message.setMessageType(MessageType.TEXT);
        message.setReadByReceiver(false);

        ChatMessage savedMessage = chatMessageRepository.save(message);

        notifyReceiver(receiver, sender, request.getContent());

        return toDto(savedMessage);
    }

    public ChatMessageDTO sendUploadMessage(String senderUsername,
                                            Long receiverId,
                                            String messageTypeText,
                                            MultipartFile file) {

        if (receiverId == null) {
            throw new RuntimeException("Receiver is required");
        }

        if (file == null || file.isEmpty()) {
            throw new RuntimeException("File is required");
        }

        User sender = getUserByUsername(senderUsername);
        User receiver = getUserById(receiverId);

        if (sender.getId().equals(receiver.getId())) {
            throw new RuntimeException("You cannot send a message to yourself");
        }

        MessageType messageType = parseMessageType(messageTypeText);

        try {
            Path uploadPath = Paths.get(uploadDir)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(uploadPath);

            String originalFileName = file.getOriginalFilename();

            if (originalFileName == null || originalFileName.isBlank()) {
                originalFileName = "file";
            }

            originalFileName = originalFileName.replaceAll("[^a-zA-Z0-9._-]", "_");

            String storedFileName = UUID.randomUUID() + "_" + originalFileName;

            Path targetPath = uploadPath.resolve(storedFileName);

            file.transferTo(targetPath.toFile());

            ChatMessage message = new ChatMessage();

            message.setSender(sender);
            message.setReceiver(receiver);
            message.setContent(originalFileName);
            message.setMessageType(messageType);
            message.setAttachmentFileName(originalFileName);
            message.setAttachmentUrl("/api/messages/files/" + storedFileName);
            message.setReadByReceiver(false);

            ChatMessage savedMessage = chatMessageRepository.save(message);

            String notificationText;

            if (messageType == MessageType.VOICE) {
                notificationText = "Sent you a voice message";
            } else if (messageType == MessageType.IMAGE) {
                notificationText = "Sent you an image";
            } else {
                notificationText = "Sent you a file";
            }

            notifyReceiver(receiver, sender, notificationText);

            return toDto(savedMessage);

        } catch (Exception e) {
            throw new RuntimeException("Could not upload file: " + e.getMessage());
        }
    }

    public Resource loadChatFile(String fileName) {
        try {
            Path filePath = Paths.get(uploadDir)
                    .toAbsolutePath()
                    .normalize()
                    .resolve(fileName)
                    .normalize();

            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists()) {
                throw new RuntimeException("File not found");
            }

            return resource;

        } catch (Exception e) {
            throw new RuntimeException("File not found");
        }
    }

    public List<ChatMessageDTO> getConversation(String currentUsername,
                                                Long otherUserId) {

        User currentUser = getUserByUsername(currentUsername);
        User otherUser = getUserById(otherUserId);

        List<ChatMessage> messages =
                chatMessageRepository.findConversation(currentUser, otherUser);

        for (ChatMessage message : messages) {
            if (message.getReceiver().getId().equals(currentUser.getId())) {
                message.setReadByReceiver(true);
            }
        }

        chatMessageRepository.saveAll(messages);

        return messages.stream()
                .map(this::toDto)
                .toList();
    }

    public List<ChatMessageDTO> getUnreadMessages(String currentUsername) {

        User currentUser = getUserByUsername(currentUsername);

        return chatMessageRepository
                .findByReceiverAndReadByReceiverFalseOrderBySentAtDesc(currentUser)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public long getUnreadCount(String currentUsername) {

        User currentUser = getUserByUsername(currentUsername);

        return chatMessageRepository.countByReceiverAndReadByReceiverFalse(currentUser);
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private MessageType parseMessageType(String messageTypeText) {
        if (messageTypeText == null || messageTypeText.isBlank()) {
            return MessageType.FILE;
        }

        try {
            return MessageType.valueOf(messageTypeText.toUpperCase());
        } catch (Exception e) {
            return MessageType.FILE;
        }
    }

    private void notifyReceiver(User receiver, User sender, String message) {
        notificationService.notify(
                receiver.getUsername(),
                "New message from " + sender.getUsername(),
                message,
                "MESSAGE",
                "messages",
                sender.getId().toString()
        );
    }

    private ChatMessageDTO toDto(ChatMessage message) {

        ChatMessageDTO dto = new ChatMessageDTO();

        dto.setId(message.getId());

        dto.setSenderId(message.getSender().getId());
        dto.setSenderUsername(message.getSender().getUsername());

        dto.setReceiverId(message.getReceiver().getId());
        dto.setReceiverUsername(message.getReceiver().getUsername());

        dto.setContent(message.getContent());

        if (message.getMessageType() != null) {
            dto.setMessageType(message.getMessageType().name());
        }

        dto.setAttachmentFileName(message.getAttachmentFileName());
        dto.setAttachmentUrl(message.getAttachmentUrl());

        dto.setReadByReceiver(message.getReadByReceiver());
        dto.setSentAt(message.getSentAt());

        return dto;
    }
}