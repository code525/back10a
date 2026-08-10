package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.User;
import freight.atexproject.enums.Role;
import freight.atexproject.enums.UserStatus;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.UserMapper;
import freight.atexproject.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> findAll(Role role, UserStatus status, String search, Pageable pageable) {
        return userRepository.findAllWithFilters(role, status, search, pageable)
                .map(userMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse findById(UUID id) {
        return userRepository.findById(id)
                .map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse findByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    @Override
    @Transactional
    public UserResponse updateCurrentUser(String email, UpdateUserRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        userMapper.updateEntityFromRequest(user, request);
        User updatedUser = userRepository.save(user);

        log.info("User updated (self-service): {}", updatedUser.getEmail());
        return userMapper.toResponse(updatedUser);
    }

    @Override
    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        userMapper.updateEntityFromRequest(user, request);
        User updatedUser = userRepository.save(user);

        log.info("User updated: {}", updatedUser.getEmail());
        return userMapper.toResponse(updatedUser);
    }

    @Override
    @Transactional
    public void deleteUser(UUID id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User", "id", id);
        }
        userRepository.deleteById(id);
        log.info("User deleted with id: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        return userRepository.findByEmail(email)
                .map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    // --- Nouveau : changement d'email en self-service ---
    @Override
    @Transactional
    public UserResponse changeEmail(String currentEmail, ChangeEmailRequest request) {
        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", currentEmail));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessException("Current password is incorrect");
        }

        if (!request.newEmail().equalsIgnoreCase(user.getEmail())
                && userRepository.existsByEmail(request.newEmail())) {
            throw new BusinessException("This email is already in use");
        }

        user.setEmail(request.newEmail());
        User updated = userRepository.save(user);

        log.info("Email changed (self-service) for user id {}: new email {}", updated.getId(), updated.getEmail());
        return userMapper.toResponse(updated);
    }

    // --- Nouveau : changement de mot de passe en self-service ---
    @Override
    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessException("Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        log.info("Password changed (self-service) for user: {}", email);
    }
}