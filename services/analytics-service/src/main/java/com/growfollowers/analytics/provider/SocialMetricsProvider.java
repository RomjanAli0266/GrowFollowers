package com.growfollowers.analytics.provider;

import com.growfollowers.analytics.dto.SocialMetrics;

public interface SocialMetricsProvider {

    SocialMetrics fetchMetrics(
            Long userId,
            Long socialAccountId,
            String platform
    );
}