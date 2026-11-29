package com.leavemanagement.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuthResponse {
    /**
     * Present for non-browser clients that authenticate with a Bearer token.
     * The web client deliberately ignores it and relies on the httpOnly cookie.
     */
    private String token;
    private Long id;
    private String name;
    private String email;
    private String role;
    private String department;
    private Long companyId;
    private String companyName;
    private String companySlug;
    private boolean mustChangePassword;
}
