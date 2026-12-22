
import { useEffect, useState } from "react";
import {
  Users,
  UserCheck,
  ShieldCheck,
  RefreshCw,
} from "lucide-react";

import { getDashboardStats } from "../services/dashboardService";
import "./AdminDashboard.css";

function AdminDashboard() {
  const [stats, setStats] = useState({
    totalUsers: 0,
    totalNormalUsers: 0,
    totalAdmins: 0,
  });

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchStats = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await getDashboardStats();
      setStats(data);
    } catch (err) {
      console.error("Dashboard statistics error:", err);
      setError(
        err.response?.data?.message ||
        "Unable to load dashboard statistics."
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchStats();
  }, []);

  const statCards = [
    {
      title: "Total Users",
      value: stats.totalUsers,
      icon: Users,
    },
    {
      title: "Normal Users",
      value: stats.totalNormalUsers,
      icon: UserCheck,
    },
    {
      title: "Total Admins",
      value: stats.totalAdmins,
      icon: ShieldCheck,
    },
  ];

  return (
    <main className="admin-dashboard-page">

      <header className="admin-dashboard-header">
        <div>
          <h1>Admin Dashboard</h1>
          <p>Manage and monitor your GrowFollowers platform.</p>
        </div>

        <button
          className="admin-dashboard-refresh"
          onClick={fetchStats}
          disabled={loading}
        >
          <RefreshCw size={16} />
          {loading ? "Loading..." : "Refresh"}
        </button>
      </header>

      {error && (
        <p className="admin-dashboard-error" role="alert">
          {error}
        </p>
      )}

      <section className="admin-dashboard-stats">
        {statCards.map((card) => {
          const Icon = card.icon;

          return (
            <article className="admin-dashboard-stat-card" key={card.title}>
              <div className="admin-stat-icon">
                <Icon size={26} />
              </div>

              <h3>{card.title}</h3>

              <h2>{loading ? "..." : card.value}</h2>
            </article>
          );
        })}
      </section>

    </main>
  );
}

export default AdminDashboard;
