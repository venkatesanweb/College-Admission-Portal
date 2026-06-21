package com.college.admission.service;

import com.college.admission.dto.request.ChatMessageRequest;
import com.college.admission.dto.response.ChatMessageResponse;
import com.college.admission.entity.ChatMessage;
import com.college.admission.entity.User;
import com.college.admission.exception.ResourceNotFoundException;
import com.college.admission.repository.ChatMessageRepository;
import com.college.admission.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatMessageResponse sendMessage(ChatMessageRequest request, User sender) {
        ChatMessage message = ChatMessage.builder()
                .sender(sender)
                .content(request.getContent())
                .broadcast(request.isBroadcast())
                .read(false)
                .build();

        if (!request.isBroadcast()) {
            User receiver = userRepository.findById(request.getReceiverId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getReceiverId()));
                    
            String senderRole = sender.getRole() != null ? sender.getRole().getName() : "";
            String receiverRole = receiver.getRole() != null ? receiver.getRole().getName() : "";

            if (senderRole.equals("ROLE_STUDENT") && receiverRole.equals("ROLE_SUPER_ADMIN")) {
                throw new IllegalStateException("Students cannot message Super Admins directly.");
            }
            if (senderRole.equals("ROLE_STUDENT") && receiverRole.equals("ROLE_COLLEGE_ADMIN")) {
                throw new IllegalStateException("Students cannot message College Admins.");
            }
            if (senderRole.equals("ROLE_STUDENT") && receiverRole.equals("ROLE_ADMIN")) {
                boolean hasApplied = userRepository.findDepartmentAdminsForStudent(sender.getId())
                        .stream().anyMatch(admin -> admin.getId().equals(receiver.getId()));
                if (!hasApplied) {
                    throw new IllegalStateException("Students can only message admins of their own department.");
                }
            }
            if (senderRole.equals("ROLE_SUPER_ADMIN") && (receiverRole.equals("ROLE_STUDENT") || receiverRole.equals("ROLE_ADMIN"))) {
                throw new IllegalStateException("Super Admins can only message College Admins.");
            }
            if (senderRole.equals("ROLE_COLLEGE_ADMIN") && receiverRole.equals("ROLE_COLLEGE_ADMIN")) {
                throw new IllegalStateException("College Admins cannot message each other.");
            }
            if (senderRole.equals("ROLE_ADMIN") && receiverRole.equals("ROLE_ADMIN")) {
                if (sender.getCollege() != null && receiver.getCollege() != null && !sender.getCollege().getId().equals(receiver.getCollege().getId())) {
                    throw new IllegalStateException("Admins cannot message Admins from other colleges.");
                }
                if (sender.getDepartment() != null && receiver.getDepartment() != null && !sender.getDepartment().equals(receiver.getDepartment())) {
                    throw new IllegalStateException("Department Admins can only message other admins in the same department.");
                }
            }
            if (senderRole.equals("ROLE_STUDENT") && receiverRole.equals("ROLE_STUDENT")) {
                if (sender.getCollege() != null && receiver.getCollege() != null && !sender.getCollege().getId().equals(receiver.getCollege().getId())) {
                    throw new IllegalStateException("Students can only message users within their own college.");
                }
            }
            if (senderRole.equals("ROLE_ADMIN") && receiverRole.equals("ROLE_STUDENT")) {
                if (sender.getCollege() == null || sender.getDepartment() == null) {
                    throw new IllegalStateException("Your department or college is not set.");
                }
                boolean hasApplied = userRepository.findStudentsForDepartment(sender.getCollege().getId(), sender.getDepartment())
                        .stream().anyMatch(student -> student.getId().equals(receiver.getId()));
                if (!hasApplied) {
                    throw new IllegalStateException("Department Admins can only message students in their own department.");
                }
            }
            if (senderRole.equals("ROLE_COLLEGE_ADMIN") && receiverRole.equals("ROLE_STUDENT")) {
                if (sender.getCollege() == null) {
                    throw new IllegalStateException("Your college is not set.");
                }
                boolean hasApplied = userRepository.findStudentsForAdminCollege(sender.getCollege().getId())
                        .stream().anyMatch(student -> student.getId().equals(receiver.getId()));
                if (!hasApplied) {
                    throw new IllegalStateException("College Admins can only message students in their own college.");
                }
            }
            
            message.setReceiver(receiver);
        } else {
            String senderRole = sender.getRole() != null ? sender.getRole().getName() : "";
            if (!senderRole.equals("ROLE_COLLEGE_ADMIN")) {
                throw new IllegalStateException("Only College Admins can send broadcasts.");
            }
        }

        message = chatMessageRepository.save(message);
        ChatMessageResponse response = mapToResponse(message);

        if (request.isBroadcast()) {
            messagingTemplate.convertAndSend("/topic/broadcast", response);
        } else {
            messagingTemplate.convertAndSend("/topic/user/" + request.getReceiverId() + "/messages", response);
        }

        return response;
    }

    public List<ChatMessageResponse> getConversation(Long userId1, Long userId2) {
        return chatMessageRepository.findConversation(userId1, userId2).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<ChatMessageResponse> getBroadcasts() {
        return chatMessageRepository.findByBroadcastTrueOrderBySentAtDesc().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<ChatMessageResponse> getUnreadMessages(Long userId) {
        return chatMessageRepository.findUnreadMessages(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public void markAsRead(Long messageId) {
        chatMessageRepository.findById(messageId).ifPresent(m -> {
            m.setRead(true);
            chatMessageRepository.save(m);
        });
    }

    public List<User> getChatPartners(Long userId) {
        java.util.Set<Long> partnerIds = new java.util.HashSet<>();
        partnerIds.addAll(chatMessageRepository.findSenders(userId));
        partnerIds.addAll(chatMessageRepository.findReceivers(userId));
        return partnerIds.isEmpty() ? java.util.List.of() : userRepository.findAllById(partnerIds);
    }

    public List<User> getDepartmentContacts(User currentUser) {
        java.util.Set<User> contacts = new java.util.HashSet<>(getChatPartners(currentUser.getId()));
        
        String roleName = currentUser.getRole() != null ? currentUser.getRole().getName() : "";
        
        if (roleName.equals("ROLE_SUPER_ADMIN")) {
            contacts.addAll(userRepository.findAll().stream().filter(u -> u.getRole() != null && u.getRole().getName().equals("ROLE_COLLEGE_ADMIN")).collect(Collectors.toList()));
        } else if (roleName.equals("ROLE_COLLEGE_ADMIN")) {
            contacts.addAll(userRepository.findAll().stream().filter(u -> u.getRole() != null && u.getRole().getName().equals("ROLE_SUPER_ADMIN")).collect(Collectors.toList()));
            if (currentUser.getCollege() != null) {
                contacts.addAll(userRepository.findAll().stream()
                    .filter(u -> u.getCollege() != null && u.getCollege().getId().equals(currentUser.getCollege().getId()))
                    .filter(u -> u.getRole() != null && u.getRole().getName().equals("ROLE_ADMIN"))
                    .collect(Collectors.toList()));
                
                contacts.addAll(userRepository.findStudentsForAdminCollege(currentUser.getCollege().getId()));
            }
        } else if (roleName.equals("ROLE_ADMIN")) {
            if (currentUser.getCollege() != null) {
                contacts.addAll(userRepository.findAll().stream()
                    .filter(u -> u.getCollege() != null && u.getCollege().getId().equals(currentUser.getCollege().getId()))
                    .filter(u -> u.getRole() != null && u.getRole().getName().equals("ROLE_COLLEGE_ADMIN"))
                    .collect(Collectors.toList()));
                
                if (currentUser.getDepartment() != null) {
                    contacts.addAll(userRepository.findAll().stream()
                        .filter(u -> u.getCollege() != null && u.getCollege().getId().equals(currentUser.getCollege().getId()))
                        .filter(u -> u.getRole() != null && u.getRole().getName().equals("ROLE_ADMIN"))
                        .filter(u -> currentUser.getDepartment().equalsIgnoreCase(u.getDepartment()))
                        .collect(Collectors.toList()));
                    
                    contacts.addAll(userRepository.findStudentsForDepartment(currentUser.getCollege().getId(), currentUser.getDepartment()));
                }
            }
        } else if (roleName.equals("ROLE_STUDENT")) {
            contacts.addAll(userRepository.findDepartmentAdminsForStudent(currentUser.getId()));
        }
        
        contacts.removeIf(u -> u.getId().equals(currentUser.getId()));
        return new java.util.ArrayList<>(contacts);
    }

    private ChatMessageResponse mapToResponse(ChatMessage msg) {
        return ChatMessageResponse.builder()
                .id(msg.getId())
                .senderId(msg.getSender().getId())
                .senderName(msg.getSender().getFullName())
                .receiverId(msg.getReceiver() != null ? msg.getReceiver().getId() : null)
                .receiverName(msg.getReceiver() != null ? msg.getReceiver().getFullName() : null)
                .content(msg.getContent())
                .broadcast(msg.isBroadcast())
                .read(msg.isRead())
                .sentAt(msg.getSentAt())
                .build();
    }
}
