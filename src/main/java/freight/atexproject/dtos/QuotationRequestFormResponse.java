package freight.atexproject.dtos;

import freight.atexproject.enums.DeliveryTerms;
import freight.atexproject.enums.PaymentOption;
import freight.atexproject.enums.ShippingMethod;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record QuotationRequestFormResponse(
        BigDecimal quantity,
        String unitOfMeasure,
        String packaging,
        String qualityGrade,
        String logisticsPreferences,
        DeliveryTerms incoterms,
        LocalDate desiredDeliveryDate,
        String destinationCountry,
        String destinationCity,
        ShippingMethod shippingMethod,
        PaymentOption paymentOption,
        String paymentTerms,
        String certifications,
        String additionalRequirements,
        String specialConditions
) {}