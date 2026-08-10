package freight.atexproject.service;


import freight.atexproject.dtos.ChangeEmailRequest;
import freight.atexproject.dtos.ChangePasswordRequest;
import freight.atexproject.dtos.UpdateUserRequest;
import freight.atexproject.dtos.UserResponse;
import freight.atexproject.enums.Role;
import freight.atexproject.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserService {

    Page<UserResponse> findAll(Role role, UserStatus status, String search, Pageable pageable);

    UserResponse findById(UUID id);

    UserResponse findByEmail(String email);

    UserResponse updateCurrentUser(String email, UpdateUserRequest request);

    UserResponse updateUser(UUID id, UpdateUserRequest request);

    void deleteUser(UUID id);

    UserResponse changeEmail(String currentEmail, ChangeEmailRequest request);
    void changePassword(String email, ChangePasswordRequest request);

    UserResponse getCurrentUser(String email);
}
