package com.example.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserDTO {
    private Long id;

    @NotBlank(message = "Username is required")
    private String username;

    private String password;

    private String nickname;

    @Email(message = "Invalid email format")
    private String email;

    private String phone;
    private String avatar;
    private Integer status;
}
