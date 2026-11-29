package com.leavemanagement.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SuperAdminResponse {
    private Long id;
    private String name;
    private String email;
    private LocalDateTime createdAt;
}
