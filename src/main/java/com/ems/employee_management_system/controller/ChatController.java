package com.ems.employee_management_system.controller;

import com.ems.employee_management_system.dto.ChatMessageDTO;
import com.ems.employee_management_system.dto.SendMessageRequest;
import com.ems.employee_management_system.entity.User;
import com.ems.employee_management_system.repository.UserRepository;
import com.ems.employee_management_system.service.ChatService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class ChatController {

    private final ChatService chatService;
    private final UserRepository userRepository;

    public ChatController(ChatService chatService,
                          UserRepository userRepository) {

        this.chatService = chatService;
        this.userRepository = userRepository;
    }

    @GetMapping("/users")
    @PreAuthorize("isAuthenticated()")
    public List<User> getChatUsers() {
        return userRepository.findAll();
    }

    @PostMapping("/send")
    @PreAuthorize("isAuthenticated()")
    public ChatMessageDTO sendMessage(@RequestBody SendMessageRequest request,
                                      Principal principal) {

        return chatService.sendTextMessage(principal.getName(), request);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ChatMessageDTO uploadMessage(@RequestParam Long receiverId,
                                        @RequestParam String messageType,
                                        @RequestParam MultipartFile file,
                                        Principal principal) {

        return chatService.sendUploadMessage(
                principal.getName(),
                receiverId,
                messageType,
                file
        );
    }

    @GetMapping("/files/{fileName:.+}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> getChatFile(@PathVariable String fileName) {

        Resource resource = chatService.loadChatFile(fileName);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + resource.getFilename() + "\""
                )
                .body(resource);
    }

    @GetMapping("/conversation/{otherUserId}")
    @PreAuthorize("isAuthenticated()")
    public List<ChatMessageDTO> getConversation(@PathVariable Long otherUserId,
                                                Principal principal) {

        return chatService.getConversation(principal.getName(), otherUserId);
    }

    @GetMapping("/unread")
    @PreAuthorize("isAuthenticated()")
    public List<ChatMessageDTO> getUnreadMessages(Principal principal) {
        return chatService.getUnreadMessages(principal.getName());
    }

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Long> getUnreadCount(Principal principal) {
        return Map.of("unreadCount", chatService.getUnreadCount(principal.getName()));
    }
}