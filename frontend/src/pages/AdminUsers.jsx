
import { useEffect, useState } from "react";
import {
  Search,
  RefreshCw,
  Users,
  ShieldCheck,
} from "lucide-react";

import { useTranslation } from "react-i18next";

import {
  getAllUsers,
  updateUserRole,
} from "../services/adminService";

import "./AdminUsers.css";

function AdminUsers() {
  const { t } = useTranslation();

  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchUsers = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await getAllUsers();
      setUsers(Array.isArray(data) ? data : []);
    } catch (err) {
      console.error("Users loading error:", err);
      setError(
        err.response?.data?.message || "Unable to load users."
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchUsers();
  }, []);

  const handleRoleChange = async (userId, newRole) => {
    try {
      await updateUserRole(userId, newRole);

      setUsers((previousUsers) =>
        previousUsers.map((user) =>
          user.id === userId
            ? { ...user, role: newRole }
            : user
        )
      );

      alert(t("userRoleUpdated"));
    } catch (error) {
      console.error("Role update error:", error);

      alert(
        error.response?.data?.message ||
        t("roleUpdateFailed")
      );
    }
  };

  const filteredUsers = users.filter((user) =>
    `${user.fullName} ${user.email} ${user.role}`
      .toLowerCase()
      .includes(search.toLowerCase())
  );

  const currentUser = JSON.parse(
    localStorage.getItem("user") || "null"
  );

  return (
    <div className="admin-users-page">

      {/* PAGE HEADER */}
      <div className="admin-users-header">
        <div>
          <div className="admin-users-title">
            <ShieldCheck size={27} />
            <h1>{t("manageUsers")}</h1>
          </div>

          <p>{t("manageUsersDescription")}</p>
        </div>

        <button
          className="admin-refresh-btn"
          onClick={fetchUsers}
          disabled={loading}
          type="button"
        >
          <RefreshCw
            size={17}
            className={loading ? "admin-spinning" : ""}
          />
          {t("refresh")}
        </button>
      </div>

      {/* SEARCH */}
      <div className="admin-users-toolbar">
        <div className="admin-users-search">
          <Search size={19} />

          <input
            type="text"
            placeholder={t("searchUsersPlaceholder")}
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </div>
      </div>

      {/* ERROR */}
      {error && (
        <div className="admin-users-error">
          {error}
        </div>
      )}

      {/* USERS TABLE */}
      <div className="admin-users-table-card">
        {loading ? (
          <div className="admin-users-loading">
            {t("loadingUsers")}
          </div>
        ) : (
          <div className="admin-users-table-wrapper">
            <table className="admin-users-table">
              <thead>
                <tr>
                  <th>{t("id")}</th>
                  <th>{t("fullName")}</th>
                  <th>{t("email")}</th>
                  <th>{t("role")}</th>
                  <th>{t("createdAt")}</th>
                  <th>{t("action")}</th>
                </tr>
              </thead>

              <tbody>
                {filteredUsers.map((user) => (
                  <tr key={user.id}>
                    <td className="admin-user-id">
                      #{user.id}
                    </td>

                    <td className="admin-user-name">
                      {user.fullName}
                    </td>

                    <td className="admin-user-email">
                      {user.email}
                    </td>

                    <td>
                      <span
                        className={`admin-role-badge ${
                          user.role === "ADMIN"
                            ? "admin-role"
                            : "normal-role"
                        }`}
                      >
                        {user.role}
                      </span>
                    </td>

                    <td className="admin-user-date">
                      {user.createdAt
                        ? new Date(user.createdAt).toLocaleDateString()
                        : "N/A"}
                    </td>

                    <td>
                      <select
                        className="admin-role-select"
                        value={user.role}
                        onChange={(event) =>
                          handleRoleChange(
                            user.id,
                            event.target.value
                          )
                        }
                        disabled={user.email === currentUser?.email}
                        aria-label={t("changeRoleFor", {
                          name: user.fullName,
                        })}
                      >
                        <option value="USER">USER</option>
                        <option value="ADMIN">ADMIN</option>
                      </select>
                    </td>
                  </tr>
                ))}

                {filteredUsers.length === 0 && (
                  <tr>
                    <td colSpan="6" className="admin-users-empty">
                      <Users size={30} />
                      <p>{t("noUsersFound")}</p>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* FOOTER */}
      <div className="admin-users-footer">
        {t("showingUsers", {
          showing: filteredUsers.length,
          total: users.length,
        })}
      </div>

    </div>
  );
}

export default AdminUsers;
