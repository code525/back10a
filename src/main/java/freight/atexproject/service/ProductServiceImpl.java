package freight.atexproject.service;

import freight.atexproject.dtos.CreateProductRequest;
import freight.atexproject.dtos.UpdateProductRequest;
import freight.atexproject.dtos.ValidateProductRequest;
import freight.atexproject.dtos.ProductResponse;
import freight.atexproject.dtos.ProductSummaryResponse;
import freight.atexproject.entity.Product;
import freight.atexproject.entity.User;
import freight.atexproject.enums.ProductStatus;
import freight.atexproject.enums.Role;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.ProductMapper;
import freight.atexproject.repository.ProductRepository;
import freight.atexproject.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final UserRepository    userRepository;
    private final ProductMapper     productMapper;

    public ProductServiceImpl(
            ProductRepository productRepository,
            UserRepository userRepository,
            ProductMapper productMapper
    ) {
        this.productRepository = productRepository;
        this.userRepository    = userRepository;
        this.productMapper     = productMapper;
    }

    @Override
    @Transactional
    public ProductResponse create(CreateProductRequest request, String supplierEmail) {
        User supplier = loadUser(supplierEmail);

        if (supplier.getRole() != Role.SUPPLIER) {
            throw new BusinessException("Only suppliers can create products");
        }

        Product product = productMapper.toEntity(request);
        product.setSupplier(supplier);
        product.setStatus(ProductStatus.PENDING_VALIDATION);

        Product saved = productRepository.save(product);
        log.info("Product created: {} by supplier: {}", saved.getName(), supplierEmail);

        return productMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findById(UUID id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> searchCatalog(String category, String search, Pageable pageable) {
        return productRepository.findApprovedWithFilters(category, search, pageable)
                .map(productMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> findMyProducts(
            String supplierEmail, ProductStatus status, String search, Pageable pageable
    ) {
        User supplier = loadUser(supplierEmail);
        return productRepository.findBySupplierWithFilters(supplier.getId(), status, search, pageable)
                .map(productMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> findAll(
            ProductStatus status, UUID supplierId, String search, Pageable pageable
    ) {
        return productRepository.findAllWithFilters(status, supplierId, search, pageable)
                .map(productMapper::toSummaryResponse);
    }

    @Override
    @Transactional
    public ProductResponse update(UUID id, UpdateProductRequest request, String userEmail) {
        Product product = loadProductForModification(id, userEmail);

        if (product.getStatus() != ProductStatus.PENDING_VALIDATION
                && product.getStatus() != ProductStatus.REJECTED) {
            throw new BusinessException(
                    "Only PENDING_VALIDATION or REJECTED products can be updated. Current status: "
                            + product.getStatus()
            );
        }

        productMapper.updateEntityFromRequest(product, request);

        if (product.getStatus() == ProductStatus.REJECTED) {
            product.setStatus(ProductStatus.PENDING_VALIDATION);
            product.setRejectionReason(null);
        }

        Product saved = productRepository.save(product);
        log.info("Product updated: {}", saved.getName());

        return productMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProductResponse validate(UUID id, ValidateProductRequest request, String adminEmail) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        User admin = loadUser(adminEmail);

        if (admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Only admins can validate products");
        }

        if (product.getStatus() != ProductStatus.PENDING_VALIDATION) {
            throw new BusinessException(
                    "Only PENDING_VALIDATION products can be validated. Current status: "
                            + product.getStatus()
            );
        }

        ProductStatus decision = request.decision();

        if (decision != ProductStatus.APPROVED && decision != ProductStatus.REJECTED) {
            throw new BusinessException("Decision must be APPROVED or REJECTED");
        }

        if (decision == ProductStatus.REJECTED
                && (request.rejectionReason() == null || request.rejectionReason().isBlank())) {
            throw new BusinessException("Rejection reason is required when rejecting a product");
        }

        product.setStatus(decision);
        product.setValidatedBy(admin);
        product.setValidatedAt(LocalDateTime.now());
        product.setRejectionReason(request.rejectionReason());

        Product saved = productRepository.save(product);
        log.info("Product {} {} by admin {}", saved.getName(), decision, adminEmail);

        return productMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(UUID id, String userEmail) {
        Product product = loadProductForModification(id, userEmail);

        if (product.getStatus() != ProductStatus.PENDING_VALIDATION
                && product.getStatus() != ProductStatus.REJECTED) {
            throw new BusinessException(
                    "Only PENDING_VALIDATION or REJECTED products can be deleted. Current status: "
                            + product.getStatus()
            );
        }

        productRepository.delete(product);
        log.info("Product deleted: {} by: {}", product.getName(), userEmail);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private Product loadProductForModification(UUID id, String userEmail) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        User user = loadUser(userEmail);

        if (user.getRole() == Role.ADMIN) {
            return product;
        }

        if (!product.getSupplier().getEmail().equals(userEmail)) {
            throw new BusinessException("Access denied: product does not belong to the current supplier");
        }

        return product;
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}