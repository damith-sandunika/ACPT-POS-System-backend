package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.PasswordResetRequest;
import lk.acpt.pos.dto.request.StatusUpdateRequest;
import lk.acpt.pos.dto.request.UserCreateRequest;
import lk.acpt.pos.dto.request.UserUpdateRequest;
import lk.acpt.pos.dto.response.UserResponse;

import java.util.List;

public interface UserService {

    List<UserResponse> findAll();

    UserResponse findById(Long id);

    UserResponse create(UserCreateRequest request);

    UserResponse update(Long id, UserUpdateRequest request);

    UserResponse updateStatus(Long id, StatusUpdateRequest request);

    void resetPassword(Long id, PasswordResetRequest request);
}
