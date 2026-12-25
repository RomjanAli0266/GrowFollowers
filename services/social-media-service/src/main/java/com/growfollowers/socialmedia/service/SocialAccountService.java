
package com.growfollowers.socialmedia.service;

import com.growfollowers.socialmedia.dto.SocialAccountRequest;
import com.growfollowers.socialmedia.dto.SocialAccountResponse;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SocialAccountService {

  private final SocialAccountRepository socialAccountRepository;
  private final FacebookPageIntegrationRepository facebookPageIntegrationRepository;

  public SocialAccountService(
          SocialAccountRepository socialAccountRepository,
          FacebookPageIntegrationRepository facebookPageIntegrationRepository
  ) {
    this.socialAccountRepository = socialAccountRepository;
    this.facebookPageIntegrationRepository = facebookPageIntegrationRepository;
  }

  // Connect or reactivate a social media account.
  @Transactional
  public SocialAccountResponse connectAccount(
          Long userId,
          SocialAccountRequest request
  ) {

    SocialAccount account = socialAccountRepository
            .findByUserIdAndPlatformAndUsername(
                    userId,
                    request.getPlatform(),
                    request.getUsername()
            )
            .orElse(null);

    if (account != null) {

      if ("CONNECTED".equalsIgnoreCase(account.getStatus())) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This social media account is already connected"
        );
      }

      // Reactivate the existing row to preserve historical references.
      account.setStatus("CONNECTED");
      account.setProfileUrl(request.getProfileUrl());
      account.setDisplayName(request.getDisplayName());

      SocialAccount reactivatedAccount =
              socialAccountRepository.save(account);

      return mapToResponse(reactivatedAccount);
    }

    SocialAccount newAccount = new SocialAccount();

    newAccount.setUserId(userId);
    newAccount.setPlatform(request.getPlatform());
    newAccount.setUsername(request.getUsername());
    newAccount.setProfileUrl(request.getProfileUrl());
    newAccount.setDisplayName(request.getDisplayName());
    newAccount.setStatus("CONNECTED");

    SocialAccount savedAccount =
            socialAccountRepository.save(newAccount);

    return mapToResponse(savedAccount);
  }

  // Get all accounts of a user.
  public List<SocialAccountResponse> getUserAccounts(Long userId) {

    return socialAccountRepository.findByUserId(userId)
            .stream()
            .map(this::mapToResponse)
            .toList();
  }

  // Get all social accounts for trusted internal services.
  public List<SocialAccountResponse> getAllAccountsForInternalService() {

    return socialAccountRepository.findAll()
            .stream()
            .map(this::mapToResponse)
            .toList();
  }

  // Get a specific account.
  public SocialAccountResponse getAccount(Long accountId, Long userId) {

    SocialAccount account = socialAccountRepository
            .findByIdAndUserId(accountId, userId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Social media account not found"
            ));

    return mapToResponse(account);
  }

  // Disconnect an account without deleting its database row.
  @Transactional
  public void disconnectAccount(Long accountId, Long userId) {

    SocialAccount account = socialAccountRepository
            .findByIdAndUserId(accountId, userId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Social media account not found"
            ));

    if (account.getPlatform() == Platform.FACEBOOK) {

      String pageId = account.getPlatformAccountId();

      if (pageId != null && !pageId.isBlank()) {

        facebookPageIntegrationRepository
                .findByUserIdAndPageId(userId, pageId)
                .ifPresent(integration -> {
                  integration.setStatus("DISCONNECTED");
                  facebookPageIntegrationRepository.save(integration);
                });
      }
    }

    account.setStatus("DISCONNECTED");
    socialAccountRepository.save(account);
  }

  // Convert Entity into Response DTO.
  private SocialAccountResponse mapToResponse(SocialAccount account) {

    SocialAccountResponse response = new SocialAccountResponse(
            account.getId(),
            account.getUserId(),
            account.getPlatform(),
            account.getUsername(),
            account.getProfileUrl(),
            account.getDisplayName(),
            account.getStatus(),
            account.getCreatedAt()
    );

    response.setPlatformAccountId(account.getPlatformAccountId());

    return response;
  }

  // Update account.
  public SocialAccountResponse updateAccount(
          Long accountId,
          Long userId,
          SocialAccountRequest request
  ) {

    SocialAccount account = socialAccountRepository
            .findByIdAndUserId(accountId, userId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Social account not found"
            ));

    account.setPlatform(request.getPlatform());
    account.setUsername(request.getUsername());
    account.setProfileUrl(request.getProfileUrl());
    account.setDisplayName(request.getDisplayName());

    SocialAccount updatedAccount =
            socialAccountRepository.save(account);

    return mapToResponse(updatedAccount);
  }

  public List<SocialAccountResponse> getUserAccountsByPlatform(
          Long userId,
          Platform platform
  ) {

    return socialAccountRepository
            .findByUserIdAndPlatform(userId, platform)
            .stream()
            .map(this::mapToResponse)
            .toList();
  }

  public Page<SocialAccountResponse> getUserAccountsPaginated(
          Long userId,
          int page,
          int size
  ) {

    if (page < 0) {
      throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
              "Page number cannot be negative"
      );
    }

    if (size < 1 || size > 50) {
      throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
              "Page size must be between 1 and 50"
      );
    }

    Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by("id").ascending()
    );

    return socialAccountRepository
            .findByUserId(userId, pageable)
            .map(this::mapToResponse);
  }
}
