package freight.atexproject.dtos;


import freight.atexproject.enums.UserStatus;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record UpdateUserRequest(

        @Size(min = 2, max = 100, message = "First name must be between 2 and 100 characters")
        String firstName,

        @Size(min = 2, max = 100, message = "Last name must be between 2 and 100 characters")
        String lastName,

        @Size(max = 255, message = "Company name must not exceed 255 characters")
        String companyName,

        @Pattern(regexp = "^[+]?[0-9]{7,15}$", message = "Phone number must be valid")
        String phoneNumber,

        UserStatus status
) {}