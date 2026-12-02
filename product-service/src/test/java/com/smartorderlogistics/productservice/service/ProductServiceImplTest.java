package com.smartorderlogistics.productservice.service;

import com.smartorderlogistics.productservice.dto.request.ProductCreateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.DuplicateProductException;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.mapper.ProductMapper;
import com.smartorderlogistics.productservice.repository.ProductRepository;
import com.smartorderlogistics.productservice.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    private ProductMapper productMapper;

    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {

        productMapper = new ProductMapper();

        productService = new ProductServiceImpl(
                productRepository,
                productMapper
        );
    }

    @Test
    void createProduct_shouldCreateProductSuccessfully() {

        ProductCreateRequest request = createRequest(
                " laptop-001 ",
                " Dell Laptop ",
                " inr "
        );

        when(productRepository.existsBySku("LAPTOP-001"))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response =
                productService.createProduct(request);

        assertNotNull(response);

        assertEquals(
                "LAPTOP-001",
                response.getSku()
        );

        assertEquals(
                "Dell Laptop",
                response.getName()
        );

        assertEquals(
                "INR",
                response.getCurrency()
        );

        assertEquals(
                ProductCategory.LAPTOPS,
                response.getCategory()
        );

        assertEquals(
                new BigDecimal("75000.00"),
                response.getPrice()
        );

        verify(productRepository)
                .existsBySku("LAPTOP-001");

        verify(productRepository)
                .save(any(Product.class));
    }

    @Test
    void createProduct_shouldNormalizeSkuBeforeCheckingDuplicate() {

        ProductCreateRequest request = createRequest(
                " laptop-001 ",
                "Dell Laptop",
                "INR"
        );

        when(productRepository.existsBySku("LAPTOP-001"))
                .thenReturn(true);

        assertThrows(
                DuplicateProductException.class,
                () -> productService.createProduct(request)
        );

        verify(productRepository)
                .existsBySku("LAPTOP-001");

        verify(
                productRepository,
                never()
        ).save(any(Product.class));
    }

    @Test
    void createProduct_shouldRejectDuplicateSkuAfterNormalization() {

        ProductCreateRequest request = createRequest(
                " laptop-001 ",
                "Dell Laptop",
                "INR"
        );

        when(productRepository.existsBySku("LAPTOP-001"))
                .thenReturn(true);

        DuplicateProductException exception =
                assertThrows(
                        DuplicateProductException.class,
                        () -> productService.createProduct(request)
                );

        assertEquals(
                "Product with SKU 'LAPTOP-001' already exists.",
                exception.getMessage()
        );

        verify(productRepository)
                .existsBySku("LAPTOP-001");

        verify(
                productRepository,
                never()
        ).save(any(Product.class));
    }

    @Test
    void createProduct_shouldPassNormalizedValuesToRepository() {

        ProductCreateRequest request = createRequest(
                " laptop-001 ",
                "Dell Laptop",
                " inr "
        );

        when(productRepository.existsBySku("LAPTOP-001"))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        productService.createProduct(request);

        ArgumentCaptor<Product> productCaptor =
                ArgumentCaptor.forClass(Product.class);

        verify(productRepository)
                .save(productCaptor.capture());

        Product savedProduct = productCaptor.getValue();

        assertEquals(
                "LAPTOP-001",
                savedProduct.getSku()
        );

        assertEquals(
                "INR",
                savedProduct.getCurrency()
        );

        assertEquals(
                "Dell Laptop",
                savedProduct.getName()
        );
    }

    @Test
    void getProductById_shouldReturnProduct() {

        UUID productId = UUID.randomUUID();

        Product product = createProduct(
                productId,
                "LAPTOP-001"
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        ProductResponse response =
                productService.getProductById(productId);

        assertNotNull(response);

        assertEquals(
                productId,
                response.getId()
        );

        assertEquals(
                "LAPTOP-001",
                response.getSku()
        );

        verify(productRepository)
                .findById(productId);
    }

    @Test
    void getProductById_shouldThrowExceptionWhenProductDoesNotExist() {

        UUID productId = UUID.randomUUID();

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        ProductNotFoundException exception =
                assertThrows(
                        ProductNotFoundException.class,
                        () -> productService.getProductById(productId)
                );

        assertEquals(
                "Product with ID '" + productId + "' not found.",
                exception.getMessage()
        );

        verify(productRepository)
                .findById(productId);
    }

    @Test
    void getProductBySku_shouldNormalizeSkuBeforeLookup() {

        Product product = createProduct(
                UUID.randomUUID(),
                "LAPTOP-001"
        );

        when(productRepository.findBySku("LAPTOP-001"))
                .thenReturn(Optional.of(product));

        ProductResponse response =
                productService.getProductBySku(
                        " laptop-001 "
                );

        assertNotNull(response);

        assertEquals(
                "LAPTOP-001",
                response.getSku()
        );

        verify(productRepository)
                .findBySku("LAPTOP-001");
    }

    @Test
    void getProductBySku_shouldThrowExceptionWhenProductDoesNotExist() {

        when(productRepository.findBySku("LAPTOP-999"))
                .thenReturn(Optional.empty());

        ProductNotFoundException exception =
                assertThrows(
                        ProductNotFoundException.class,
                        () -> productService.getProductBySku(
                                " laptop-999 "
                        )
                );

        assertEquals(
                "Product with SKU 'LAPTOP-999' not found.",
                exception.getMessage()
        );

        verify(productRepository)
                .findBySku("LAPTOP-999");
    }

    @Test
    void getAllProducts_shouldReturnMappedPage() {

        Product firstProduct = createProduct(
                UUID.randomUUID(),
                "LAPTOP-001"
        );

        Product secondProduct = createProduct(
                UUID.randomUUID(),
                "LAPTOP-002"
        );

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(
                                firstProduct,
                                secondProduct
                        )
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        2,
                        Sort.by(
                                Sort.Direction.DESC,
                                "createdAt"
                        )
                );

        when(productRepository.findAll(pageable))
                .thenReturn(productPage);

        Page<ProductResponse> response =
                productService.getAllProducts(pageable);

        assertNotNull(response);

        assertEquals(
                2,
                response.getContent().size()
        );

        assertEquals(
                "LAPTOP-001",
                response.getContent()
                        .get(0)
                        .getSku()
        );

        assertEquals(
                "LAPTOP-002",
                response.getContent()
                        .get(1)
                        .getSku()
        );

        assertEquals(
                2,
                response.getTotalElements()
        );

        verify(productRepository)
                .findAll(pageable);
    }

    @Test
    void searchProducts_shouldFindProductsByNameCaseInsensitively() {

        Product laptop =
                new Product(
                        "LAPTOP-001",
                        "Gaming Laptop",
                        "High performance gaming laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        20
                );

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(laptop),
                        pageable,
                        1
                );

        when(
                productRepository.findAll(
                        any(Specification.class),
                        eq(pageable)
                )
        ).thenReturn(productPage);

        Page<ProductResponse> result =
                productService.searchProducts(
                        "LAPTOP",
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                1,
                result.getTotalElements()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );

        assertEquals(
                "Gaming Laptop",
                result.getContent()
                        .get(0)
                        .getName()
        );

        verify(productRepository)
                .findAll(
                        any(Specification.class),
                        eq(pageable)
                );
    }

    @Test
    void searchProducts_shouldFindProductsBySkuCaseInsensitively() {

        Product laptop =
                new Product(
                        "LAPTOP-001",
                        "Dell Laptop",
                        "High performance laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        20
                );

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(laptop),
                        pageable,
                        1
                );

        when(
                productRepository.findAll(
                        any(Specification.class),
                        eq(pageable)
                )
        ).thenReturn(productPage);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        "laptop-001",
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                1,
                result.getTotalElements()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );

        assertEquals(
                "Dell Laptop",
                result.getContent()
                        .get(0)
                        .getName()
        );

        verify(productRepository)
                .findAll(
                        any(Specification.class),
                        eq(pageable)
                );
    }

    @Test
    void searchProducts_shouldFindProductsByCategory() {

        Product laptop =
                new Product(
                        "LAPTOP-001",
                        "Dell Laptop",
                        "High performance laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        20
                );

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(laptop),
                        pageable,
                        1
                );

        when(
                productRepository.findAll(
                        any(Specification.class),
                        eq(pageable)
                )
        ).thenReturn(productPage);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        ProductCategory.LAPTOPS,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                1,
                result.getTotalElements()
        );

        assertEquals(
                ProductCategory.LAPTOPS,
                result.getContent()
                        .get(0)
                        .getCategory()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );

        verify(productRepository)
                .findAll(
                        any(Specification.class),
                        eq(pageable)
                );
    }

    @Test
    void searchProducts_shouldFindProductsByStatus() {

        Product activeProduct =
                new Product(
                        "LAPTOP-001",
                        "Dell Laptop",
                        "High performance laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        20
                );

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(activeProduct),
                        pageable,
                        1
                );

        when(
                productRepository.findAll(
                        any(Specification.class),
                        eq(pageable)
                )
        ).thenReturn(productPage);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        null,
                        ProductStatus.ACTIVE,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                1,
                result.getTotalElements()
        );

        assertEquals(
                ProductStatus.ACTIVE,
                result.getContent()
                        .get(0)
                        .getStatus()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );

        verify(productRepository)
                .findAll(
                        any(Specification.class),
                        eq(pageable)
                );
    }

    @Test
    void searchProducts_shouldFindProductsByCategoryAndStatus() {

        Product activeLaptop =
                new Product(
                        "LAPTOP-001",
                        "Dell Laptop",
                        "High performance laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        20
                );

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(activeLaptop),
                        pageable,
                        1
                );

        when(
                productRepository.findAll(
                        any(Specification.class),
                        eq(pageable)
                )
        ).thenReturn(productPage);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        ProductCategory.LAPTOPS,
                        ProductStatus.ACTIVE,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                1,
                result.getTotalElements()
        );

        ProductResponse response =
                result.getContent().get(0);

        assertEquals(
                "LAPTOP-001",
                response.getSku()
        );

        assertEquals(
                ProductCategory.LAPTOPS,
                response.getCategory()
        );

        assertEquals(
                ProductStatus.ACTIVE,
                response.getStatus()
        );

        verify(productRepository)
                .findAll(
                        any(Specification.class),
                        eq(pageable)
                );
    }

    @Test
    void searchProducts_shouldReturnAllProductsWhenNoFiltersProvided() {

        Product firstProduct =
                new Product(
                        "LAPTOP-001",
                        "Dell Laptop",
                        "High performance laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Product secondProduct =
                new Product(
                        "PHONE-001",
                        "Samsung Phone",
                        "Smart phone",
                        ProductCategory.MOBILE,
                        new BigDecimal("45000.0000"),
                        "INR",
                        ProductStatus.INACTIVE
                );

        Pageable pageable =
                PageRequest.of(
                        0,
                        20
                );

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(
                                firstProduct,
                                secondProduct
                        ),
                        pageable,
                        2
                );

        when(
                productRepository.findAll(
                        any(Specification.class),
                        eq(pageable)
                )
        ).thenReturn(productPage);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                2,
                result.getTotalElements()
        );

        assertEquals(
                2,
                result.getContent().size()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );

        assertEquals(
                "PHONE-001",
                result.getContent()
                        .get(1)
                        .getSku()
        );

        verify(productRepository)
                .findAll(
                        any(Specification.class),
                        eq(pageable)
                );
    }

    @Test
    void searchProducts_shouldReturnEmptyPageWhenNoProductsMatch() {

        Pageable pageable =
                PageRequest.of(
                        0,
                        20
                );

        Page<Product> emptyPage =
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                );

        when(
                productRepository.findAll(
                        any(Specification.class),
                        eq(pageable)
                )
        ).thenReturn(emptyPage);

        Page<ProductResponse> result =
                productService.searchProducts(
                        "NON_EXISTENT_PRODUCT",
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                0,
                result.getTotalElements()
        );

        assertEquals(
                0,
                result.getContent().size()
        );

        verify(productRepository)
                .findAll(
                        any(Specification.class),
                        eq(pageable)
                );
    }

    private ProductCreateRequest createRequest(
            String sku,
            String name,
            String currency) {

        ProductCreateRequest request =
                new ProductCreateRequest();

        request.setSku(sku);
        request.setName(name);
        request.setDescription("Test laptop");
        request.setCategory(ProductCategory.LAPTOPS);
        request.setPrice(
                new BigDecimal("75000.00")
        );
        request.setCurrency(currency);

        return request;
    }

    private Product createProduct(
            UUID id,
            String sku) {

        Product product =
                new Product(
                        sku,
                        "Dell Laptop",
                        "Test laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.00"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        return product;
    }
}