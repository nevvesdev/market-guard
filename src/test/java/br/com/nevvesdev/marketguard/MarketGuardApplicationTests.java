package br.com.nevvesdev.marketguard;

import br.com.nevvesdev.marketguard.support.PostgresTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "market.collector.enabled=false")
@Import(PostgresTestConfig.class)
class MarketGuardApplicationTests {

	@Test
	void contextLoads() {
	}
}