package com.smartorderlogistics.productservice.service.impl;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.smartorderlogistics.productservice.dto.request.ProductCreateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.mapper.ProductMapper;
import com.smartorderlogistics.productservice.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private UUID productId;
    private Product product;

    @BeforeEach
    void setUp() {

        productId =
                UUID.fromString(
                        "11111111-1111-1111-1111-111111111111"
                );

        product =
                new Product(
                        "LAPTOP-001",
                        "Dell Latitude",
                        "Business laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("75000.00"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        setProductVersion(product, 0L);
    }

    @Test
    void updateProduct_shouldUpdateProductSuccessfully() {

        ProductUpdateRequest request =
                createUpdateRequest(
                        " Dell Latitude 5550 ",
                        " Updated business laptop ",
                        ProductCategory.LAPTOPS,
                        "85000.00",
                        "inr"
                );

        ProductResponse response =
                new ProductResponse();

        response.setSku("LAPTOP-001");
        response.setName("Dell Latitude 5550");
        response.setDescription("Updated business laptop");
        response.setCategory(ProductCategory.LAPTOPS);
        response.setPrice(new BigDecimal("85000.00"));
        response.setCurrency("INR");
        response.setStatus(ProductStatus.ACTIVE);

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(response);

        stubMapperUpdateEntity();

        ProductResponse result =
                productService.updateProduct(
                        productId,
                        request
                );

        assertThat(result)
                .isSameAs(response);

        assertThat(product.getSku())
                .isEqualTo("LAPTOP-001");

        assertThat(product.getName())
                .isEqualTo("Dell Latitude 5550");

        assertThat(product.getDescription())
                .isEqualTo("Updated business laptop");

        assertThat(product.getCategory())
                .isEqualTo(ProductCategory.LAPTOPS);

        assertThat(product.getPrice())
                .isEqualByComparingTo("85000.00");

        assertThat(product.getCurrency())
                .isEqualTo("INR");

        assertThat(product.getStatus())
                .isEqualTo(ProductStatus.ACTIVE);

        verify(productRepository)
                .findById(productId);

        verify(productRepository)
                .save(product);

        verify(productMapper)
                .updateEntity(
                        eq(product),
                        any(ProductUpdateRequest.class)
                );

        verify(productMapper)
                .toResponse(product);
    }

    @Test
    void updateProduct_shouldNormalizeNameDescriptionAndCurrency() {

        ProductUpdateRequest request =
                createUpdateRequest(
                        "   Updated Product   ",
                        "   Updated description   ",
                        ProductCategory.ELECTRONICS,
                        "12000.00",
                        "usd"
                );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(new ProductResponse());

        stubMapperUpdateEntity();

        productService.updateProduct(
                productId,
                request
        );

        assertThat(product.getName())
                .isEqualTo("Updated Product");

        assertThat(product.getDescription())
                .isEqualTo("Updated description");

        assertThat(product.getCurrency())
                .isEqualTo("USD");

        assertThat(product.getCategory())
                .isEqualTo(ProductCategory.ELECTRONICS);

        assertThat(product.getPrice())
                .isEqualByComparingTo("12000.00");
    }

    @Test
    void updateProduct_shouldPreserveSku() {

        ProductUpdateRequest request =
                createUpdateRequest(
                        "Updated Product",
                        "Updated description",
                        ProductCategory.ELECTRONICS,
                        "10000.00",
                        "INR"
                );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(new ProductResponse());

        productService.updateProduct(
                productId,
                request
        );

        assertThat(product.getSku())
                .isEqualTo("LAPTOP-001");
    }

    @Test
    void updateProduct_shouldPreserveStatus() {

        product.setStatus(ProductStatus.INACTIVE);

        ProductUpdateRequest request =
                createUpdateRequest(
                        "Updated Product",
                        "Updated description",
                        ProductCategory.ELECTRONICS,
                        "10000.00",
                        "INR"
                );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(new ProductResponse());

        productService.updateProduct(
                productId,
                request
        );

        assertThat(product.getStatus())
                .isEqualTo(ProductStatus.INACTIVE);
    }

    @Test
    void updateProduct_shouldAllowNullDescription() {

        ProductUpdateRequest request =
                createUpdateRequest(
                        "Updated Product",
                        null,
                        ProductCategory.ELECTRONICS,
                        "10000.00",
                        "INR"
                );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(new ProductResponse());

        stubMapperUpdateEntity();

        productService.updateProduct(
                productId,
                request
        );

        assertThat(product.getDescription())
                .isNull();
    }

    @Test
    void updateProduct_shouldThrowWhenProductDoesNotExist() {

        ProductUpdateRequest request =
                createUpdateRequest(
                        "Updated Product",
                        "Updated description",
                        ProductCategory.ELECTRONICS,
                        "10000.00",
                        "INR"
                );

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> productService.updateProduct(
                        productId,
                        request
                )
        )
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage(
                        "Product with ID '" +
                        productId +
                        "' not found."
                );

        verify(productRepository)
                .findById(productId);

        verify(productRepository, never())
                .save(any(Product.class));

        verify(productMapper, never())
                .updateEntity(
                        any(Product.class),
                        any(ProductUpdateRequest.class)
                );
    }

    @Test
    void updateProduct_shouldUpdateCategory() {

        ProductUpdateRequest request =
                createUpdateRequest(
                        "Updated Product",
                        "Updated description",
                        ProductCategory.MOBILE,
                        "50000.00",
                        "INR"
                );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(new ProductResponse());

        stubMapperUpdateEntity();

        productService.updateProduct(
                productId,
                request
        );

        assertThat(product.getCategory())
                .isEqualTo(ProductCategory.MOBILE);
    }

    @Test
    void updateProduct_shouldUpdatePrice() {

        ProductUpdateRequest request =
                createUpdateRequest(
                        "Updated Product",
                        "Updated description",
                        ProductCategory.LAPTOPS,
                        "99999.9999",
                        "INR"
                );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(new ProductResponse());

        stubMapperUpdateEntity();

        productService.updateProduct(
                productId,
                request
        );

        assertThat(product.getPrice())
                .isEqualByComparingTo("99999.9999");
    }

    @Test
    void getProductById_shouldReturnProduct() {

        ProductResponse response =
                new ProductResponse();

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productMapper.toResponse(product))
                .thenReturn(response);

        ProductResponse result =
                productService.getProductById(productId);

        assertThat(result)
                .isSameAs(response);
    }

    @Test
    void getProductBySku_shouldNormalizeSku() {

        when(productRepository.findBySku("LAPTOP-001"))
                .thenReturn(Optional.of(product));

        when(productMapper.toResponse(product))
                .thenReturn(new ProductResponse());

        productService.getProductBySku(
                "  laptop-001  "
        );

        verify(productRepository)
                .findBySku("LAPTOP-001");
    }

    @Test
    void getAllProducts_shouldReturnPage() {

        Page<Product> productPage =
                new PageImpl<>(
                        List.of(product),
                        PageRequest.of(0, 20),
                        1
                );

        ProductResponse response =
                new ProductResponse();

        when(productRepository.findAll(any(PageRequest.class)))
                .thenReturn(productPage);

        when(productMapper.toResponse(product))
                .thenReturn(response);

        Page<ProductResponse> result =
                productService.getAllProducts(
                        PageRequest.of(0, 20)
                );

        assertThat(result.getContent())
                .containsExactly(response);

        assertThat(result.getTotalElements())
                .isEqualTo(1);
    }

    private ProductUpdateRequest createUpdateRequest(
            String name,
            String description,
            ProductCategory category,
            String price,
            String currency) {

        ProductUpdateRequest request =
                new ProductUpdateRequest();

        request.setName(name);
        request.setDescription(description);
        request.setCategory(category);
        request.setPrice(new BigDecimal(price));
        request.setCurrency(currency);
        request.setVersion(0L);

        return request;
    }

    private void setProductVersion(
            Product product,
            long version) {

        try {

            Field versionField =
                    Product.class.getDeclaredField("version");

            versionField.setAccessible(true);

            versionField.set(
                    product,
                    version
            );

        } catch (ReflectiveOperationException e) {

            throw new IllegalStateException(
                    "Unable to initialize Product version for test",
                    e
            );
        }
    }

    private void stubMapperUpdateEntity() {

        doAnswer(invocation -> {

            Product target =
                    invocation.getArgument(
                            0,
                            Product.class
                    );

            ProductUpdateRequest request =
                    invocation.getArgument(
                            1,
                            ProductUpdateRequest.class
                    );

            target.setName(
                    request.getName() == null
                            ? null
                            : request.getName().trim()
            );

            target.setDescription(
                    request.getDescription() == null
                            ? null
                            : request.getDescription().trim()
            );

            target.setCategory(
                    request.getCategory()
            );

            target.setPrice(
                    request.getPrice()
            );

            target.setCurrency(
                    request.getCurrency() == null
                            ? null
                            : request.getCurrency()
                                    .trim()
                                    .toUpperCase()
            );

            return null;

        }).when(productMapper)
                .updateEntity(
                        any(Product.class),
                        any(ProductUpdateRequest.class)
                );
    }

    @SuppressWarnings("unused")
    private ProductCreateRequest createCreateRequest() {

        ProductCreateRequest request =
                new ProductCreateRequest();

        request.setSku("NEW-001");
        request.setName("New Product");
        request.setDescription("New description");
        request.setCategory(
                ProductCategory.ELECTRONICS
        );
        request.setPrice(
                new BigDecimal("1000.00")
        );
        request.setCurrency("INR");

        return request;
    }
}