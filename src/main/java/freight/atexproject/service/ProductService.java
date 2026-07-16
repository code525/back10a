package freight.atexproject.service;

import freight.atexproject.dtos.CreateProductRequest;
import freight.atexproject.dtos.UpdateProductRequest;
import freight.atexproject.dtos.ValidateProductRequest;
import freight.atexproject.dtos.ProductResponse;
import freight.atexproject.dtos.ProductSummaryResponse;
import freight.atexproject.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface ProductService {

    ProductResponse create(CreateProductRequest request, String supplierEmail);

    ProductResponse findById(UUID id);

    // Buyer: approved catalog only
    Page<ProductSummaryResponse> searchCatalog(String category, String search, Pageable pageable);

    // Supplier: own products
    Page<ProductSummaryResponse> findMyProducts(
            String supplierEmail, ProductStatus status, String search, Pageable pageable
    );

    // Admin: all products
    Page<ProductSummaryResponse> findAll(
            ProductStatus status, UUID supplierId, String search, Pageable pageable
    );

    ProductResponse update(UUID id, UpdateProductRequest request, String supplierEmail);

    ProductResponse validate(UUID id, ValidateProductRequest request, String adminEmail);

    void delete(UUID id, String supplierEmail);

    ProductResponse uploadImage(UUID productId, MultipartFile file, String supplierEmail);



}