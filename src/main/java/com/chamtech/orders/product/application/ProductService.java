package com.chamtech.orders.product.application;

import com.chamtech.orders.product.api.CreateProductRequest;
import com.chamtech.orders.product.api.ProductResponse;
import com.chamtech.orders.product.api.UpdateProductRequest;
import com.chamtech.orders.product.persistence.ProductEntity;
import com.chamtech.orders.product.persistence.ProductRepository;
import com.chamtech.orders.shared.api.PageResponse;
import com.chamtech.orders.shared.error.ConflictException;
import com.chamtech.orders.shared.error.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("PRODUCT_SKU_ALREADY_EXISTS", "A product with this SKU already exists");
        }
        ProductEntity product = new ProductEntity(
                sku,
                request.name().trim(),
                normalizeNullable(request.description()),
                request.price()
        );
        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(Pageable pageable) {
        Page<ProductResponse> page = productRepository.findAll(pageable).map(this::toResponse);
        return PageResponse.from(page);
    }

    @Transactional
    public ProductResponse update(UUID id, UpdateProductRequest request) {
        ProductEntity product = find(id);
        product.update(
                request.name().trim(),
                normalizeNullable(request.description()),
                request.price()
        );
        return toResponse(product);
    }

    @Transactional
    public ProductResponse deactivate(UUID id) {
        ProductEntity product = find(id);
        product.deactivate();
        return toResponse(product);
    }

    private ProductEntity find(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PRODUCT_NOT_FOUND", "Product was not found"));
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ProductResponse toResponse(ProductEntity product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}

