package com.growfollowers.analytics.service;

import com.growfollowers.analytics.client.InternalSocialAccountClient;
import com.growfollowers.analytics.dto.SocialAccountResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ScheduledAnalyticsService {

    private static final Logger logger =
            LoggerFactory.getLogger(ScheduledAnalyticsService.class);

    private final InternalSocialAccountClient internalSocialAccountClient;

    public ScheduledAnalyticsService(
            InternalSocialAccountClient internalSocialAccountClient
    ) {
        this.internalSocialAccountClient = internalSocialAccountClient;
    }

    public List<SocialAccountResponse> getConnectedAccounts() {

        List<SocialAccountResponse> accounts =
                internalSocialAccountClient.getAllAccounts();

        List<SocialAccountResponse> connectedAccounts = accounts.stream()
                .filter(account -> account.getUserId() != null)
                .filter(account -> account.getId() != null)
                .filter(account ->
                        "CONNECTED".equalsIgnoreCase(account.getStatus())
                )
                .toList();

        logger.info(
                "Discovered {} connected social media accounts",
                connectedAccounts.size()
        );

        return connectedAccounts;
    }
}
