package freight.atexproject.dtos;

import freight.atexproject.enums.InquiryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.util.UUID;

@Builder
public record CreateInquiryRequest(

        @NotNull(message = "RFQ ID is required")
        UUID rfqId,

        @NotNull(message = "Inquiry type is required")
        InquiryType type,

        @NotBlank(message = "Subject is required")
        @Size(min = 5, max = 255, message = "Subject must be between 5 and 255 characters")
        String subject,

        @NotBlank(message = "Question is required")
        @Size(min = 10, max = 5000, message = "Question must be between 10 and 5000 characters")
        String question,

        Boolean isPublic
) {}