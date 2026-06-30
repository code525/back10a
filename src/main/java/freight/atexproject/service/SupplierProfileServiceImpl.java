package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.SupplierProfile;
import freight.atexproject.entity.User;
import freight.atexproject.enums.Role;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.SupplierProfileMapper;
import freight.atexproject.repository.SupplierProfileRepository;
import freight.atexproject.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class SupplierProfileServiceImpl implements SupplierProfileService{

    private final SupplierProfileRepository supplierProfileRepository;
    private final UserRepository            userRepository;
    private final SupplierProfileMapper     supplierProfileMapper;

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    @Transactional
    public SupplierProfileResponse create(CreateSupplierProfileRequest request, String supplierEmail) {
        User supplier = loadUser(supplierEmail);

        if (supplier.getRole() != Role.SUPPLIER) {
            throw new BusinessException("Only suppliers can create a profile");
        }

        if (supplierProfileRepository.existsBySupplierId(supplier.getId())) {
            throw new BusinessException("A profile already exists for this supplier");
        }

        SupplierProfile profile = SupplierProfile.builder()
                .supplier(supplier)
                .companyName(request.companyName())
                .description(request.description())
                .categories(request.categories() != null ? request.categories() : List.of())
                .countriesServed(request.countriesServed() != null ? request.countriesServed() : List.of())
                .incotermSupported(request.incotermSupported() != null ? request.incotermSupported() : List.of())
                .certifications(request.certifications() != null ? request.certifications() : List.of())
                .minQuantity(request.minQuantity())
                .maxQuantity(request.maxQuantity())
                .unitOfMeasure(request.unitOfMeasure())
                .experienceYears(request.experienceYears())
                .build();

        SupplierProfile saved = supplierProfileRepository.save(profile);
        log.info("SupplierProfile created for supplier: {}", supplierEmail);

        return supplierProfileMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public SupplierProfileResponse findBySupplier(String supplierEmail) {
        User supplier = loadUser(supplierEmail);
        SupplierProfile profile = supplierProfileRepository.findBySupplierId(supplier.getId())
                .orElseThrow(() -> new ResourceNotFoundException("SupplierProfile", "supplierId", supplier.getId()));
        return supplierProfileMapper.toResponse(profile);
    }

    @Transactional(readOnly = true)
    public SupplierProfileResponse findById(UUID id) {
        return supplierProfileRepository.findById(id)
                .map(supplierProfileMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierProfile", "id", id));
    }

    @Transactional(readOnly = true)
    public List<SupplierProfileResponse> findAll() {
        return supplierProfileRepository.findAll()
                .stream()
                .map(supplierProfileMapper::toResponse)
                .toList();
    }

    // -------------------------------------------------------------------------
    // Update
    // -------------------------------------------------------------------------

    @Transactional
    public SupplierProfileResponse update(UpdateSupplierProfileRequest request, String supplierEmail) {
        User supplier = loadUser(supplierEmail);
        SupplierProfile profile = supplierProfileRepository.findBySupplierId(supplier.getId())
                .orElseThrow(() -> new ResourceNotFoundException("SupplierProfile", "supplierId", supplier.getId()));

        if (request.companyName()     != null) profile.setCompanyName(request.companyName());
        if (request.description()     != null) profile.setDescription(request.description());
        if (request.categories()      != null) profile.setCategories(request.categories());
        if (request.countriesServed() != null) profile.setCountriesServed(request.countriesServed());
        if (request.incotermSupported() != null) profile.setIncotermSupported(request.incotermSupported());
        if (request.certifications()  != null) profile.setCertifications(request.certifications());
        if (request.minQuantity()     != null) profile.setMinQuantity(request.minQuantity());
        if (request.maxQuantity()     != null) profile.setMaxQuantity(request.maxQuantity());
        if (request.unitOfMeasure()   != null) profile.setUnitOfMeasure(request.unitOfMeasure());
        if (request.experienceYears() != null) profile.setExperienceYears(request.experienceYears());

        SupplierProfile saved = supplierProfileRepository.save(profile);
        log.info("SupplierProfile updated for supplier: {}", supplierEmail);

        return supplierProfileMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Delete
    // -------------------------------------------------------------------------

    @Transactional
    public void delete(String supplierEmail) {
        User supplier = loadUser(supplierEmail);
        SupplierProfile profile = supplierProfileRepository.findBySupplierId(supplier.getId())
                .orElseThrow(() -> new ResourceNotFoundException("SupplierProfile", "supplierId", supplier.getId()));
        supplierProfileRepository.delete(profile);
        log.info("SupplierProfile deleted for supplier: {}", supplierEmail);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}