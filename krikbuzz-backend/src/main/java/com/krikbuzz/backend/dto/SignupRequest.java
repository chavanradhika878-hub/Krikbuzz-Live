package com.krikbuzz.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
    @Email @NotBlank String email,
    @Size(min = 8, max = 100) String password,
    @NotBlank @Size(max = 100) String name
) {
}
