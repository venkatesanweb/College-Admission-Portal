package com.college.admission.service;

import com.college.admission.dto.request.ChatMessageRequest;
import com.college.admission.dto.response.ChatMessageResponse;
import com.college.admission.entity.ChatMessage;
import com.college.admission.entity.Role;
import com.college.admission.entity.User;
import com.college.admission.repository.ChatMessageRepository;
import com.college.admission.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ChatServiceTest {

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatService chatService;

    private User student;
    private User collegeAdmin;
    private User superAdmin;
    private User departmentAdmin;

    @BeforeEach
    void setUp() {
        Role studentRole = Role.builder().name("ROLE_STUDENT").build();
        Role collegeAdminRole = Role.builder().name("ROLE_COLLEGE_ADMIN").build();
        Role superAdminRole = Role.builder().name("ROLE_SUPER_ADMIN").build();
        Role adminRole = Role.builder().name("ROLE_ADMIN").build();

        student = User.builder().id(1L).fullName("Student").role(studentRole).build();
        collegeAdmin = User.builder().id(2L).fullName("College Admin").role(collegeAdminRole).build();
        superAdmin = User.builder().id(3L).fullName("Super Admin").role(superAdminRole).build();
        departmentAdmin = User.builder().id(4L).fullName("Dept Admin").role(adminRole).department("CS").build();
    }

    @Test
    void studentCannotMessageSuperAdmin() {
        ChatMessageRequest request = new ChatMessageRequest();
        request.setReceiverId(superAdmin.getId());
        request.setContent("Hello");
        request.setBroadcast(false);

        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));

        assertThrows(IllegalStateException.class, () -> {
            chatService.sendMessage(request, student);
        });
    }

    @Test
    void studentCannotMessageCollegeAdmin() {
        ChatMessageRequest request = new ChatMessageRequest();
        request.setReceiverId(collegeAdmin.getId());
        request.setContent("Hello");
        request.setBroadcast(false);

        when(userRepository.findById(collegeAdmin.getId())).thenReturn(Optional.of(collegeAdmin));

        assertThrows(IllegalStateException.class, () -> {
            chatService.sendMessage(request, student);
        });
    }

    @Test
    void studentCannotMessageDepartmentAdminWithoutApplication() {
        ChatMessageRequest request = new ChatMessageRequest();
        request.setReceiverId(departmentAdmin.getId());
        request.setContent("Hello");
        request.setBroadcast(false);

        when(userRepository.findById(departmentAdmin.getId())).thenReturn(Optional.of(departmentAdmin));
        when(userRepository.findDepartmentAdminsForStudent(student.getId())).thenReturn(List.of());

        assertThrows(IllegalStateException.class, () -> {
            chatService.sendMessage(request, student);
        });
    }

    @Test
    void studentCanMessageDepartmentAdminWithApplication() {
        ChatMessageRequest request = new ChatMessageRequest();
        request.setReceiverId(departmentAdmin.getId());
        request.setContent("Hello");
        request.setBroadcast(false);

        when(userRepository.findById(departmentAdmin.getId())).thenReturn(Optional.of(departmentAdmin));
        when(userRepository.findDepartmentAdminsForStudent(student.getId())).thenReturn(List.of(departmentAdmin));

        ChatMessage messageSaved = ChatMessage.builder()
                .id(100L)
                .sender(student)
                .receiver(departmentAdmin)
                .content("Hello")
                .broadcast(false)
                .read(false)
                .build();
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(messageSaved);

        ChatMessageResponse response = chatService.sendMessage(request, student);
        assertNotNull(response);
        assertEquals("Hello", response.getContent());
        assertEquals(departmentAdmin.getId(), response.getReceiverId());
    }
}
