
import {
  LayoutDashboard,
  Users,
  Link as LinkIcon,
  ChartNoAxesCombined,
  Settings,
  LogOut,
  ShieldCheck,
} from "lucide-react";

import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";

import { logoutUser } from "../services/authService";

import "./DashboardLayout.css";

function DashboardLayout() {
  const navigate = useNavigate();
  const { t } = useTranslation();

  // Get logged-in user
  const user = JSON.parse(localStorage.getItem("user") || "null");

  // Check admin role
  const isAdmin = user?.role === "ADMIN";

  const handleLogout = () => {
    logoutUser();
    navigate("/", { replace: true });
  };

  return (
    <div className="dashboard-layout">
      <aside className="dashboard-sidebar">
        <div className="dashboard-brand">
          <ChartNoAxesCombined size={25} />
          <span>GrowFollowers</span>
        </div>

        <nav className="dashboard-nav" aria-label={t("mainNavigation")}>
          <NavLink to="/dashboard" end>
            <LayoutDashboard size={19} />
            <span>{t("dashboard")}</span>
          </NavLink>

          {/* Admin navigation */}
          {isAdmin && (
            <NavLink to="/admin/users">
              <ShieldCheck size={19} />
              <span>{t("manageUsers")}</span>
            </NavLink>
          )}

          <NavLink to="/audience">
            <Users size={19} />
            <span>{t("audience")}</span>
          </NavLink>

          <NavLink to="/social-accounts">
            <LinkIcon size={19} />
            <span>{t("socialAccounts")}</span>
          </NavLink>

          <NavLink to="/analytics">
            <ChartNoAxesCombined size={19} />
            <span>{t("analytics")}</span>
          </NavLink>

          <NavLink to="/settings">
            <Settings size={19} />
            <span>{t("settings")}</span>
          </NavLink>
        </nav>

        <button
          type="button"
          className="dashboard-logout"
          onClick={handleLogout}
          aria-label={t("logout")}
        >
          <LogOut size={19} />
          <span>{t("logout")}</span>
        </button>
      </aside>

      <main className="dashboard-layout-main">
        <Outlet />
      </main>
    </div>
  );
}

export default DashboardLayout;
