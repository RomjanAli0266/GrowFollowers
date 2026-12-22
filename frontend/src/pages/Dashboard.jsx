
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";

import { getUserProfile } from "../services/userService";
import { logoutUser } from "../services/authService";

import "./Dashboard.css";

function Dashboard() {
  const navigate = useNavigate();
  const { t } = useTranslation();

  const [user, setUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const profile = await getUserProfile();
        setUser(profile);
      } catch (error) {
        console.error("Profile error:", error);

        if (
          error.response?.status === 401 ||
          error.response?.status === 403
        ) {
          logoutUser();
          navigate("/", { replace: true });
          return;
        }

        setError(t("profileLoadError"));
      } finally {
        setIsLoading(false);
      }
    };

    fetchProfile();
  }, [navigate, t]);

  return (
    <main className="dashboard-main">
      <header className="dashboard-header">
        <div>
          <h1>{t("dashboard")}</h1>
          <p>{t("welcomeMessage")}</p>
        </div>
      </header>

      {isLoading ? (
        <p>{t("loadingProfile")}</p>
      ) : error ? (
        <p role="alert">{error}</p>
      ) : (
        <>
          <section className="dashboard-welcome">
            <h2>
              {t("welcome")}, {user?.fullName}!
            </h2>

            <p>{t("dashboardDescription")}</p>

            <p>
              {t("email")}: {user?.email}
            </p>
          </section>

          <section className="dashboard-stats">
            <div className="stat-card">
              <span>{t("connectedAccounts")}</span>
              <h2>0</h2>
              <p>{t("connectedAccountsDescription")}</p>
            </div>

            <div className="stat-card">
              <span>{t("totalFollowers")}</span>
              <h2>0</h2>
              <p>{t("followersDescription")}</p>
            </div>

            <div className="stat-card">
              <span>{t("followerGrowth")}</span>
              <h2>0%</h2>
              <p>{t("growthDescription")}</p>
            </div>
          </section>
        </>
      )}
    </main>
  );
}

export default Dashboard;
