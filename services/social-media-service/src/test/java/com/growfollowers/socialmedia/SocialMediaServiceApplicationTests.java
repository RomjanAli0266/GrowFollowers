package com.growfollowers.socialmedia;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"meta.facebook.config-id=test-facebook-config",
		"meta.facebook.redirect-uri=http://localhost:8082/api/social-accounts/facebook/callback",
		"growfollowers.user-service.base-url=http://localhost:8081",
		"growfollowers.internal.api-key=test-internal-api-key"
})
class SocialMediaServiceApplicationTests {

	@Test
	void contextLoads() {
	}
}
