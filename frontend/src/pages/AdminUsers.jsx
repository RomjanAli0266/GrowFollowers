import { useEffect, useState, useCallback } from "react";
import {
  Search,
  RefreshCw,
  Users,
  ShieldCheck,
  UserCheck,
  Shield,
  UserX,
} from "lucide-react";

import { useTranslation } from "react-i18next";

import {
  getAllUsers,
  updateUserRole,
  updateUserStatus,
} from "../services/adminService";

import "./AdminUsers.css";

function AdminUsers() {
  const { t } = useTranslation();

  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState("");
  const [roleFilter, setRoleFilter] = useState("ALL");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");
  const [updatingUserId, setUpdatingUserId] = useState(null);
  const [viewingUser, setViewingUser] = useState(null);
  const [currentPage, setCurrentPage] = useState(1);
  const [usersPerPage, setUsersPerPage] = useState(5);

  useEffect(() => {
    setCurrentPage(1);
  }, [search, roleFilter, statusFilter, dateFrom, dateTo, usersPerPage]);

  const fetchUsers = useCallback(async (isActive = () => true) => {
    try {
      setRefreshing(true);
      setError("");

      const data = await getAllUsers();

      if (isActive()) {
        setUsers(Array.isArray(data) ? data : []);
      }
    } catch (err) {
      console.error("Users loading error:", err);

      if (isActive()) {
        setError(
          err.response?.data?.message || "Unable to load users."
        );
      }
    } finally {
      if (isActive()) {
        setLoading(false);
        setRefreshing(false);
      }
    }
  }, []);

  useEffect(() => {
    let active = true;

    fetchUsers(() => active);

    return () => {
      active = false;
    };
  }, [fetchUsers]);

  let currentUser = null;

  try {
    currentUser = JSON.parse(
      localStorage.getItem("user") || "null"
    );
  } catch {
    currentUser = null;
  }

  const handleRoleChange = async (userId, newRole) => {
    const selectedUser = users.find(
      (user) => user.id === userId
    );

    if (!selectedUser || updatingUserId !== null) return;

    const previousRole = selectedUser.role;

    if (previousRole === newRole) return;

    const confirmed = window.confirm(
      `Are you sure you want to change ${selectedUser.fullName}'s role from ${previousRole} to ${newRole}?`
    );

    if (!confirmed) return;

    try {
      setUpdatingUserId(userId);
      setError("");

      const updatedUser = await updateUserRole(userId, newRole);

      setUsers((previousUsers) =>
        previousUsers.map((user) =>
          user.id === userId
            ? {
                ...user,
                role: updatedUser?.role || newRole,
              }
            : user
        )
      );

      alert(t("userRoleUpdated"));
    } catch (err) {
      console.error("Role update error:", err);

      setError(
        err.response?.data?.message || t("roleUpdateFailed")
      );
    } finally {
      setUpdatingUserId(null);
    }
  };

  const handleStatusChange = async (userId) => {
    const selectedUser = users.find(
      (user) => user.id === userId
    );

    if (!selectedUser || updatingUserId !== null) return;

    const isCurrentlyActive = selectedUser.active !== false;
    const newActiveStatus = !isCurrentlyActive;

    if (
      !newActiveStatus &&
      selectedUser.email?.toLowerCase() ===
        currentUser?.email?.toLowerCase()
    ) {
      setError("You cannot deactivate your own account.");
      return;
    }

    const action = newActiveStatus ? "activate" : "deactivate";

    const confirmed = window.confirm(
      `Are you sure you want to ${action} ${selectedUser.fullName}'s account?`
    );

    if (!confirmed) return;

    try {
      setUpdatingUserId(userId);
      setError("");

      const updatedUser = await updateUserStatus(
        userId,
        newActiveStatus
      );

      setUsers((previousUsers) =>
        previousUsers.map((user) =>
          user.id === userId
            ? {
                ...user,
                active:
                  updatedUser?.active ?? newActiveStatus,
              }
            : user
        )
      );

      alert(
        newActiveStatus
          ? "User account activated successfully."
          : "User account deactivated successfully."
      );
    } catch (err) {
      console.error("Account status update error:", err);

      setError(
        err.response?.data?.message ||
          `Unable to ${action} user account.`
      );
    } finally {
      setUpdatingUserId(null);
    }
  };

  const normalizedSearch = search.trim().toLowerCase();

  const filteredUsers = users.filter((user) => {
    const matchesSearch = [
      user.fullName,
      user.email,
      user.role,
      user.id,
    ]
      .join(" ")
      .toLowerCase()
      .includes(normalizedSearch);

    const matchesRole =
      roleFilter === "ALL" || user.role === roleFilter;

    const matchesStatus =
      statusFilter === "ALL" ||
      (statusFilter === "ACTIVE" && user.active !== false) ||
      (statusFilter === "INACTIVE" && user.active === false);

    const registrationDate = user.createdAt
      ? new Date(user.createdAt)
      : null;

    const fromDate = dateFrom
      ? new Date(`${dateFrom}T00:00:00`)
      : null;

    const toDate = dateTo
      ? new Date(`${dateTo}T23:59:59.999`)
      : null;

    const matchesDate =
      (!fromDate ||
        (registrationDate && registrationDate >= fromDate)) &&
      (!toDate ||
        (registrationDate && registrationDate <= toDate));

    return matchesSearch && matchesRole && matchesStatus && matchesDate;
  });

  const totalPages = Math.max(
    1,
    Math.ceil(filteredUsers.length / usersPerPage)
  );

  const safeCurrentPage = Math.min(currentPage, totalPages);

  const startIndex = (safeCurrentPage - 1) * usersPerPage;

  const paginatedUsers = filteredUsers.slice(
    startIndex,
    startIndex + usersPerPage
  );

  const totalAdmins = users.filter(
    (user) => user.role === "ADMIN"
  ).length;

  const totalNormalUsers = users.filter(
    (user) => user.role === "USER"
  ).length;

  const summaryCards = [
    {
      label: "Total Users",
      value: users.length,
      icon: Users,
      type: "total",
    },
    {
      label: "Normal Users",
      value: totalNormalUsers,
      icon: UserCheck,
      type: "normal",
    },
    {
      label: "Administrators",
      value: totalAdmins,
      icon: ShieldCheck,
      type: "admin",
    },
  ];

  return (
    <main className="admin-users-page">
      <header className="admin-users-header">
        <div>
          <div className="admin-users-title">
            <ShieldCheck size={27} />
            <h1>{t("manageUsers")}</h1>
          </div>

          <p>{t("manageUsersDescription")}</p>
        </div>

        <button
          className="admin-refresh-btn"
          onClick={() => fetchUsers()}
          disabled={refreshing || updatingUserId !== null}
          type="button"
        >
          <RefreshCw
            size={17}
            className={refreshing ? "admin-spinning" : ""}
          />
          {refreshing ? "Refreshing..." : t("refresh")}
        </button>
      </header>

      <section className="admin-users-summary">
        {summaryCards.map((card) => {
          const Icon = card.icon;

          return (
            <article
              className={`admin-users-summary-card ${card.type}`}
              key={card.label}
            >
              <div className="admin-summary-icon">
                <Icon size={22} />
              </div>

              <div>
                <span>{card.label}</span>
                <strong>
                  {loading ? "..." : card.value.toLocaleString("en-IN")}
                </strong>
              </div>
            </article>
          );
        })}
      </section>

      <section className="admin-users-toolbar">
        <div className="admin-users-search">
          <Search size={19} />

          <input
            type="text"
            placeholder={t("searchUsersPlaceholder")}
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            aria-label="Search users"
          />
        </div>

        <div className="admin-users-filter">
          <Shield size={17} />

          <select
            value={roleFilter}
            onChange={(event) => setRoleFilter(event.target.value)}
            aria-label="Filter users by role"
          >
            <option value="ALL">All Roles</option>
            <option value="USER">Normal Users</option>
            <option value="ADMIN">Administrators</option>
          </select>
        </div>

        <div className="admin-users-filter">
          <UserCheck size={17} />

          <select
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}
            aria-label="Filter users by account status"
          >
            <option value="ALL">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
        </div>

                <div className="admin-users-filter admin-date-filter">
                  <label>
                    From
                    <input
                      type="date"
                      value={dateFrom}
                      max={dateTo || undefined}
                      onChange={(event) => setDateFrom(event.target.value)}
                      aria-label="Registration date from"
                    />
                  </label>

                  <label>
                    To
                    <input
                      type="date"
                      value={dateTo}
                      min={dateFrom || undefined}
                      onChange={(event) => setDateTo(event.target.value)}
                      aria-label="Registration date to"
                    />
                  </label>

                  {(dateFrom || dateTo) && (
                    <button
                      type="button"
                      onClick={() => {
                        setDateFrom("");
                        setDateTo("");
                      }}
                    >
                      Clear
                    </button>
                  )}
                </div>
      </section>

      {error && (
        <div className="admin-users-error" role="alert">
          {error}
        </div>
      )}

      <section className="admin-users-table-card">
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
                  <th>Account Status</th>
                  <th>{t("createdAt")}</th>
                  <th>{t("action")}</th>
                </tr>
              </thead>

              <tbody>
                {paginatedUsers.map((user) => {
                  const isActive = user.active !== false;
                  const isCurrentUser =
                    user.email?.toLowerCase() ===
                      currentUser?.email?.toLowerCase()
                  const isUpdating = updatingUserId === user.id;

                  return (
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
                          className={
                            "admin-role-badge " +
                            (user.role === "ADMIN"
                              ? "admin-role"
                              : "normal-role")
                          }
                        >
                          {user.role}
                        </span>
                      </td>

                      <td>
                        <span
                          className={`admin-account-status ${
                            isActive
                              ? "account-active"
                              : "account-inactive"
                          }`}
                        >
                          {isActive ? (
                            <UserCheck size={15} />
                          ) : (
                            <UserX size={15} />
                          )}
                          {isActive ? "Active" : "Inactive"}
                        </span>
                      </td>

                      <td className="admin-user-date">
                        {user.createdAt
                          ? new Date(user.createdAt).toLocaleDateString()
                          : "N/A"}
                      </td>

                      <td className="admin-user-actions">

                        <button
                            type="button"
                            className="admin-view-details-btn"
                            onClick={() => setViewingUser(user)}
                            disabled={updatingUserId !== null}
                          >
                            View Details
                        </button>
                        <select
                          className="admin-role-select"
                          value={user.role}
                          onChange={(event) =>
                            handleRoleChange(user.id, event.target.value)
                          }
                          disabled={
                            isCurrentUser ||
                            updatingUserId !== null
                          }
                          aria-label={t("changeRoleFor", {
                            name: user.fullName,
                          })}
                        >
                          <option value="USER">USER</option>
                          <option value="ADMIN">ADMIN</option>
                        </select>

                        <button
                          type="button"
                          className={`admin-account-toggle-btn ${
                            isActive
                              ? "deactivate-account-btn"
                              : "activate-account-btn"
                          }`}
                          onClick={() => handleStatusChange(user.id)}
                          disabled={
                            isCurrentUser && isActive ||
                            updatingUserId !== null
                          }
                        >
                          {isUpdating
                            ? "Updating..."
                            : isActive
                              ? "Deactivate"
                              : "Activate"}
                        </button>

                        {isUpdating && (
                          <span className="admin-role-updating">
                            Updating...
                          </span>
                        )}
                      </td>
                    </tr>
                  );
                })}

                {filteredUsers.length === 0 && (
                  <tr>
                    <td colSpan="7" className="admin-users-empty">
                      <Users size={30} />
                      <p>{t("noUsersFound")}</p>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <footer className="admin-users-footer">
        <div className="admin-pagination-info">
          Showing{" "}
          <strong>
            {filteredUsers.length === 0 ? 0 : startIndex + 1}
            {" - "}
            {Math.min(startIndex + usersPerPage, filteredUsers.length)}
          </strong>
          {" "}of{" "}
          <strong>{filteredUsers.length}</strong> filtered users
          {" "}({users.length} total)
        </div>

        <div className="admin-pagination-controls">
          <label htmlFor="admin-users-per-page">
            Rows per page:
          </label>

          <select
            id="admin-users-per-page"
            value={usersPerPage}
            onChange={(event) => {
              setUsersPerPage(Number(event.target.value));
            }}
          >
            <option value={5}>5</option>
            <option value={10}>10</option>
            <option value={20}>20</option>
          </select>

          <button
            type="button"
            disabled={safeCurrentPage === 1}
            onClick={() => setCurrentPage((page) => page - 1)}
          >
            Previous
          </button>

          <span>
            Page <strong>{safeCurrentPage}</strong> of{" "}
            <strong>{totalPages}</strong>
          </span>

          <button
            type="button"
            disabled={safeCurrentPage === totalPages}
            onClick={() => setCurrentPage((page) => page + 1)}
          >
            Next
          </button>
        </div>
      </footer>

      {viewingUser && (
        <div
          className="admin-details-overlay"
          onClick={() => setViewingUser(null)}
        >
          <section
            className="admin-details-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="admin-details-title"
            onClick={(event) => event.stopPropagation()}
          >
            <header className="admin-details-header">
              <h2 id="admin-details-title">User Details</h2>

              <button
                type="button"
                onClick={() => setViewingUser(null)}
                aria-label="Close user details"
              >
                ×
              </button>
            </header>

            <div className="admin-details-content">
              <div>
                <span>User ID</span>
                <strong>#{viewingUser.id}</strong>
              </div>

              <div>
                <span>Full Name</span>
                <strong>{viewingUser.fullName || "N/A"}</strong>
              </div>

              <div>
                <span>Email Address</span>
                <strong>{viewingUser.email || "N/A"}</strong>
              </div>

              <div>
                <span>Role</span>
                <strong>{viewingUser.role || "N/A"}</strong>
              </div>

              <div>
                <span>Account Status</span>
                <strong>
                  {viewingUser.active !== false ? "Active" : "Inactive"}
                </strong>
              </div>

              <div>
                <span>Registration Date</span>
                <strong>
                  {viewingUser.createdAt
                    ? new Date(viewingUser.createdAt).toLocaleString()
                    : "N/A"}
                </strong>
              </div>
            </div>

            <button
              type="button"
              className="admin-details-close-btn"
              onClick={() => setViewingUser(null)}
            >
              Close
            </button>
          </section>
        </div>
      )}
    </main>
  );
}

export default AdminUsers;