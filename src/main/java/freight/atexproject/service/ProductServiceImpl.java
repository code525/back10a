package freight.atexproject.service;

import freight.atexproject.dtos.CreateProductRequest;
import freight.atexproject.dtos.UpdateProductRequest;
import freight.atexproject.dtos.ValidateProductRequest;
import freight.atexproject.dtos.ProductResponse;
import freight.atexproject.dtos.ProductSummaryResponse;
import freight.atexproject.entity.Product;
import freight.atexproject.enums.PriceType;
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
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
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

        validatePricing(request.priceType(), request.unitPrice(), request.maxPrice()); // ← ajouté ici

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
        Pageable unsorted = org.springframework.data.domain.PageRequest.of(
                pageable.getPageNumber(), pageable.getPageSize()
        );
        return productRepository.findApprovedWithFuzzySearch(search, unsorted)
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

        PriceType effectivePriceType = request.priceType() != null ? request.priceType() : product.getPriceType();
        BigDecimal effectiveUnitPrice = request.unitPrice() != null ? request.unitPrice() : product.getUnitPrice();
        BigDecimal effectiveMaxPrice = request.maxPrice() != null ? request.maxPrice() : product.getMaxPrice();
        validatePricing(effectivePriceType, effectiveUnitPrice, effectiveMaxPrice);

        productMapper.updateEntityFromRequest(product, request);

        // Toute modification renvoie le produit en attente de validation,
        // qu'il ait été APPROVED ou REJECTED — un supplier peut modifier
        // n'importe quand, mais ça redéclenche systématiquement une revue admin.
        if (product.getStatus() == ProductStatus.APPROVED
                || product.getStatus() == ProductStatus.REJECTED) {
            product.setStatus(ProductStatus.PENDING_VALIDATION);
            product.setRejectionReason(null);
            product.setValidatedBy(null);
            product.setValidatedAt(null);
        }

        Product saved = productRepository.save(product);
        log.info("Product updated: {} (status reset to {})", saved.getName(), saved.getStatus());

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

//    @Override
//    @Transactional
//    public void delete(UUID id, String userEmail) {
//        Product product = loadProductForModification(id, userEmail);
//
//        if (product.getStatus() != ProductStatus.PENDING_VALIDATION
//                && product.getStatus() != ProductStatus.REJECTED) {
//            throw new BusinessException(
//                    "Only PENDING_VALIDATION or REJECTED products can be deleted. Current status: "
//                            + product.getStatus()
//            );
//        }
//
//        productRepository.delete(product);
//        log.info("Product deleted: {} by: {}", product.getName(), userEmail);
//    }

//    @Override
//    @Transactional
//    public void delete(UUID id, String userEmail) {
//        Product product = loadProductForModification(id, userEmail);
//        User user = loadUser(userEmail);
//
//        boolean isAdmin = user.getRole() == Role.ADMIN;
//        boolean deletableStatus = product.getStatus() == ProductStatus.PENDING_VALIDATION
//                || product.getStatus() == ProductStatus.REJECTED;
//
//        if (!isAdmin && !deletableStatus) {
//            throw new BusinessException(
//                    "Only PENDING_VALIDATION or REJECTED products can be deleted. Current status: "
//                            + product.getStatus()
//            );
//        }
//
//        productRepository.delete(product);
//        log.info("Product deleted: {} by: {}", product.getName(), userEmail);
//    }

    @Override
    @Transactional
    public void delete(UUID id, String userEmail) {
        Product product = loadProductForModification(id, userEmail);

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
    private void validatePricing(PriceType priceType, BigDecimal unitPrice, BigDecimal maxPrice) {
        if (priceType == PriceType.RANGE) {
            if (maxPrice == null) {
                throw new BusinessException("Max price is required when price type is RANGE");
            }
            if (maxPrice.compareTo(unitPrice) <= 0) {
                throw new BusinessException("Max price must be greater than unit price");
            }
        }
        if (priceType == PriceType.FIXED && maxPrice != null) {
            throw new BusinessException("Max price must be null when price type is FIXED");
        }
    }

    @Override
    @Transactional
    public ProductResponse uploadImage(UUID productId, MultipartFile file, String supplierEmail) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        if (!product.getSupplier().getEmail().equals(supplierEmail)) {
            throw new BusinessException("Access denied: product does not belong to you");
        }

        if (file.isEmpty()) throw new BusinessException("File is empty");

        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (!List.of("jpg", "jpeg", "png", "webp").contains(extension.toLowerCase())) {
            throw new BusinessException("Only JPG, PNG, WEBP images are allowed");
        }

        try {
            Path uploadDir = Paths.get("uploads/products");
            Files.createDirectories(uploadDir);

            String filename = productId + "_" + System.currentTimeMillis() + "." + extension;
            Path filePath = uploadDir.resolve(filename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Supprime l'ancienne image si elle existe
            if (product.getImageUrl() != null) {
                String oldFilename = product.getImageUrl().replace("/api/products/images/", "");
                Files.deleteIfExists(uploadDir.resolve(oldFilename));
            }

            product.setImageUrl("/api/products/images/" + filename);
            Product saved = productRepository.save(product);
            return productMapper.toResponse(saved);

        } catch (IOException e) {
            throw new BusinessException("Failed to upload image: " + e.getMessage());
        }
    }

}