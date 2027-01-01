
import { useCallback, useEffect, useState } from "react";
import {
  Target,
  Plus,
  RefreshCw,
  Trash2,
  Pencil,
  Save,
  X,
} from "lucide-react";
import { useTranslation } from "react-i18next";

import "./Goals.css";
import {
  getGoals,
  createGoal,
  updateGoal,
  deleteGoal,
} from "../services/goalService";
import { getSocialAccounts } from "../services/socialAccountService";
import { logoutUser } from "../services/authService";

const emptyForm = {
  socialAccountId: "",
  title: "",
  targetFollowers: "",
  targetDate: "",
};

function Goals() {
  const { t } = useTranslation();

  const [goals, setGoals] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [editingGoalId, setEditingGoalId] = useState(null);
  const [error, setError] = useState("");
  const [form, setForm] = useState(emptyForm);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const [goalData, accountData] = await Promise.all([
        getGoals(),
        getSocialAccounts(),
      ]);

      setGoals(Array.isArray(goalData) ? goalData : []);

      const accountList = Array.isArray(accountData)
        ? accountData
        : accountData?.content || [];

      setAccounts(
        accountList.filter((account) => account.status === "CONNECTED")
      );
    } catch (err) {
      if ([401, 403].includes(err.response?.status)) {
        logoutUser();
        window.location.href = "/";
        return;
      }

      setError(
        err.response?.data?.message || t("goalsLoadError")
      );
    } finally {
      setLoading(false);
    }
  }, [t]);

  // Initial data loading
  useEffect(() => {
    let active = true;

    const loadInitialData = async () => {
      try {
        const [goalData, accountData] = await Promise.all([
          getGoals(),
          getSocialAccounts(),
        ]);

        if (!active) return;

        setGoals(Array.isArray(goalData) ? goalData : []);

        const accountList = Array.isArray(accountData)
          ? accountData
          : accountData?.content || [];

        setAccounts(
          accountList.filter(
            (account) => account.status === "CONNECTED"
          )
        );

        setError("");
      } catch (err) {
        if (!active) return;

        if ([401, 403].includes(err.response?.status)) {
          logoutUser();
          window.location.href = "/";
          return;
        }

        setError(
          err.response?.data?.message || t("goalsLoadError")
        );
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    loadInitialData();

    return () => {
      active = false;
    };
  }, [t]);

  const handleChange = (event) => {
    setForm((previous) => ({
      ...previous,
      [event.target.name]: event.target.value,
    }));
  };

  const resetForm = () => {
    setForm({ ...emptyForm });
    setEditingGoalId(null);
    setError("");
  };

  const handleEdit = (goal) => {
    setEditingGoalId(goal.id);

    setForm({
      socialAccountId: String(goal.socialAccountId),
      title: goal.title || "",
      targetFollowers: String(goal.targetFollowers ?? ""),
      targetDate: goal.targetDate
        ? String(goal.targetDate).slice(0, 10)
        : "",
    });

    setError("");

    window.scrollTo({
      top: 0,
      behavior: "smooth",
    });
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");

    const goalData = {
      ...form,
      socialAccountId: Number(form.socialAccountId),
      targetFollowers: Number(form.targetFollowers),
    };

    try {
      if (editingGoalId !== null) {
        await updateGoal(editingGoalId, goalData);
      } else {
        await createGoal(goalData);
      }

      resetForm();
      await loadData();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          (editingGoalId !== null
            ? t("goalsUpdateError")
            : t("goalsCreateError"))
      );
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (goalId) => {
    const confirmed = window.confirm(
      t("goalsDeleteConfirmation")
    );

    if (!confirmed) return;

    try {
      await deleteGoal(goalId);

      setGoals((previous) =>
        previous.filter((goal) => goal.id !== goalId)
      );

      if (editingGoalId === goalId) {
        resetForm();
      }
    } catch (err) {
      setError(
        err.response?.data?.message || t("goalsDeleteError")
      );
    }
  };

  const formatNumber = (value) =>
    value == null ? "—" : Number(value).toLocaleString("en-IN");

  const getStatusLabel = (status) => {
    if (status === "ACTIVE") return t("goalsActive");
    if (status === "COMPLETED") return t("goalsCompleted");
    if (status === "PAUSED") return t("goalsPaused");
    return status || "";
  };

  return (
    <main className="goals-main">
      <header className="goals-header">
        <div>
          <h1>{t("goalsTitle")}</h1>
          <p>{t("goalsDescription")}</p>
        </div>

        <button
          type="button"
          className="goals-refresh"
          onClick={loadData}
          disabled={loading}
        >
          <RefreshCw size={17} />
          {t("refresh")}
        </button>
      </header>

      {error && <div className="goals-error">{error}</div>}

      <section className="goals-create-section">
        <div className="goals-section-heading">
          <Target size={21} />
          <h2>
            {editingGoalId !== null
              ? t("goalsEditHeading")
              : t("goalsCreateHeading")}
          </h2>
        </div>

        {accounts.length === 0 ? (
          <p className="goals-empty-message">
            {t("goalsConnectAccountMessage")}
          </p>
        ) : (
          <form className="goals-form" onSubmit={handleSubmit}>
            <div className="goals-form-group">
              <label htmlFor="goal-account">
                {t("goalsSocialAccount")}
              </label>

              <select
                id="goal-account"
                name="socialAccountId"
                value={form.socialAccountId}
                onChange={handleChange}
                required
              >
                <option value="">
                  {t("goalsSelectAccount")}
                </option>

                {accounts.map((account) => (
                  <option key={account.id} value={account.id}>
                    {account.platform} — @{account.username}
                  </option>
                ))}
              </select>
            </div>

            <div className="goals-form-group">
              <label htmlFor="goal-title">
                {t("goalsGoalTitle")}
              </label>

              <input
                id="goal-title"
                name="title"
                type="text"
                maxLength={100}
                placeholder={t("goalsTitlePlaceholder")}
                value={form.title}
                onChange={handleChange}
                required
              />
            </div>

            <div className="goals-form-group">
              <label htmlFor="goal-target">
                {t("goalsTargetFollowers")}
              </label>

              <input
                id="goal-target"
                name="targetFollowers"
                type="number"
                min="1"
                placeholder="1000"
                value={form.targetFollowers}
                onChange={handleChange}
                required
              />
            </div>

            <div className="goals-form-group">
              <label htmlFor="goal-date">
                {t("goalsTargetDate")}
              </label>

              <input
                id="goal-date"
                name="targetDate"
                type="date"
                min={new Date().toLocaleDateString("en-CA")}
                value={form.targetDate}
                onChange={handleChange}
                required
              />
            </div>

            <div className="goals-form-actions">
              <button
                type="submit"
                className="goals-submit"
                disabled={saving}
              >
                {editingGoalId !== null ? (
                  <Save size={18} />
                ) : (
                  <Plus size={18} />
                )}

                {saving
                  ? editingGoalId !== null
                    ? t("goalsUpdating")
                    : t("goalsCreating")
                  : editingGoalId !== null
                    ? t("goalsUpdateButton")
                    : t("goalsCreateButton")}
              </button>

              {editingGoalId !== null && (
                <button
                  type="button"
                  className="goals-cancel"
                  onClick={resetForm}
                  disabled={saving}
                >
                  <X size={17} />
                  {t("goalsCancel")}
                </button>
              )}
            </div>
          </form>
        )}
      </section>

      <section className="goals-list-section">
        <div className="goals-section-heading">
          <Target size={21} />
          <h2>{t("goalsYourGoals")}</h2>
          <span className="goals-count">{goals.length}</span>
        </div>

        {loading ? (
          <p className="goals-empty-message">
            {t("goalsLoading")}
          </p>
        ) : goals.length === 0 ? (
          <div className="goals-empty-state">
            <Target size={34} />
            <h3>{t("goalsNoGoals")}</h3>
            <p>{t("goalsFirstGoalMessage")}</p>
          </div>
        ) : (
          <div className="goals-grid">
            {goals.map((goal) => (
              <article className="goal-card" key={goal.id}>
                <div className="goal-card-top">
                  <div>
                    <h3>{goal.title}</h3>
                    <p>
                      {goal.platform || t("goalsSocialAccount")}
                      {goal.username ? ` · @${goal.username}` : ""}
                    </p>
                  </div>

                  <div className="goal-actions">
                    <button
                      type="button"
                      className="goal-edit"
                      onClick={() => handleEdit(goal)}
                      aria-label={`${t("goalsEdit")} ${goal.title}`}
                      title={t("goalsEdit")}
                    >
                      <Pencil size={17} />
                    </button>

                    <button
                      type="button"
                      className="goal-delete"
                      onClick={() => handleDelete(goal.id)}
                      aria-label={`${t("goalsDelete")} ${goal.title}`}
                      title={t("goalsDelete")}
                    >
                      <Trash2 size={17} />
                    </button>
                  </div>
                </div>

                <div className="goal-progress-numbers">
                  <div>
                    <span>{t("goalsCurrentFollowers")}</span>
                    <strong>
                      {formatNumber(goal.currentFollowers)}
                    </strong>
                  </div>

                  <div>
                    <span>{t("goalsTargetFollowers")}</span>
                    <strong>
                      {formatNumber(goal.targetFollowers)}
                    </strong>
                  </div>
                </div>

                <div className="goal-progress-track">
                  <div
                    className="goal-progress-fill"
                    style={{
                      width: `${Math.min(
                        100,
                        Math.max(
                          0,
                          Number(goal.progressPercentage) || 0
                        )
                      )}%`,
                    }}
                  />
                </div>

                <div className="goal-progress-footer">
                  <strong>
                    {(Number(goal.progressPercentage) || 0).toFixed(1)}%
                  </strong>

                  <span>
                    {goal.remainingFollowers == null
                      ? t("goalsProgressUnavailable")
                      : t("goalsFollowersRemaining", {
                          count: formatNumber(goal.remainingFollowers),
                        })}
                  </span>
                </div>

                <div className="goal-card-footer">
                  <span
                    className={`goal-status ${goal.status?.toLowerCase()}`}
                  >
                    {getStatusLabel(goal.status)}
                  </span>

                  <span>
                    {t("goalsTargetLabel")}: {goal.targetDate}
                  </span>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>
    </main>
  );
}

export default Goals;
