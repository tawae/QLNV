package com.example.demo.dto;

import lombok.Data;
import jakarta.validation.constraints.Pattern;

@Data
public class RegisterRequest {
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$", message = "Invalid email format")
    private String email;

    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{6,}$", message = "Password must be at least 6 characters, contain at least one letter and one number")
    private String password;

    private String fullName;

    @Pattern(regexp = "^(0|\\+84)(3|5|7|8|9)\\d{8}$", message = "Invalid phone number")
    private String phone;
}
