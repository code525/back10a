package freight.atexproject.service;

import freight.atexproject.dtos.CreateSupplierProfileRequest;
import freight.atexproject.dtos.SupplierProfileResponse;
import freight.atexproject.dtos.UpdateSupplierProfileRequest;

import java.util.List;
import java.util.UUID;

public interface SupplierProfileService {

    SupplierProfileResponse create(
            CreateSupplierProfileRequest request,
            String supplierEmail
    );

    SupplierProfileResponse findBySupplier(String supplierEmail);

    SupplierProfileResponse findById(UUID id);

    List<SupplierProfileResponse> findAll();

    SupplierProfileResponse update(
            UpdateSupplierProfileRequest request,
            String supplierEmail
    );

    void delete(String supplierEmail);
}