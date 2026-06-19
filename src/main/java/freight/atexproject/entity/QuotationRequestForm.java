package freight.atexproject.entity;


import freight.atexproject.enums.DeliveryTerms;
import freight.atexproject.enums.PaymentOption;
import freight.atexproject.enums.ShippingMethod;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuotationRequestForm {

    @Column(name = "quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_of_measure", nullable = false, length = 50)
    private String unitOfMeasure;

    @Column(name = "packaging", length = 255)
    private String packaging;

    @Column(name = "quality_grade", length = 255)
    private String qualityGrade;

    @Column(name = "logistics_preferences", columnDefinition = "TEXT")
    private String logisticsPreferences;

    @Enumerated(EnumType.STRING)
    @Column(name = "incoterms", length = 10)
    private DeliveryTerms incoterms;

    @Column(name = "desired_delivery_date")
    private LocalDate desiredDeliveryDate;

    @Column(name = "destination_country", length = 100)
    private String destinationCountry;

    @Column(name = "destination_city", length = 100)
    private String destinationCity;

    @Enumerated(EnumType.STRING)
    @Column(name = "shipping_method", length = 20)
    private ShippingMethod shippingMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_option", length = 30)
    private PaymentOption paymentOption;

    @Column(name = "payment_terms", length = 255)
    private String paymentTerms;

    @Column(name = "certifications", columnDefinition = "TEXT")
    private String certifications;

    @Column(name = "additional_requirements", columnDefinition = "TEXT")
    private String additionalRequirements;

    @Column(name = "special_conditions", columnDefinition = "TEXT")
    private String specialConditions;
}