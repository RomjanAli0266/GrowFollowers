
package com.growfollowers.analytics.provider;

import com.growfollowers.analytics.client.InternalFacebookMetricsClient;
import com.growfollowers.analytics.client.InternalInstagramMetricsClient;
import com.growfollowers.analytics.dto.SocialMetrics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Primary
public class HybridSocialMetricsProvider implements SocialMetricsProvider {

    private static final Logger logger =
            LoggerFactory.getLogger(HybridSocialMetricsProvider.class);

    private final InternalInstagramMetricsClient instagramMetricsClient;
    private final InternalFacebookMetricsClient facebookMetricsClient;

    public HybridSocialMetricsProvider(
            InternalInstagramMetricsClient instagramMetricsClient,
            InternalFacebookMetricsClient facebookMetricsClient) {

        this.instagramMetricsClient = instagramMetricsClient;
        this.facebookMetricsClient = facebookMetricsClient;
    }

    @Override
    public SocialMetrics fetchMetrics(
            Long userId,
            Long socialAccountId,
            String platform) {

        if ("INSTAGRAM".equalsIgnoreCase(platform)) {

            Map<String, Long> metrics =
                    instagramMetricsClient.getMetrics(
                            userId,
                            socialAccountId
                    );

            if (!hasRealMetrics(metrics)) {
                logger.warn(
                        "No real Instagram metrics available for accountId={}",
                        socialAccountId
                );
                return null;
            }

            logger.info(
                    "Fetched real Instagram metrics for accountId={}",
                    socialAccountId
            );

            return new SocialMetrics(
                    metrics.get("followers"),
                    metrics.get("following"),
                    metrics.get("totalPosts"),
                    metrics.get("likes"),
                    metrics.get("comments"),
                    metrics.get("shares"),
                    metrics.get("total_interactions"),
                    metrics.get("views"),
                    metrics.get("reach")
            );
        }

        if ("FACEBOOK".equalsIgnoreCase(platform)) {

            Map<String, Long> metrics =
                    facebookMetricsClient.getMetrics(
                            userId,
                            socialAccountId
                    );

            if (!hasRealMetrics(metrics)) {
                logger.warn(
                        "No real Facebook metrics available for accountId={}",
                        socialAccountId
                );
                return null;
            }

            logger.info(
                    "Fetched real Facebook Page metrics for accountId={}",
                    socialAccountId
            );

            return new SocialMetrics(
                    metrics.get("followers"),
                    null,
                    null,
                    metrics.get("totalLikes"),
                    metrics.get("totalComments"),
                    metrics.get("totalShares"),
                    metrics.get("totalEngagements"),
                    metrics.get("totalViews")
            );
        }

        logger.warn(
                "Real metrics integration is not available for platform={}, accountId={}. Skipping snapshot.",
                platform,
                socialAccountId
        );

        return null;
    }

    private boolean hasRealMetrics(Map<String, Long> metrics) {
        return metrics != null
                && !metrics.isEmpty()
                && metrics.values().stream().anyMatch(value -> value != null);
    }
}
