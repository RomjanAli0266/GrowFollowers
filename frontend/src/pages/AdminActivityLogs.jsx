
import { useCallback, useEffect, useState } from "react";
import {
  Activity,
  RefreshCw,
  Search,
  ChevronLeft,
  ChevronRight,
  ShieldCheck,
  UserCog,
  UserCheck,
  Clock,
  Filter,
  X,
} from "lucide-react";

import { getAdminActivityLogs } from "../services/adminService";
import "./AdminActivityLogs.css";

const PAGE_SIZE = 20;

const EMPTY_FILTERS = {
  actorEmail: "",
  targetUserEmail: "",
  targetUserId: "",
  actionType: "",
  fromDate: "",
  toDate: "",
};

function AdminActivityLogs() {
  const [logs, setLogs] = useState([]);
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [draftFilters, setDraftFilters] = useState(EMPTY_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState(EMPTY_FILTERS);

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");
  const [filterError, setFilterError] = useState("");

  const fetchLogs = useCallback(async (page, filters, refresh = false) => {
    try {
      setError("");

      if (refresh) {
        setRefreshing(true);
      } else {
        setLoading(true);
      }

      const data = await getAdminActivityLogs(
        page,
        PAGE_SIZE,
        filters
      );

      setLogs(data.content || []);
      setCurrentPage(data.number ?? page);
      setTotalPages(data.totalPages || 0);
      setTotalElements(data.totalElements || 0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load admin activity logs. Please try again."
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    fetchLogs(0, EMPTY_FILTERS);
  }, [fetchLogs]);

  const handleFilterChange = (event) => {
    const { name, value } = event.target;

    setDraftFilters((previous) => ({
      ...previous,
      [name]: value,
    }));

    setFilterError("");
  };

  const handleApplyFilters = (event) => {
    event.preventDefault();

    if (
      draftFilters.fromDate &&
      draftFilters.toDate &&
      draftFilters.fromDate > draftFilters.toDate
    ) {
      setFilterError("Start date cannot be later than end date.");
      return;
    }

    if (
      draftFilters.targetUserId &&
      (!/^\d+$/.test(draftFilters.targetUserId) ||
        Number(draftFilters.targetUserId) <= 0)
    ) {
      setFilterError("Target User ID must be a positive number.");
      return;
    }

    const filters = { ...draftFilters };

    setAppliedFilters(filters);
    setCurrentPage(0);
    setFilterError("");

    fetchLogs(0, filters);
  };

  const handleClearFilters = () => {
    setDraftFilters(EMPTY_FILTERS);
    setAppliedFilters(EMPTY_FILTERS);
    setCurrentPage(0);
    setFilterError("");

    fetchLogs(0, EMPTY_FILTERS);
  };

  const handlePageChange = (newPage) => {
    if (newPage < 0 || newPage >= totalPages) {
      return;
    }

    fetchLogs(newPage, appliedFilters);
  };

  const handleRefresh = () => {
    fetchLogs(currentPage, appliedFilters, true);
  };

  const formatDate = (dateValue) => {
    if (!dateValue) return "—";

    const date = new Date(dateValue);

    if (Number.isNaN(date.getTime())) return "—";

    return date.toLocaleString();
  };

  const getActionDetails = (actionType) => {
    if (actionType === "ROLE_CHANGED") {
      return {
        label: "Role Changed",
        className: "activity-role",
        icon: UserCog,
      };
    }

    if (actionType === "ACCOUNT_STATUS_CHANGED") {
      return {
        label: "Account Status Changed",
        className: "activity-status",
        icon: UserCheck,
      };
    }

    return {
      label: actionType || "Unknown Action",
      className: "activity-default",
      icon: Activity,
    };
  };

  const startRecord =
    totalElements === 0 ? 0 : currentPage * PAGE_SIZE + 1;

  const endRecord = Math.min(
    (currentPage + 1) * PAGE_SIZE,
    totalElements
  );

  const hasAppliedFilters = Object.values(appliedFilters).some(
    (value) => value.trim() !== ""
  );

  return (
    <div className="admin-activity-page">
      <div className="admin-activity-header">
        <div>
          <div className="admin-activity-title">
            <Activity size={27} />
            <h1>Admin Activity Log</h1>
          </div>

          <p>
            Track administrative actions and account management history.
          </p>
        </div>

        <button
          type="button"
          className="activity-refresh-btn"
          onClick={handleRefresh}
          disabled={loading || refreshing}
        >
          <RefreshCw
            size={17}
            className={refreshing ? "activity-spinning" : ""}
          />
          {refreshing ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      <div className="activity-summary-grid">
        <div className="activity-summary-card">
          <div className="activity-summary-icon">
            <ShieldCheck size={21} />
          </div>
          <div>
            <span>Total Activities</span>
            <strong>{totalElements}</strong>
          </div>
        </div>

        <div className="activity-summary-card">
          <div className="activity-summary-icon">
            <Clock size={21} />
          </div>
          <div>
            <span>Current Page</span>
            <strong>
              {totalPages === 0 ? 0 : currentPage + 1} / {totalPages}
            </strong>
          </div>
        </div>
      </div>

      <form className="activity-filter-panel" onSubmit={handleApplyFilters}>
        <div className="activity-filter-heading">
          <div>
            <Filter size={19} />
            <h2>Advanced Filters</h2>
          </div>

          {hasAppliedFilters && (
            <span className="activity-filter-active">
              Filters applied
            </span>
          )}
        </div>

        <div className="activity-filter-grid">
          <div className="activity-filter-field">
            <label htmlFor="actorEmail">Administrator Email</label>
            <input
              id="actorEmail"
              name="actorEmail"
              type="text"
              placeholder="Search administrator email"
              value={draftFilters.actorEmail}
              onChange={handleFilterChange}
            />
          </div>

          <div className="activity-filter-field">
            <label htmlFor="targetUserEmail">Target User Email</label>
            <input
              id="targetUserEmail"
              name="targetUserEmail"
              type="text"
              placeholder="Search target user email"
              value={draftFilters.targetUserEmail}
              onChange={handleFilterChange}
            />
          </div>

          <div className="activity-filter-field">
            <label htmlFor="targetUserId">Target User ID</label>
            <input
              id="targetUserId"
              name="targetUserId"
              type="number"
              min="1"
              placeholder="Enter user ID"
              value={draftFilters.targetUserId}
              onChange={handleFilterChange}
            />
          </div>

          <div className="activity-filter-field">
            <label htmlFor="actionType">Action Type</label>
            <select
              id="actionType"
              name="actionType"
              value={draftFilters.actionType}
              onChange={handleFilterChange}
            >
              <option value="">All Actions</option>
              <option value="ROLE_CHANGED">Role Changed</option>
              <option value="ACCOUNT_STATUS_CHANGED">
                Account Status Changed
              </option>
            </select>
          </div>

          <div className="activity-filter-field">
            <label htmlFor="fromDate">From Date</label>
            <input
              id="fromDate"
              name="fromDate"
              type="date"
              value={draftFilters.fromDate}
              max={draftFilters.toDate || undefined}
              onChange={handleFilterChange}
            />
          </div>

          <div className="activity-filter-field">
            <label htmlFor="toDate">To Date</label>
            <input
              id="toDate"
              name="toDate"
              type="date"
              value={draftFilters.toDate}
              min={draftFilters.fromDate || undefined}
              onChange={handleFilterChange}
            />
          </div>
        </div>

        {filterError && (
          <div className="activity-error">
            {filterError}
          </div>
        )}

        <div className="activity-filter-actions">
          <button
            type="submit"
            className="activity-apply-btn"
            disabled={loading}
          >
            <Search size={16} />
            Apply Filters
          </button>

          <button
            type="button"
            className="activity-clear-btn"
            onClick={handleClearFilters}
            disabled={loading && !hasAppliedFilters}
          >
            <X size={16} />
            Clear Filters
          </button>
        </div>
      </form>

      {error && (
        <div className="activity-error">
          <span>{error}</span>
          <button
            type="button"
            onClick={() => fetchLogs(currentPage, appliedFilters)}
          >
            Retry
          </button>
        </div>
      )}

      <div className="activity-table-container">
        <table className="activity-table">
          <thead>
            <tr>
              <th>Action</th>
              <th>Performed By</th>
              <th>Target User</th>
              <th>Old Value</th>
              <th>New Value</th>
              <th>Date &amp; Time</th>
            </tr>
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td colSpan="6" className="activity-empty">
                  Loading activity logs...
                </td>
              </tr>
            ) : logs.length === 0 ? (
              <tr>
                <td colSpan="6" className="activity-empty">
                  {hasAppliedFilters
                    ? "No activities match the applied filters."
                    : "No admin activities recorded yet."}
                </td>
              </tr>
            ) : (
              logs.map((log) => {
                const action = getActionDetails(log.actionType);
                const ActionIcon = action.icon;

                return (
                  <tr key={log.id}>
                    <td>
                      <span
                        className={`activity-action-badge ${action.className}`}
                      >
                        <ActionIcon size={15} />
                        {action.label}
                      </span>
                    </td>

                    <td>
                      <span className="activity-email">
                        {log.actorEmail}
                      </span>
                    </td>

                    <td>
                      <div className="activity-target">
                        <strong>{log.targetUserEmail}</strong>
                        <span>User ID: {log.targetUserId}</span>
                      </div>
                    </td>

                    <td>
                      <span className="activity-value">
                        {log.oldValue || "—"}
                      </span>
                    </td>

                    <td>
                      <span className="activity-value activity-new-value">
                        {log.newValue || "—"}
                      </span>
                    </td>

                    <td>
                      <span className="activity-date">
                        {formatDate(log.createdAt)}
                      </span>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>

      <div className="activity-pagination">
        <span>
          Showing {startRecord} - {endRecord} of {totalElements} activities
        </span>

        <div className="activity-pagination-controls">
          <button
            type="button"
            onClick={() => handlePageChange(currentPage - 1)}
            disabled={loading || currentPage === 0 || totalPages === 0}
          >
            <ChevronLeft size={17} />
            Previous
          </button>

          <span>
            Page {totalPages === 0 ? 0 : currentPage + 1} of {totalPages}
          </span>

          <button
            type="button"
            onClick={() => handlePageChange(currentPage + 1)}
            disabled={
              loading ||
              totalPages === 0 ||
              currentPage >= totalPages - 1
            }
          >
            Next
            <ChevronRight size={17} />
          </button>
        </div>
      </div>
    </div>
  );
}

export default AdminActivityLogs;
