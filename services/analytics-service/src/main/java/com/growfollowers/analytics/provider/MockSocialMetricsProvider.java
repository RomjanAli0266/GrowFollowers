
package com.growfollowers.analytics.provider;

import com.growfollowers.analytics.dto.SocialMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "growfollowers.analytics.provider",
        havingValue = "mock",
        matchIfMissing = false
)
public class MockSocialMetricsProvider implements SocialMetricsProvider {

    private static final Logger logger =
            LoggerFactory.getLogger(MockSocialMetricsProvider.class);

    @Override
    public SocialMetrics fetchMetrics(
            Long userId,
            Long socialAccountId,
            String platform
    ) {

        logger.info(
                "Fetching MOCK metrics for userId={}, accountId={}, platform={}",
                userId,
                socialAccountId,
                platform
        );

        if ("YOUTUBE".equalsIgnoreCase(platform)) {

            return new SocialMetrics(
                    1800L, 250L, 135L,
                    15000L, 850L, 300L, 45000L
            );

        } else if ("INSTAGRAM".equalsIgnoreCase(platform)) {

            return new SocialMetrics(
                    2500L, 400L, 180L,
                    15000L, 850L, 300L, 45000L
            );

        } else if ("FACEBOOK".equalsIgnoreCase(platform)) {

            return new SocialMetrics(
                    3200L, 520L, 210L,
                    20000L, 1200L, 450L, 60000L
            );
        }

        logger.warn(
                "No mock metrics configured for platform={}",
                platform
        );

        return null;
    }
}
