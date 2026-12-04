package com.smartorderlogistics.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = "jwt.secret=test-secret-for-api-gateway-tests-only-2026-0123456789")
class ApiGatewayApplicationTests {

	@Test
	void contextLoads() {
	}

}
