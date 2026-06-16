package freight.atexproject.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record AnswerInquiryRequest(

        @NotBlank(message = "Answer is required")
        @Size(min = 5, max = 5000, message = "Answer must be between 5 and 5000 characters")
        String answer,

        @NotNull(message = "isPublic flag is required")
        Boolean isPublic
) {}