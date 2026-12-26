package com.example.notes.auth.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(@Size(max = 50) String displayName) {}
