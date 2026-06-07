package com.linhnh35.clockticking.dto;

public record ResetPasswordRequest(String token, String newPassword) {}
