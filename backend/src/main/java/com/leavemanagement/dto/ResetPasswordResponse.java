package com.leavemanagement.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ResetPasswordResponse {
    private Long userId;
    private String name;
    private String email;
    private String temporaryPassword;
    private boolean mustChangePassword;
}
