
import { useEffect, useState } from "react";

import {
  User,
  Bell,
  Globe,
  RotateCcw,
  Lock,
  Save,
} from "lucide-react";

import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router-dom";

import {
  getUserProfile,
  updateUserProfile,
  changeUserPassword,
} from "../services/userService";

import { logoutUser } from "../services/authService";

import "./Settings.css";

function getSavedPreference(key, defaultValue) {
  try {
    const savedValue = localStorage.getItem(key);

    return savedValue !== null
      ? JSON.parse(savedValue)
      : defaultValue;
  } catch {
    return defaultValue;
  }
}

function getErrorMessage(error, fallback) {
  return (
    error.response?.data?.message ||
    error.response?.data?.detail ||
    (typeof error.response?.data === "string"
      ? error.response.data
      : null) ||
    fallback
  );
}

function Settings() {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();

  // Profile state
  const [profile, setProfile] = useState({
    fullName: "",
    email: "",
  });

  // Original email is kept separately from the editable email.
  const [originalEmail, setOriginalEmail] = useState("");

  const [profileLoading, setProfileLoading] = useState(true);
  const [profileSaving, setProfileSaving] = useState(false);
  const [profileMessage, setProfileMessage] = useState("");
  const [profileError, setProfileError] = useState(false);

  // Password state
  const [passwordData, setPasswordData] = useState({
    currentPassword: "",
    newPassword: "",
    confirmPassword: "",
  });

  const [passwordSaving, setPasswordSaving] = useState(false);
  const [passwordMessage, setPasswordMessage] = useState("");
  const [passwordError, setPasswordError] = useState(false);

  // Preferences
  const [language, setLanguage] = useState(() =>
    getSavedPreference("growfollowers_language", "English")
  );

  const [notifications, setNotifications] = useState(() =>
    getSavedPreference("growfollowers_notifications", true)
  );

  const [saved, setSaved] = useState(true);

  const languageCodes = {
    English: "en",
    Hindi: "hi",
    Bengali: "bn",
  };

  // Load profile from backend
  useEffect(() => {
    let active = true;

    const loadProfile = async () => {
      try {
        const data = await getUserProfile();

        if (!active) return;

        setProfile({
          fullName: data.fullName || "",
          email: data.email || "",
        });

        // Store the original backend email.
        setOriginalEmail(
          (data.email || "").trim().toLowerCase()
        );
      } catch (error) {
        if (!active) return;

        setProfileError(true);

        setProfileMessage(
          getErrorMessage(error, "Unable to load your profile.")
        );
      } finally {
        if (active) {
          setProfileLoading(false);
        }
      }
    };

    loadProfile();

    return () => {
      active = false;
    };
  }, []);

  // Handle profile input changes
  const handleProfileChange = (event) => {
    const { name, value } = event.target;

    setProfile((previous) => ({
      ...previous,
      [name]: value,
    }));

    setProfileMessage("");
  };

  // Update profile
  const handleProfileSubmit = async (event) => {
    event.preventDefault();

    const fullName = profile.fullName.trim();
    const email = profile.email.trim().toLowerCase();

    if (fullName.length < 3 || fullName.length > 100) {
      setProfileError(true);

      setProfileMessage(
        "Name must be between 3 and 100 characters."
      );

      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setProfileError(true);
      setProfileMessage("Please enter a valid email address.");
      return;
    }

    setProfileSaving(true);
    setProfileMessage("");

    try {
      const updatedProfile = await updateUserProfile({
        fullName,
        email,
      });

      const previousUser = JSON.parse(
        localStorage.getItem("user") || "{}"
      );

      const updatedUser = {
        ...previousUser,
        fullName: updatedProfile.fullName,
        email: updatedProfile.email,
        role: updatedProfile.role,
      };

      localStorage.setItem(
        "user",
        JSON.stringify(updatedUser)
      );

      setProfile({
        fullName: updatedProfile.fullName,
        email: updatedProfile.email,
      });

      // If email changed, log out and require a fresh login.
      if (email !== originalEmail) {
        logoutUser();

        navigate("/", {
          replace: true,
          state: {
            message:
              "Email updated successfully. Please log in with your new email address.",
          },
        });

        return;
      }

      // Update the reference email after a successful save.
      setOriginalEmail(
        (updatedProfile.email || "").trim().toLowerCase()
      );

      setProfileError(false);
      setProfileMessage(t("profileUpdated"));
    } catch (error) {
      setProfileError(true);

      setProfileMessage(
        getErrorMessage(error, "Unable to update your profile.")
      );
    } finally {
      setProfileSaving(false);
    }
  };

  // Handle password input changes
  const handlePasswordChange = (event) => {
    const { name, value } = event.target;

    setPasswordData((previous) => ({
      ...previous,
      [name]: value,
    }));

    setPasswordMessage("");
  };

  // Change password
  const handlePasswordSubmit = async (event) => {
    event.preventDefault();

    if (passwordData.newPassword.length < 8) {
      setPasswordError(true);

      setPasswordMessage(
        "New password must contain at least 8 characters."
      );

      return;
    }

    if (
      passwordData.newPassword !== passwordData.confirmPassword
    ) {
      setPasswordError(true);
      setPasswordMessage("New passwords do not match.");
      return;
    }

    if (
      passwordData.currentPassword === passwordData.newPassword
    ) {
      setPasswordError(true);

      setPasswordMessage(
        "New password must be different from current password."
      );

      return;
    }

    setPasswordSaving(true);
    setPasswordMessage("");

    try {
      await changeUserPassword({
        currentPassword: passwordData.currentPassword,
        newPassword: passwordData.newPassword,
      });

      logoutUser();

      navigate("/", {
        replace: true,
        state: {
          message:
            "Password changed successfully. Please log in again.",
        },
      });
    } catch (error) {
      setPasswordError(true);

      setPasswordMessage(
        getErrorMessage(error, "Unable to change your password.")
      );
    } finally {
      setPasswordSaving(false);
    }
  };

  // Change language
  const handleLanguageChange = async (event) => {
    const selectedLanguage = event.target.value;

    setLanguage(selectedLanguage);

    try {
      await i18n.changeLanguage(
        languageCodes[selectedLanguage]
      );

      localStorage.setItem(
        "growfollowers_language_code",
        languageCodes[selectedLanguage]
      );

      localStorage.setItem(
        "growfollowers_language",
        JSON.stringify(selectedLanguage)
      );

      setSaved(true);
    } catch (error) {
      console.error("Language change failed:", error);
      setSaved(false);
    }
  };

  // Notification preference
  const handleNotificationChange = (event) => {
    const enabled = event.target.checked;

    setNotifications(enabled);

    try {
      localStorage.setItem(
        "growfollowers_notifications",
        JSON.stringify(enabled)
      );

      setSaved(true);
    } catch (error) {
      console.error(
        "Notification preference save failed:",
        error
      );

      setSaved(false);
    }
  };

  // Reset preferences
  const handleReset = async () => {
    try {
      await i18n.changeLanguage("en");

      localStorage.setItem(
        "growfollowers_language_code",
        "en"
      );

      localStorage.setItem(
        "growfollowers_language",
        JSON.stringify("English")
      );

      localStorage.setItem(
        "growfollowers_notifications",
        JSON.stringify(true)
      );

      setLanguage("English");
      setNotifications(true);
      setSaved(true);
    } catch (error) {
      console.error("Settings reset failed:", error);
      setSaved(false);
    }
  };

  return (
    <div className="settings-page">
      <header>
        <h1>{t("settings")}</h1>
        <p>{t("manageAccounts")}</p>
      </header>

      {/* Profile Settings */}
      <section className="settings-section">
        <h2>
          <User size={20} />
          {t("profileSettings")}
        </h2>

        <p>{t("accountInformation")}</p>

        {profileLoading ? (
          <p>Loading profile...</p>
        ) : (
          <form onSubmit={handleProfileSubmit}>
            <label htmlFor="profile-full-name">
              Full name
            </label>

            <input
              id="profile-full-name"
              type="text"
              name="fullName"
              value={profile.fullName}
              onChange={handleProfileChange}
              minLength={3}
              maxLength={100}
              required
              autoComplete="name"
            />

            <label htmlFor="profile-email">
              Email address
            </label>

            <input
              id="profile-email"
              type="email"
              name="email"
              value={profile.email}
              onChange={handleProfileChange}
              maxLength={150}
              required
              autoComplete="email"
            />

            <button
              type="submit"
              disabled={profileSaving}
            >
              <Save size={16} />
              {profileSaving
                ? t("saving")
                : t("saveProfile")}
            </button>

            {profileMessage && (
              <p
                role="status"
                style={{
                  color: profileError ? "#f87171" : "#4ade80",
                }}
              >
                {profileMessage}
              </p>
            )}
          </form>
        )}
      </section>

      {/* Change Password */}
      <section className="settings-section">
        <h2>
          <Lock size={20} />
          {t("changePassword")}
        </h2>

        <form onSubmit={handlePasswordSubmit}>
          <label htmlFor="current-password">
            {t("currentPassword")}
          </label>

          <input
            id="current-password"
            type="password"
            name="currentPassword"
            value={passwordData.currentPassword}
            onChange={handlePasswordChange}
            autoComplete="current-password"
            required
          />

          <label htmlFor="new-password">
            {t("newPassword")}
          </label>

          <input
            id="new-password"
            type="password"
            name="newPassword"
            value={passwordData.newPassword}
            onChange={handlePasswordChange}
            minLength={8}
            maxLength={100}
            autoComplete="new-password"
            required
          />

          <label htmlFor="confirm-password">
            {t("confirmNewPassword")}
          </label>

          <input
            id="confirm-password"
            type="password"
            name="confirmPassword"
            value={passwordData.confirmPassword}
            onChange={handlePasswordChange}
            autoComplete="new-password"
            required
          />

          <button
            type="submit"
            disabled={passwordSaving}
          >
            <Lock size={16} />
            {passwordSaving
              ? t("changing")
              : t("changePassword")}
          </button>

          {passwordMessage && (
            <p
              role="status"
              style={{
                color: passwordError ? "#f87171" : "#4ade80",
              }}
            >
              {passwordMessage}
            </p>
          )}
        </form>
      </section>

      {/* Language Settings */}
      <section className="settings-section">
        <h2>
          <Globe size={20} />
          {t("language")}
        </h2>

        <label htmlFor="language">
          {t("selectLanguage")}
        </label>

        <select
          id="language"
          value={language}
          onChange={handleLanguageChange}
        >
          <option value="English">English</option>
          <option value="Hindi">हिन्दी</option>
          <option value="Bengali">বাংলা</option>
        </select>
      </section>

      {/* Notifications */}
      <section className="settings-section">
        <h2>
          <Bell size={20} />
          {t("notifications")}
        </h2>

        <label htmlFor="notifications">
          <input
            id="notifications"
            type="checkbox"
            checked={notifications}
            onChange={handleNotificationChange}
          />

          {t("enableNotifications")}
        </label>
      </section>

      {/* Preferences */}
      <section className="settings-section">
        <h2>{t("preferences")}</h2>

        <p aria-live="polite">
          {saved
            ? t("saved")
            : "Unable to save preferences."}
        </p>

        <button
          type="button"
          onClick={handleReset}
        >
          <RotateCcw size={16} />
          {t("resetDefault")}
        </button>
      </section>
    </div>
  );
}

export default Settings;
