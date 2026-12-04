package com.smartorderlogistics.productservice.controller;

import com.smartorderlogistics.productservice.config.ProductPageableValidator;
import com.smartorderlogistics.productservice.dto.request.ProductCreateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductStatusUpdateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    private final ProductPageableValidator
            productPageableValidator;

    public ProductController(
            ProductService productService,
            ProductPageableValidator productPageableValidator) {

        this.productService = productService;

        this.productPageableValidator =
                productPageableValidator;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid
            @RequestBody
            ProductCreateRequest request) {

        ProductResponse response =
                productService.createProduct(request);

        URI location =
                ServletUriComponentsBuilder
                        .fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(
                                response.getId()
                        )
                        .toUri();

        return ResponseEntity
                .created(location)
                .body(response);
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable
            UUID productId) {

        ProductResponse response =
                productService.getProductById(
                        productId
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/sku/{sku}")
    public ResponseEntity<ProductResponse> getProductBySku(
            @PathVariable
            String sku) {

        ProductResponse response =
                productService.getProductBySku(
                        sku
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ProductResponse>>
    searchProducts(

            @RequestParam(required = false)
            String name,

            @RequestParam(required = false)
            String sku,

            @RequestParam(required = false)
            ProductCategory category,

            @RequestParam(required = false)
            ProductStatus status,

            @RequestParam(name = "page", required = false)
            Integer requestedPage,

            @RequestParam(name = "size", required = false)
            Integer requestedSize,

            @PageableDefault(
                    size = 20,
                    sort = {
                            "createdAt",
                            "id"
                    },
                    direction = Sort.Direction.DESC
            )
            Pageable pageable) {

        productPageableValidator.validate(
                pageable,
                requestedPage,
                requestedSize
        );

        Page<ProductResponse> response =
                productService.searchProducts(
                        name,
                        sku,
                        category,
                        status,
                        pageable
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>>
    getAllProducts(

            @RequestParam(name = "page", required = false)
            Integer requestedPage,

            @RequestParam(name = "size", required = false)
            Integer requestedSize,

            @PageableDefault(
                    size = 20,
                    sort = {
                            "createdAt",
                            "id"
                    },
                    direction = Sort.Direction.DESC
            )
            Pageable pageable) {

        productPageableValidator.validate(
                pageable,
                requestedPage,
                requestedSize
        );

        Page<ProductResponse> response =
                productService.getAllProducts(
                        pageable
                );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse>
    updateProduct(

            @PathVariable
            UUID productId,

            @Valid
            @RequestBody
            ProductUpdateRequest request) {

        ProductResponse response =
                productService.updateProduct(
                        productId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{productId}/status")
    public ResponseEntity<ProductResponse>
    updateProductStatus(

            @PathVariable
            UUID productId,

            @Valid
            @RequestBody
            ProductStatusUpdateRequest request) {

        ProductResponse response =
                productService.updateProductStatus(
                        productId,
                        request
                );

        return ResponseEntity.ok(response);
    }
}