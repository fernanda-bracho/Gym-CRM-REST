package com.gymcrm.service;

public interface AccountService {

    void login(String username, String password);

    void changePassword(String username, String oldPassword, String newPassword);
}