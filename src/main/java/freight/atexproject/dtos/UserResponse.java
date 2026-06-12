package freight.atexproject.dtos;

import freight.atexproject.enums.Role;
import freight.atexproject.enums.UserStatus;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record UserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        Role role,
        UserStatus status,
        String companyName,
        String phoneNumber,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}