package freight.atexproject.entity;


import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "supplier_profiles")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class SupplierProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false, unique = true)
    private User supplier;

    @Column(name = "company_name", nullable = false)
    private String companyName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @ElementCollection
    @CollectionTable(
            name = "supplier_profile_categories",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "category")
    @Builder.Default
    private List<String> categories = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "supplier_profile_countries",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "country_code")
    @Builder.Default
    private List<String> countriesServed = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "supplier_profile_incoterms",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "incoterm")
    @Builder.Default
    private List<String> incotermSupported = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "supplier_profile_certifications",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "certification")
    @Builder.Default
    private List<String> certifications = new ArrayList<>();

    @Column(name = "min_quantity")
    private Double minQuantity;

    @Column(name = "max_quantity")
    private Double maxQuantity;

    @Column(name = "unit_of_measure")
    private String unitOfMeasure;

    @Column(name = "experience_years")
    private Integer experienceYears;
}