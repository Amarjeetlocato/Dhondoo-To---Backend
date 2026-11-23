package com.whoami.launch.controller;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.whoami.launch.dto.StatusDTO;
import com.whoami.launch.enums.MessageStatus;
import com.whoami.launch.payload.ChatMessageDTO;
import com.whoami.launch.payload.TypingDTO;
import com.whoami.launch.service.MessageService;

@Controller
public class ChatController {

    @Autowired
    private MessageService messageService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping({"/messages", "/chat.send"})
    public void receiveChatMessage(@Payload ChatMessageDTO payload, Principal principal) {
        if (principal != null) {
            payload.setSenderId(principal.getName());
        }
        messageService.saveAndSend(payload);
    }

    @MessageMapping("/typing")
    public void handleTyping(TypingDTO dto, Principal principal) {
        if (principal != null) {
            dto.setSenderId(principal.getName());
        }
        if (dto.getReceiverId() != null) {
            String rId = dto.getReceiverId();
            messagingTemplate.convertAndSend("/topic/typing/" + rId, dto);
            if (rId.startsWith("USER_")) {
                messagingTemplate.convertAndSend("/topic/typing/" + rId.substring(5), dto);
            } else {
                messagingTemplate.convertAndSend("/topic/typing/USER_" + rId, dto);
            }
        }
    }
    
    @MessageMapping("/status")
    public void handleStatus(
            StatusDTO dto,
            Principal principal) {

        if (principal != null) {
            dto.setSenderId(principal.getName());
        }

        if (dto.getMessageId() != null && dto.getStatus() != null) {
            try {
                MessageStatus finalStatus =
                        messageService.updateStatus(
                                dto.getMessageId(),
                                dto.getStatus()
                        );
                dto.setStatus(finalStatus);
            } catch (Exception e) {
                System.err.println("⚠️ Could not update message status in DB: " + e.getMessage());
            }
        }

        if (dto.getReceiverId() != null) {
            String rId = dto.getReceiverId();
            messagingTemplate.convertAndSend("/topic/status/" + rId, dto);
            if (rId.startsWith("USER_")) {
                messagingTemplate.convertAndSend("/topic/status/" + rId.substring(5), dto);
            } else {
                messagingTemplate.convertAndSend("/topic/status/USER_" + rId, dto);
            }
        }
    }

    @MessageMapping("/presence")
    public void handlePresence(@Payload java.util.Map<String, Object> payload, Principal principal) {
        Object receiverId = payload.get("receiverId");
        if (receiverId != null) {
            String rId = receiverId.toString();
            messagingTemplate.convertAndSend("/topic/presence/" + rId, payload);
            messagingTemplate.convertAndSend("/topic/status/" + rId, payload);
            if (rId.startsWith("USER_")) {
                messagingTemplate.convertAndSend("/topic/presence/" + rId.substring(5), payload);
                messagingTemplate.convertAndSend("/topic/status/" + rId.substring(5), payload);
            } else {
                messagingTemplate.convertAndSend("/topic/presence/USER_" + rId, payload);
                messagingTemplate.convertAndSend("/topic/status/USER_" + rId, payload);
            }
        }
    }
}
