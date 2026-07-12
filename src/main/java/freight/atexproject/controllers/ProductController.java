package freight.atexproject.controllers;

import freight.atexproject.dtos.CreateProductRequest;
import freight.atexproject.dtos.UpdateProductRequest;
import freight.atexproject.dtos.ValidateProductRequest;
import freight.atexproject.dtos.ProductResponse;
import freight.atexproject.dtos.ProductSummaryResponse;
import freight.atexproject.dtos.ApiResponse;
import freight.atexproject.enums.ProductStatus;
import freight.atexproject.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // Supplier creates a product
    @PostMapping
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<ProductResponse>> create(
            @Valid @RequestBody CreateProductRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ProductResponse response = productService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Product submitted for validation"));
    }

    // Anyone authenticated can view a single product
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<ProductResponse>> getById(@PathVariable UUID id) {
        ProductResponse response = productService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // Buyers browse approved catalog
    @GetMapping("/catalog")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<ProductSummaryResponse>>> getCatalog(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<ProductSummaryResponse> result = productService.searchCatalog(category, search, pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Supplier views own products
    @GetMapping("/my")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Page<ProductSummaryResponse>>> getMyProducts(
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<ProductSummaryResponse> result = productService.findMyProducts(
                userDetails.getUsername(), status, search, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Admin views all products
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<ProductSummaryResponse>>> getAll(
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<ProductSummaryResponse> result = productService.findAll(status, supplierId, search, pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Supplier updates own product (PENDING or REJECTED only)
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPPLIER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ProductResponse response = productService.update(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Product updated and resubmitted for validation"));
    }

    // Admin validates (approves or rejects)
    @PostMapping("/{id}/validate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> validate(
            @PathVariable UUID id,
            @Valid @RequestBody ValidateProductRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ProductResponse response = productService.validate(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Product validation processed"));
    }

    // Supplier deletes own product (PENDING or REJECTED only)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPPLIER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        productService.delete(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "Product deleted successfully"));
    }

    @PostMapping("/{id}/image")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<ProductResponse>> uploadImage(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ProductResponse response = productService.uploadImage(id, file, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Image uploaded successfully"));
    }

    @GetMapping("/images/{filename}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) throws IOException {
        Path filePath = Paths.get("uploads/products").resolve(filename);
        Resource resource = new UrlResource(filePath.toUri());
        if (!resource.exists()) return ResponseEntity.notFound().build();
        String contentType = Files.probeContentType(filePath);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
                .body(resource);
    }
}