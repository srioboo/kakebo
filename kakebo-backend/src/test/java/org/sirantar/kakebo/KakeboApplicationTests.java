package org.sirantar.kakebo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("dev")
@TestPropertySource(properties = "spring.sql.init.mode=never")
class KakeboApplicationTests {

	@Test
	void contextLoads() {
	}

}
