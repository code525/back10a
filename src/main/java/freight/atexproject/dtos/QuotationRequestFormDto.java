package freight.atexproject.dtos;


import freight.atexproject.enums.DeliveryTerms;
import freight.atexproject.enums.PaymentOption;
import freight.atexproject.enums.ShippingMethod;
import jakarta.validation.constraints.*;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record QuotationRequestFormDto(

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.0001", message = "Quantity must be greater than 0")
        @Digits(integer = 15, fraction = 4, message = "Quantity format is invalid")
        BigDecimal quantity,

        @NotBlank(message = "Unit of measure is required")
        @Size(max = 50, message = "Unit of measure must not exceed 50 characters")
        String unitOfMeasure,

        @Size(max = 255, message = "Packaging must not exceed 255 characters")
        String packaging,

        @Size(max = 255, message = "Quality/Grade must not exceed 255 characters")
        String qualityGrade,

        @Size(max = 2000, message = "Logistics preferences must not exceed 2000 characters")
        String logisticsPreferences,

        DeliveryTerms incoterms,

        @Future(message = "Desired delivery date must be in the future")
        LocalDate desiredDeliveryDate,

        @Size(max = 100, message = "Destination country must not exceed 100 characters")
        String destinationCountry,

        @Size(max = 100, message = "Destination city must not exceed 100 characters")
        String destinationCity,

        ShippingMethod shippingMethod,

        PaymentOption paymentOption,

        @Size(max = 255, message = "Payment terms must not exceed 255 characters")
        String paymentTerms,

        @Size(max = 2000, message = "Certifications must not exceed 2000 characters")
        String certifications,

        @Size(max = 2000, message = "Additional requirements must not exceed 2000 characters")
        String additionalRequirements,

        @Size(max = 2000, message = "Special conditions must not exceed 2000 characters")
        String specialConditions
) {}