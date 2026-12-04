package com.smartorderlogistics.productservice.service;

import com.smartorderlogistics.productservice.dto.request.ProductStatusUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.mapper.ProductMapper;
import com.smartorderlogistics.productservice.repository.ProductRepository;
import com.smartorderlogistics.productservice.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceStatusTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private UUID productId;
    private Product product;
    private ProductResponse productResponse;

    @BeforeEach
        void setUp() throws ReflectiveOperationException {

        productId = UUID.randomUUID();

        product = new Product(
                "LAPTOP-001",
                "Business Laptop",
                "Production test product",
                ProductCategory.LAPTOPS,
                new BigDecimal("75000.0000"),
                "INR",
                ProductStatus.ACTIVE
        );
        setProductVersion(product, 0L);

        productResponse = new ProductResponse();
        productResponse.setId(productId);
        productResponse.setSku("LAPTOP-001");
        productResponse.setName("Business Laptop");
        productResponse.setDescription("Production test product");
        productResponse.setCategory(ProductCategory.LAPTOPS);
        productResponse.setPrice(new BigDecimal("75000.0000"));
        productResponse.setCurrency("INR");
        productResponse.setStatus(ProductStatus.ACTIVE);
        productResponse.setVersion(1L);
        productResponse.setSku("LAPTOP-001");
        productResponse.setCategory(ProductCategory.LAPTOPS);
        productResponse.setPrice(new BigDecimal("75000.0000"));
        productResponse.setCurrency("INR");
        productResponse.setStatus(ProductStatus.ACTIVE);
    }

        private void setProductVersion(Product product, long version)
                        throws ReflectiveOperationException {
                java.lang.reflect.Field versionField =
                                Product.class.getDeclaredField("version");
                versionField.setAccessible(true);
                versionField.set(product, version);
        }

    @Test
    void updateProductStatus_shouldChangeActiveToInactive() {

        ProductStatusUpdateRequest request =
        new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.INACTIVE);
        request.setVersion(0L);

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenAnswer(invocation -> {

                    ProductResponse response =
                            new ProductResponse();

                    response.setId(productId);
                    response.setSku(product.getSku());
                    response.setName(product.getName());
                    response.setDescription(
                            product.getDescription()
                    );
                    response.setCategory(product.getCategory());
                    response.setPrice(product.getPrice());
                    response.setCurrency(product.getCurrency());
                    response.setStatus(product.getStatus());

                    return response;
                });

        ProductResponse response =
                productService.updateProductStatus(
                        productId,
                        request
                );

        assertNotNull(response);

        assertEquals(
                ProductStatus.INACTIVE,
                product.getStatus()
        );

        assertEquals(
                ProductStatus.INACTIVE,
                response.getStatus()
        );

        verify(productRepository).findById(productId);
        verify(productRepository).save(product);
        verify(productMapper).toResponse(product);
    }

    @Test
    void updateProductStatus_shouldChangeInactiveToActive() {

        product.setStatus(ProductStatus.INACTIVE);

        ProductStatusUpdateRequest request =
        new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.ACTIVE);
request.setVersion(0L);

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        ProductResponse response =
                productService.updateProductStatus(
                        productId,
                        request
                );

        assertEquals(
                ProductStatus.ACTIVE,
                product.getStatus()
        );

        verify(productRepository).findById(productId);
        verify(productRepository).save(product);
        verify(productMapper).toResponse(product);

        assertNotNull(response);
    }

    @Test
    void updateProductStatus_shouldAllowSameStatusUpdate() {

        product.setStatus(ProductStatus.ACTIVE);

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.ACTIVE);
        request.setVersion(0L);
        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        ProductResponse response =
                productService.updateProductStatus(
                        productId,
                        request
                );

        assertEquals(
                ProductStatus.ACTIVE,
                product.getStatus()
        );

        assertEquals(
                ProductStatus.ACTIVE,
                response.getStatus()
        );

        verify(productRepository).findById(productId);
        verify(productRepository).save(product);
    }

    @Test
    void updateProductStatus_shouldThrowExceptionWhenProductDoesNotExist() {

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.INACTIVE);
        request.setVersion(0L);

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> productService.updateProductStatus(
                        productId,
                        request
                )
        );

        verify(productRepository).findById(productId);

        verify(productRepository, never())
                .save(any(Product.class));

        verify(productMapper, never())
                .toResponse(any(Product.class));
    }

    @Test
    void updateProductStatus_shouldOnlyChangeStatus() {

        String originalSku = product.getSku();
        String originalName = product.getName();
        String originalDescription =
                product.getDescription();
        ProductCategory originalCategory =
                product.getCategory();
        BigDecimal originalPrice =
                product.getPrice();
        String originalCurrency =
                product.getCurrency();

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.INACTIVE);
        request.setVersion(0L);

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        productService.updateProductStatus(
                productId,
                request
        );

        assertEquals(
                originalSku,
                product.getSku()
        );

        assertEquals(
                originalName,
                product.getName()
        );

        assertEquals(
                originalDescription,
                product.getDescription()
        );

        assertEquals(
                originalCategory,
                product.getCategory()
        );

        assertEquals(
                originalPrice,
                product.getPrice()
        );

        assertEquals(
                originalCurrency,
                product.getCurrency()
        );

        assertEquals(
                ProductStatus.INACTIVE,
                product.getStatus()
        );
    }

    @Test
    void updateProductStatus_shouldSaveUpdatedProduct() {

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();
        request.setVersion(0L);

        request.setStatus(ProductStatus.INACTIVE);
        

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        productService.updateProductStatus(
                productId,
                request
        );

        ArgumentCaptor<Product> captor =
                ArgumentCaptor.forClass(Product.class);

        verify(productRepository)
                .save(captor.capture());

        Product savedProduct =
                captor.getValue();

        assertEquals(
                ProductStatus.INACTIVE,
                savedProduct.getStatus()
        );

        assertEquals(
                "LAPTOP-001",
                savedProduct.getSku()
        );
    }
}