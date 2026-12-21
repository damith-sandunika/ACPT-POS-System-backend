package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.ChangePasswordRequest;
import lk.acpt.pos.dto.request.LoginRequest;
import lk.acpt.pos.dto.response.AuthResponse;
import lk.acpt.pos.dto.response.UserResponse;
import lk.acpt.pos.entity.User;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    UserResponse me();

    void changePassword(ChangePasswordRequest request);

    User getCurrentUser();
}
