package com.gymcrm.web.dto;

import java.util.List;

public record ApiError(int status, String error, String message, List<String> details) {
}