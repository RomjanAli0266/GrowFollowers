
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
import { useTranslation } from "react-i18next";

import { getAdminActivityLogs } from "../services/adminService";
import "./AdminActivityLogs.css";

const PAGE_SIZE = 10;

const EMPTY_FILTERS = {
  actorEmail: "",
  targetUserEmail: "",
  targetUserId: "",
  actionType: "",
  fromDate: "",
  toDate: "",
};

function AdminActivityLogs() {
  const { t, i18n } = useTranslation();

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

  const fetchLogs = useCallback(
    async (page, filters) => {
      try {
        const data = await getAdminActivityLogs(
          page,
          PAGE_SIZE,
          filters
        );

        setLogs(data.content || []);
        setCurrentPage(data.number ?? page);
        setTotalPages(data.totalPages || 0);
        setTotalElements(data.totalElements || 0);
        setError("");
      } catch (err) {
        setError(
          err.response?.data?.message ||
            t("activityLoadError")
        );
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [t]
  );

  useEffect(() => {
    let active = true;

    getAdminActivityLogs(0, PAGE_SIZE, EMPTY_FILTERS)
      .then((data) => {
        if (!active) return;

        setLogs(data.content || []);
        setCurrentPage(data.number ?? 0);
        setTotalPages(data.totalPages || 0);
        setTotalElements(data.totalElements || 0);
        setError("");
      })
      .catch((err) => {
        if (!active) return;

        setError(
          err.response?.data?.message ||
            t("activityLoadError")
        );
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [t]);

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
      setFilterError(t("activityDateValidation"));
      return;
    }

    if (
      draftFilters.targetUserId &&
      (!/^\d+$/.test(draftFilters.targetUserId) ||
        Number(draftFilters.targetUserId) <= 0)
    ) {
      setFilterError(t("activityUserIdValidation"));
      return;
    }

    const filters = { ...draftFilters };

    setAppliedFilters(filters);
    setCurrentPage(0);
    setFilterError("");
    setError("");
    setLoading(true);

    fetchLogs(0, filters);
  };

  const handleClearFilters = () => {
    setDraftFilters(EMPTY_FILTERS);
    setAppliedFilters(EMPTY_FILTERS);
    setCurrentPage(0);
    setFilterError("");
    setError("");
    setLoading(true);

    fetchLogs(0, EMPTY_FILTERS);
  };

  const handlePageChange = (newPage) => {
    if (newPage < 0 || newPage >= totalPages) {
      return;
    }

    setLoading(true);
    setError("");

    fetchLogs(newPage, appliedFilters);
  };

  const handleRefresh = () => {
    setRefreshing(true);
    setError("");

    fetchLogs(currentPage, appliedFilters);
  };

  const formatDate = (dateValue) => {
    if (!dateValue) return "—";

    const date = new Date(dateValue);

    if (Number.isNaN(date.getTime())) return "—";

    return date.toLocaleString(i18n.language || "en");
  };

  const getActionDetails = (actionType) => {
    if (actionType === "ROLE_CHANGED") {
      return {
        label: t("activityRoleChanged"),
        className: "activity-role",
        icon: UserCog,
      };
    }

    if (actionType === "ACCOUNT_STATUS_CHANGED") {
      return {
        label: t("activityAccountStatusChanged"),
        className: "activity-status",
        icon: UserCheck,
      };
    }

    return {
      label: actionType || t("activityUnknownAction"),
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
            <h1>{t("activityPageTitle")}</h1>
          </div>

          <p>{t("activityPageDescription")}</p>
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
          {refreshing ? t("activityRefreshing") : t("refresh")}
        </button>
      </div>

      <div className="activity-summary-grid">
        <div className="activity-summary-card">
          <div className="activity-summary-icon">
            <ShieldCheck size={21} />
          </div>
          <div>
            <span>{t("activityTotalActivities")}</span>
            <strong>{totalElements}</strong>
          </div>
        </div>

        <div className="activity-summary-card">
          <div className="activity-summary-icon">
            <Clock size={21} />
          </div>
          <div>
            <span>{t("activityCurrentPage")}</span>
            <strong>
              {totalPages === 0 ? 0 : currentPage + 1} / {totalPages}
            </strong>
          </div>
        </div>
      </div>

      <form
        className="activity-filter-panel"
        onSubmit={handleApplyFilters}
      >
        <div className="activity-filter-heading">
          <div>
            <Filter size={19} />
            <h2>{t("activityAdvancedFilters")}</h2>
          </div>

          {hasAppliedFilters && (
            <span className="activity-filter-active">
              {t("activityFiltersApplied")}
            </span>
          )}
        </div>

        <div className="activity-filter-grid">
          <div className="activity-filter-field">
            <label htmlFor="actorEmail">
              {t("activityAdministratorEmail")}
            </label>
            <input
              id="actorEmail"
              name="actorEmail"
              type="text"
              placeholder={t("activitySearchAdministrator")}
              value={draftFilters.actorEmail}
              onChange={handleFilterChange}
            />
          </div>

          <div className="activity-filter-field">
            <label htmlFor="targetUserEmail">
              {t("activityTargetUserEmail")}
            </label>
            <input
              id="targetUserEmail"
              name="targetUserEmail"
              type="text"
              placeholder={t("activitySearchTargetEmail")}
              value={draftFilters.targetUserEmail}
              onChange={handleFilterChange}
            />
          </div>

          <div className="activity-filter-field">
            <label htmlFor="targetUserId">
              {t("activityTargetUserId")}
            </label>
            <input
              id="targetUserId"
              name="targetUserId"
              type="number"
              min="1"
              placeholder={t("activityEnterUserId")}
              value={draftFilters.targetUserId}
              onChange={handleFilterChange}
            />
          </div>

          <div className="activity-filter-field">
            <label htmlFor="actionType">
              {t("activityActionType")}
            </label>
            <select
              id="actionType"
              name="actionType"
              value={draftFilters.actionType}
              onChange={handleFilterChange}
            >
              <option value="">{t("activityAllActions")}</option>
              <option value="ROLE_CHANGED">
                {t("activityRoleChanged")}
              </option>
              <option value="ACCOUNT_STATUS_CHANGED">
                {t("activityAccountStatusChanged")}
              </option>
            </select>
          </div>

          <div className="activity-filter-field">
            <label htmlFor="fromDate">
              {t("activityFromDate")}
            </label>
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
            <label htmlFor="toDate">
              {t("activityToDate")}
            </label>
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
          <div className="activity-error">{filterError}</div>
        )}

        <div className="activity-filter-actions">
          <button
            type="submit"
            className="activity-apply-btn"
            disabled={loading}
          >
            <Search size={16} />
            {t("activityApplyFilters")}
          </button>

          <button
            type="button"
            className="activity-clear-btn"
            onClick={handleClearFilters}
            disabled={loading && !hasAppliedFilters}
          >
            <X size={16} />
            {t("activityClearFilters")}
          </button>
        </div>
      </form>

      {error && (
        <div className="activity-error">
          <span>{error}</span>
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              setError("");
              fetchLogs(currentPage, appliedFilters);
            }}
          >
            {t("activityRetry")}
          </button>
        </div>
      )}

      <div className="activity-table-container">
        <table className="activity-table">
          <thead>
            <tr>
              <th>{t("activityAction")}</th>
              <th>{t("activityPerformedBy")}</th>
              <th>{t("activityTargetUser")}</th>
              <th>{t("activityOldValue")}</th>
              <th>{t("activityNewValue")}</th>
              <th>{t("activityDateTime")}</th>
            </tr>
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td colSpan="6" className="activity-empty">
                  {t("activityLoading")}
                </td>
              </tr>
            ) : logs.length === 0 ? (
              <tr>
                <td colSpan="6" className="activity-empty">
                  {hasAppliedFilters
                    ? t("activityNoFilteredResults")
                    : t("activityNoRecords")}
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
                        <span>
                          {t("activityUserId")}: {log.targetUserId}
                        </span>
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
          {t("activityShowingRecords", {
            start: startRecord,
            end: endRecord,
            total: totalElements,
          })}
        </span>

        <div className="activity-pagination-controls">
          <button
            type="button"
            onClick={() => handlePageChange(currentPage - 1)}
            disabled={loading || currentPage === 0 || totalPages === 0}
          >
            <ChevronLeft size={17} />
            {t("previous")}
          </button>

          <span>
            {t("activityPageOf", {
              current: totalPages === 0 ? 0 : currentPage + 1,
              total: totalPages,
            })}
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
            {t("next")}
            <ChevronRight size={17} />
          </button>
        </div>
      </div>
    </div>
  );
}

export default AdminActivityLogs;
