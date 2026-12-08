package com.gymcrm.web.controller;

import com.gymcrm.service.AccountService;
import com.gymcrm.web.dto.ChangePasswordRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/login")
@Tag(name = "Authentication", description = "Login and password change")
public class AuthController {

    private final AccountService accountService;

    public AuthController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    @Operation(summary = "Login", description = "Returns 200 when the username and password match a Trainee or a Trainer.")
    public void login(@Parameter(description = "Profile username") @RequestParam @NotBlank String username,
                      @Parameter(description = "Profile password") @RequestParam @NotBlank String password) {
        accountService.login(username, password);
    }

    @PutMapping
    @Operation(summary = "Change password", description = "Requires the old password in the body.")
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        accountService.changePassword(request.username(), request.oldPassword(), request.newPassword());
    }
}