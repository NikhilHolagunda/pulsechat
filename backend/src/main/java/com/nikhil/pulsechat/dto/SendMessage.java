package com.nikhil.pulsechat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessage(
        @NotBlank @Size(max = 64) String username,
        @NotBlank @Size(max = 2000) String content
) {}
