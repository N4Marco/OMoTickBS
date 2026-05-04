package com.n4marco.omotickbsserver.shared.response;

/**
 * Error block embedded in ApiResponse when success=false.
 */
public record ApiError(String code, String message) {}
