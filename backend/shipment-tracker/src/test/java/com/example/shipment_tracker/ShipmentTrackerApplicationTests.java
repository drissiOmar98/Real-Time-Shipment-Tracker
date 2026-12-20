package com.example.shipment_tracker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;



@SpringBootTest
@Import(TestcontainersConfig.class)
class ShipmentTrackerApplicationTests {

	@Test
	void contextLoads() {
	}

}
