package com.soa;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = { "eureka.client.enabled=false", "app.seed.enabled=false" })
class PaymentserviceApplicationTests {

	@Test
	void contextLoads() {
	}

}
