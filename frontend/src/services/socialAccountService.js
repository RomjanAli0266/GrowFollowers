
import api from "./api";

// Connect a social media account
export const connectSocialAccount = async (accountData) => {
  const response = await api.post(
    "/api/social-accounts",
    accountData
  );

  return response.data;
};

// Get all connected social media accounts
export const getSocialAccounts = async () => {
  const response = await api.get("/api/social-accounts");
  return response.data;
};

// Get a specific social media account
export const getSocialAccountById = async (accountId) => {
  const response = await api.get(
    `/api/social-accounts/${accountId}`
  );

  return response.data;
};

// Update a social media account
export const updateSocialAccount = async (
  accountId,
  accountData
) => {
  const response = await api.put(
    `/api/social-accounts/${accountId}`,
    accountData
  );

  return response.data;
};

// Disconnect a social media account
export const disconnectSocialAccount = async (accountId) => {
  await api.delete(`/api/social-accounts/${accountId}`);
};

// Start Instagram OAuth connection
export const connectInstagramOAuth = async () => {
  const response = await api.get(
    "/api/social-accounts/instagram/connect"
  );

  return response.data.authorizationUrl;
};

// Start Facebook OAuth with an optional Page ID
export const connectFacebookOAuth = async (facebookPageId = "") => {
  const response = await api.get(
    "/api/social-accounts/facebook/connect",
    {
      params: facebookPageId.trim()
        ? { facebookPageId: facebookPageId.trim() }
        : {},
    }
  );

  return response.data.authorizationUrl;
};

// Get Facebook Pages discovered during OAuth
export const getPendingFacebookPages = async () => {
  const response = await api.get(
    "/api/social-accounts/facebook/pending-pages"
  );

  return response.data;
};

// Select a discovered Facebook Page
export const selectFacebookPage = async (pageId) => {
  const response = await api.post(
    "/api/social-accounts/facebook/select-page",
    { pageId }
  );

  return response.data;
};

// Get Instagram OAuth profile
export const getInstagramOAuthProfile = async (accountId) => {
  const response = await api.get(
    `/api/social-accounts/instagram/oauth-profile/${accountId}`
  );

  return typeof response.data === "string"
    ? JSON.parse(response.data)
    : response.data;
};
