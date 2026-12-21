package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.PasswordResetRequest;
import lk.acpt.pos.dto.request.StatusUpdateRequest;
import lk.acpt.pos.dto.request.UserCreateRequest;
import lk.acpt.pos.dto.request.UserUpdateRequest;
import lk.acpt.pos.dto.response.UserResponse;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.DuplicateResourceException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.mapper.UserMapper;
import lk.acpt.pos.repository.UserRepository;
import lk.acpt.pos.service.AuthService;
import lk.acpt.pos.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "fullName")).stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return userMapper.toResponse(getUserOrThrow(id));
    }

    @Override
    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .username(username)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .active(true)
                .build();

        User saved = userRepository.save(user);
        log.info("Created user: {} ({})", saved.getUsername(), saved.getRole());
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = getUserOrThrow(id);
        user.setFullName(request.getFullName().trim());
        user.setRole(request.getRole());
        User saved = userRepository.save(user);
        log.info("Updated user: {}", saved.getUsername());
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateStatus(Long id, StatusUpdateRequest request) {
        User user = getUserOrThrow(id);
        User currentUser = authService.getCurrentUser();
        if (user.getId().equals(currentUser.getId()) && Boolean.FALSE.equals(request.getActive())) {
            throw new BusinessException("You cannot deactivate your own account");
        }
        user.setActive(request.getActive());
        User saved = userRepository.save(user);
        log.info("Updated status for user {}: active={}", saved.getUsername(), saved.isActive());
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, PasswordResetRequest request) {
        User user = getUserOrThrow(id);
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Reset password for user: {}", user.getUsername());
    }

    private User getUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
