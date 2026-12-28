
import { useCallback, useEffect, useState } from "react";
import {
  Link as LinkIcon,
  Plus,
  Trash2,
  RefreshCw,
  Users,
  Pencil,
} from "lucide-react";

import { useNavigate, useSearchParams } from "react-router-dom";
import { useTranslation } from "react-i18next";

import {
  getSocialAccounts,
  connectSocialAccount,
  updateSocialAccount,
  disconnectSocialAccount,
  connectInstagramOAuth,
  connectFacebookOAuth,
  getInstagramOAuthProfile,
  getPendingFacebookPages,
  selectFacebookPage,
} from "../services/socialAccountService";

import { logoutUser } from "../services/authService";

import "./SocialAccounts.css";

const platforms = [
  "INSTAGRAM",
  "YOUTUBE",
  "FACEBOOK",
  "TIKTOK",
  "X",
];

const initialFormData = {
  platform: "INSTAGRAM",
  username: "",
  profileUrl: "",
  displayName: "",
};

function SocialAccounts() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { t } = useTranslation();

  const [accounts, setAccounts] = useState([]);
  const [instagramProfile, setInstagramProfile] = useState(null);
  const [pendingFacebookPages, setPendingFacebookPages] = useState([]);

  const [isLoading, setIsLoading] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isFacebookLoading, setIsFacebookLoading] = useState(false);
  const [selectedFacebookPage, setSelectedFacebookPage] = useState("");
  const [facebookPageId, setFacebookPageId] = useState("");
  const [isSelectingFacebookPage, setIsSelectingFacebookPage] =
    useState(false);

  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [showForm, setShowForm] = useState(false);
  const [editingAccountId, setEditingAccountId] = useState(null);

  const [formData, setFormData] = useState(initialFormData);

  const facebookAccount = !isLoading
    ? accounts.find(
        (account) =>
          account.platform === "FACEBOOK" &&
          account.status === "CONNECTED"
      )
    : null;

  // Load connected accounts and Instagram profile.
  const fetchAccounts = useCallback(async () => {
    try {
      setIsLoading(true);
      setError("");

      const data = await getSocialAccounts();

      const loadedAccounts = Array.isArray(data)
        ? data
        : data.content || [];

      setAccounts(loadedAccounts);

      const instagramAccount = loadedAccounts.find(
        (account) =>
          account.platform === "INSTAGRAM" &&
          account.status === "CONNECTED"
      );

      if (instagramAccount) {
        try {
          const profile = await getInstagramOAuthProfile(
            instagramAccount.id
          );

          setInstagramProfile(profile);
        } catch (profileError) {
          console.error("Instagram profile error:", profileError);
          setInstagramProfile(null);
        }
      } else {
        setInstagramProfile(null);
      }
    } catch (err) {
      console.error("Social account error:", err);

      if (
        err.response?.status === 401 ||
        err.response?.status === 403
      ) {
        logoutUser();
        navigate("/", { replace: true });
        return;
      }

      setError(
        err.response?.data?.message || t("loadAccountsError")
      );
    } finally {
      setIsLoading(false);
    }
  }, [navigate, t]);

  // Load pending Facebook Pages belonging to the logged-in user.
  const fetchPendingFacebookPages = useCallback(async () => {
    try {
      setIsFacebookLoading(true);

      const pages = await getPendingFacebookPages();

      const loadedPages = Array.isArray(pages) ? pages : [];

      setPendingFacebookPages(loadedPages);

      if (loadedPages.length > 0) {
        setSelectedFacebookPage(loadedPages[0].pageId);
      } else {
        setSelectedFacebookPage("");
      }
    } catch (err) {
      console.error("Pending Facebook Pages error:", err);

      if (
        err.response?.status === 401 ||
        err.response?.status === 403
      ) {
        logoutUser();
        navigate("/", { replace: true });
        return;
      }

      setPendingFacebookPages([]);
    } finally {
      setIsFacebookLoading(false);
    }
  }, [navigate]);

  // Initial data loading.
  useEffect(() => {
    let active = true;

    Promise.resolve().then(() => {
      if (!active) return;

      fetchAccounts();
      fetchPendingFacebookPages();
    });

    return () => {
      active = false;
    };
  }, [fetchAccounts, fetchPendingFacebookPages]);

  // Handle Facebook OAuth callback query parameters.
  useEffect(() => {
    let active = true;

    const facebookStatus = searchParams.get("facebook");

    if (!facebookStatus) {
      return undefined;
    }

    Promise.resolve().then(() => {
      if (!active) return;

      if (facebookStatus === "select") {
        setMessage(t("facebookAuthorizationSuccess"));
        setError("");
      } else if (facebookStatus === "error") {
        setError(t("facebookAuthorizationError"));
        setMessage("");
      }

      const updatedParams = new URLSearchParams(searchParams);
      updatedParams.delete("facebook");

      setSearchParams(updatedParams, { replace: true });
    });

    return () => {
      active = false;
    };
  }, [searchParams, setSearchParams, t]);

  // Handle form changes.
  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  // Open new account form.
  const handleNewAccount = () => {
    setEditingAccountId(null);
    setFormData(initialFormData);
    setError("");
    setMessage("");
    setShowForm((previous) => !previous);
  };

  // Edit existing account.
  const handleEdit = (account) => {
    setEditingAccountId(account.id);

    setFormData({
      platform: account.platform || "INSTAGRAM",
      username: account.username || "",
      profileUrl: account.profileUrl || "",
      displayName: account.displayName || "",
    });

    setError("");
    setMessage("");
    setShowForm(true);

    window.scrollTo({
      top: 0,
      behavior: "smooth",
    });
  };

  // Cancel account form.
  const handleCancel = () => {
    setShowForm(false);
    setEditingAccountId(null);
    setFormData(initialFormData);
    setError("");
  };

  // Save or update social account.
  const handleSaveAccount = async (event) => {
    event.preventDefault();

    try {
      setIsSubmitting(true);
      setError("");
      setMessage("");

      if (editingAccountId !== null) {
        await updateSocialAccount(editingAccountId, formData);
        setMessage(t("accountUpdatedSuccess"));
      } else {
        await connectSocialAccount(formData);
        setMessage(t("accountConnectedSuccess"));
      }

      setFormData(initialFormData);
      setEditingAccountId(null);
      setShowForm(false);

      await fetchAccounts();
    } catch (err) {
      console.error("Social account save error:", err);

      setError(
        err.response?.data?.message ||
          (editingAccountId !== null
            ? t("updateAccountError")
            : t("connectAccountError"))
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  // Instagram OAuth.
  const handleInstagramConnect = async () => {
    try {
      setError("");
      setMessage("");

      const authorizationUrl = await connectInstagramOAuth();

      if (!authorizationUrl) {
        throw new Error(
          "Instagram authorization URL was not returned."
        );
      }

      window.location.assign(authorizationUrl);
    } catch (err) {
      console.error("Instagram OAuth error:", err);

      setError(
        err.response?.data?.message ||
          err.message ||
          t("startInstagramConnectionError")
      );
    }
  };

  // Facebook OAuth.
  const handleFacebookConnect = async () => {
    try {
      setError("");
      setMessage("");

      const authorizationUrl = await connectFacebookOAuth(
        facebookPageId
      );

      if (!authorizationUrl) {
        throw new Error(t("authorizationUrlMissing"));
      }

      window.location.assign(authorizationUrl);
    } catch (err) {
      console.error("Facebook OAuth error:", err);

      setError(
        err.response?.data?.message ||
          err.message ||
          t("facebookConnectionStartError")
      );
    }
  };

  // Select a discovered Facebook Page.
  const handleFacebookPageSelect = async () => {
    if (!selectedFacebookPage) {
      setError(t("selectFacebookPagePrompt"));
      return;
    }

    try {
      setIsSelectingFacebookPage(true);
      setError("");
      setMessage("");

      await selectFacebookPage(selectedFacebookPage);

      setMessage(t("facebookPageConnectedSuccess"));

      setPendingFacebookPages([]);
      setSelectedFacebookPage("");

      await fetchAccounts();
      await fetchPendingFacebookPages();
    } catch (err) {
      console.error("Facebook Page selection error:", err);

      setError(
        err.response?.data?.message ||
          t("facebookPageConnectionError")
      );
    } finally {
      setIsSelectingFacebookPage(false);
    }
  };

  // Refresh Facebook Page discovery.
  const handleRefreshFacebookPages = async () => {
    setError("");
    await fetchPendingFacebookPages();
  };

  // Disconnect social account.
  const handleDisconnect = async (accountId) => {
    const confirmed = window.confirm(
      t("confirmDisconnect")
    );

    if (!confirmed) return;

    try {
      setError("");
      setMessage("");

      await disconnectSocialAccount(accountId);

      setMessage(t("accountDisconnectedSuccess"));

      await fetchAccounts();
    } catch (err) {
      console.error("Disconnect error:", err);

      setError(
        err.response?.data?.message ||
          t("disconnectAccountError")
      );
    }
  };

  return (
    <main className="dashboard-main">
      <header className="social-header">
        <div>
          <h1>{t("socialAccounts")}</h1>
          <p>{t("manageSocialAccounts")}</p>
        </div>

        <div className="social-header-actions">
          <button
            type="button"
            className="instagram-connect-button"
            onClick={handleInstagramConnect}
          >
            <LinkIcon size={18} />
            {t("connectInstagram")}
          </button>

          <button
            type="button"
            className="facebook-connect-button"
            onClick={handleFacebookConnect}
          >
            <LinkIcon size={18} />
            {t("connectFacebook")}
          </button>

          <button
            type="button"
            className="connect-button"
            onClick={handleNewAccount}
          >
            <Plus size={18} />
            {t("connectAccount")}
          </button>
        </div>
      </header>

            {/* Optional Facebook Page ID */}
            <section className="social-form-card facebook-page-id-entry">
              <h2>Facebook Page ID (Optional)</h2>
              <p>
                If automatic Page discovery does not work, enter your Facebook
                Page ID here and then click Connect Facebook.
              </p>

              <label htmlFor="facebookPageId">
                Facebook Page ID
              </label>

              <input
                id="facebookPageId"
                type="text"
                inputMode="numeric"
                placeholder="Enter your Facebook Page ID"
                value={facebookPageId}
                onChange={(event) =>
                  setFacebookPageId(
                    event.target.value.replace(/\D/g, "")
                  )
                }
                maxLength={100}
              />
            </section>

      {/* Facebook connection success banner */}
      {facebookAccount && (
        <div className="social-success" role="status">
          {t("facebookPageConnectedBanner", {
            pageName:
              facebookAccount.displayName ||
              facebookAccount.username ||
              t("facebookPageFallback"),
          })}
        </div>
      )}

      {message && (
        <div className="social-success" role="status">
          {message}
        </div>
      )}

      {error && (
        <div className="social-error" role="alert">
          {error}
        </div>
      )}

      {/* Facebook Page selection */}
      {(pendingFacebookPages.length > 0 || isFacebookLoading) && (
        <section className="social-form-card facebook-page-selection">
          <div className="social-section-heading">
            <div>
              <h2>{t("facebookPageSelectionTitle")}</h2>
              <p>{t("facebookPageSelectionDescription")}</p>
            </div>

            <button
              type="button"
              className="refresh-button"
              onClick={handleRefreshFacebookPages}
              disabled={isFacebookLoading}
            >
              <RefreshCw size={17} />
              {t("refresh")}
            </button>
          </div>

          {isFacebookLoading ? (
            <p>{t("loadingFacebookPages")}</p>
          ) : (
            <>
              <label htmlFor="facebookPage">
                {t("availableFacebookPages")}
              </label>

              <select
                id="facebookPage"
                value={selectedFacebookPage}
                onChange={(event) =>
                  setSelectedFacebookPage(event.target.value)
                }
              >
                {pendingFacebookPages.map((page) => (
                  <option
                    key={page.pageId}
                    value={page.pageId}
                  >
                    {page.pageName}
                  </option>
                ))}
              </select>

              <div className="social-form-actions">
                <button
                  type="button"
                  className="facebook-connect-button"
                  onClick={handleFacebookPageSelect}
                  disabled={
                    isSelectingFacebookPage ||
                    !selectedFacebookPage
                  }
                >
                  {isSelectingFacebookPage
                    ? t("connecting")
                    : t("connectSelectedPage")}
                </button>
              </div>
            </>
          )}
        </section>
      )}

      {showForm && (
        <section className="social-form-card">
          <h2>
            {editingAccountId !== null
              ? t("editSocialAccount")
              : t("connectSocialAccount")}
          </h2>

          <form onSubmit={handleSaveAccount}>
            <label htmlFor="platform">
              {t("platform")}
            </label>

            <select
              id="platform"
              name="platform"
              value={formData.platform}
              onChange={handleChange}
              required
            >
              {platforms.map((platform) => (
                <option key={platform} value={platform}>
                  {platform}
                </option>
              ))}
            </select>

            <label htmlFor="username">
              {t("username")}
            </label>

            <input
              id="username"
              type="text"
              name="username"
              placeholder={t("enterUsername")}
              value={formData.username}
              onChange={handleChange}
              maxLength={100}
              required
            />

            <label htmlFor="displayName">
              {t("displayName")}
            </label>

            <input
              id="displayName"
              type="text"
              name="displayName"
              placeholder={t("enterDisplayName")}
              value={formData.displayName}
              onChange={handleChange}
              maxLength={150}
            />

            <label htmlFor="profileUrl">
              {t("profileUrl")}
            </label>

            <input
              id="profileUrl"
              type="url"
              name="profileUrl"
              placeholder="https://..."
              value={formData.profileUrl}
              onChange={handleChange}
              maxLength={500}
            />

            <div className="social-form-actions">
              <button
                type="submit"
                disabled={isSubmitting}
                className="connect-button"
              >
                {isSubmitting
                  ? t("saving")
                  : editingAccountId !== null
                    ? t("updateAccount")
                    : t("connect")}
              </button>

              <button
                type="button"
                className="cancel-button"
                onClick={handleCancel}
              >
                {t("cancel")}
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="social-accounts-section">
        <div className="social-section-heading">
          <h2>{t("connectedAccounts")}</h2>

          <button
            type="button"
            className="refresh-button"
            onClick={fetchAccounts}
            disabled={isLoading}
          >
            <RefreshCw size={17} />
            {t("refresh")}
          </button>
        </div>

        {isLoading ? (
          <p>{t("loadingAccounts")}</p>
        ) : accounts.length === 0 ? (
          <div className="social-empty">
            <LinkIcon size={35} />
            <h3>{t("noAccountsConnected")}</h3>
            <p>{t("connectFirstAccount")}</p>
          </div>
        ) : (
          <div className="social-account-grid">
            {accounts.map((account) => (
              <div
                className="social-account-card"
                key={account.id}
              >
                <div className="social-account-top">
                  <div className="social-platform-icon">
                    <Users size={24} />
                  </div>

                  <span className="social-status">
                    {account.status === "CONNECTED"
                      ? t("connected")
                      : account.status === "DISCONNECTED"
                        ? t("disconnected")
                        : account.status === "RECONNECT_REQUIRED"
                          ? t("reconnectRequired")
                          : account.status}
                  </span>
                </div>

                <h3>
                  {account.displayName || account.username}
                </h3>

                <p>@{account.username}</p>

                {account.platform === "INSTAGRAM" &&
                  instagramProfile &&
                  instagramProfile.username === account.username && (
                    <p className="instagram-profile-id">
                      {t("instagramId")}: {instagramProfile.id}
                    </p>
                  )}

                <span className="social-platform-name">
                  {account.platform}
                </span>

                <div className="social-form-actions">
                  <button
                    type="button"
                    className="connect-button"
                    onClick={() => handleEdit(account)}
                  >
                    <Pencil size={16} />
                    {t("edit")}
                  </button>

                  <button
                    type="button"
                    className="disconnect-button"
                    onClick={() =>
                      handleDisconnect(account.id)
                    }
                  >
                    <Trash2 size={16} />
                    {t("disconnect")}
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </main>
  );
}

export default SocialAccounts;
