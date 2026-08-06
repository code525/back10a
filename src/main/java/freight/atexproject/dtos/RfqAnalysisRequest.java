package freight.atexproject.dtos;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record RfqAnalysisRequest(
        String rawText,           // texte libre initial du buyer, ex. "Need sugar urgently"
        String title,
        String description,
        String productName,
        String productCategory,
        BigDecimal quantity,
        String unitOfMeasure,
        String destinationCountry,
        String destinationCity,
        String incoterms,
        String certifications,
        String shippingMethod
) {}