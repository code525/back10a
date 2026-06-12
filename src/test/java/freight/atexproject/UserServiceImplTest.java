package freight.atexproject;


import freight.atexproject.dtos.UpdateUserRequest;
import freight.atexproject.dtos.UserResponse;
import freight.atexproject.entity.User;
import freight.atexproject.enums.Role;
import freight.atexproject.enums.UserStatus;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.UserMapper;
import freight.atexproject.repository.UserRepository;
import freight.atexproject.service.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService Tests")
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private UserResponse userResponse;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();

//        user = User.builder()
//                .firstName("Jane")
//                .lastName("Smith")
//                .email("jane.smith@example.com")
//                .role(Role.SUPPLIER)
//                .status(UserStatus.ACTIVE)
//                .build();

        userResponse = new UserResponse(
                userId,
                "Jane",
                "Smith",
                "jane.smith@example.com",
                Role.SUPPLIER,
                UserStatus.ACTIVE,
                null,
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    @Nested
    @DisplayName("findAll()")
    class FindAllTests {

        @Test
        @DisplayName("Should return paginated user list")
        void shouldReturnPaginatedUserList() {
            Pageable pageable = PageRequest.of(0, 20);
            Page<User> userPage = new PageImpl<>(List.of(user));

            given(userRepository.findAllWithFilters(null, null, null, pageable)).willReturn(userPage);
            given(userMapper.toResponse(user)).willReturn(userResponse);

            Page<UserResponse> result = userService.findAll(null, null, null, pageable);

            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).email()).isEqualTo("jane.smith@example.com");
        }
    }

    @Nested
    @DisplayName("findById()")
    class FindByIdTests {

        @Test
        @DisplayName("Should return user when found")
        void shouldReturnUserWhenFound() {
            given(userRepository.findById(userId)).willReturn(Optional.of(user));
            given(userMapper.toResponse(user)).willReturn(userResponse);

            UserResponse result = userService.findById(userId);

            assertThat(result).isNotNull();
            assertThat(result.email()).isEqualTo("jane.smith@example.com");
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when user not found")
        void shouldThrowExceptionWhenUserNotFound() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> userService.findById(userId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("User");
        }
    }

    @Nested
    @DisplayName("updateUser()")
    class UpdateUserTests {

        @Test
        @DisplayName("Should update user successfully")
        void shouldUpdateUserSuccessfully() {
            UpdateUserRequest updateRequest = UpdateUserRequest.builder()
                    .firstName("Jane Updated")
                    .status(UserStatus.INACTIVE)
                    .build();

            given(userRepository.findById(userId)).willReturn(Optional.of(user));
            given(userRepository.save(user)).willReturn(user);
            given(userMapper.toResponse(user)).willReturn(userResponse);

            UserResponse result = userService.updateUser(userId, updateRequest);

            assertThat(result).isNotNull();
            then(userMapper).should().updateEntityFromRequest(user, updateRequest);
            then(userRepository).should().save(user);
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when updating non-existent user")
        void shouldThrowExceptionWhenUpdatingNonExistentUser() {
            UpdateUserRequest updateRequest = UpdateUserRequest.builder().firstName("X").build();

            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> userService.updateUser(userId, updateRequest))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("deleteUser()")
    class DeleteUserTests {

        @Test
        @DisplayName("Should delete user successfully")
        void shouldDeleteUserSuccessfully() {
            given(userRepository.existsById(userId)).willReturn(true);
            willDoNothing().given(userRepository).deleteById(userId);

            assertThatCode(() -> userService.deleteUser(userId)).doesNotThrowAnyException();

            then(userRepository).should().deleteById(userId);
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when deleting non-existent user")
        void shouldThrowExceptionWhenDeletingNonExistentUser() {
            given(userRepository.existsById(userId)).willReturn(false);

            assertThatThrownBy(() -> userService.deleteUser(userId))
                    .isInstanceOf(ResourceNotFoundException.class);

            then(userRepository).should(never()).deleteById(any());
        }
    }
}