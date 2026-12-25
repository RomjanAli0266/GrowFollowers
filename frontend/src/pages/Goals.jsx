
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
        err.response?.data?.message || "Unable to load growth goals."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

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
            ? "Unable to update the growth goal."
            : "Unable to create the growth goal.")
      );
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (goalId) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this goal?"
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
        err.response?.data?.message || "Unable to delete the goal."
      );
    }
  };

  const formatNumber = (value) =>
    value == null ? "—" : Number(value).toLocaleString("en-IN");

  return (
    <main className="goals-main">
      <header className="goals-header">
        <div>
          <h1>Growth Goals</h1>
          <p>Set follower targets and track your social media growth.</p>
        </div>

        <button
          type="button"
          className="goals-refresh"
          onClick={loadData}
          disabled={loading}
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </header>

      {error && <div className="goals-error">{error}</div>}

      <section className="goals-create-section">
        <div className="goals-section-heading">
          <Target size={21} />
          <h2>
            {editingGoalId !== null
              ? "Edit Growth Goal"
              : "Create a Growth Goal"}
          </h2>
        </div>

        {accounts.length === 0 ? (
          <p className="goals-empty-message">
            Connect a social media account before creating a growth goal.
          </p>
        ) : (
          <form className="goals-form" onSubmit={handleSubmit}>
            <div className="goals-form-group">
              <label htmlFor="goal-account">Social Account</label>
              <select
                id="goal-account"
                name="socialAccountId"
                value={form.socialAccountId}
                onChange={handleChange}
                required
              >
                <option value="">Select an account</option>
                {accounts.map((account) => (
                  <option key={account.id} value={account.id}>
                    {account.platform} — @{account.username}
                  </option>
                ))}
              </select>
            </div>

            <div className="goals-form-group">
              <label htmlFor="goal-title">Goal Title</label>
              <input
                id="goal-title"
                name="title"
                type="text"
                maxLength={100}
                placeholder="Example: Reach 1,000 followers"
                value={form.title}
                onChange={handleChange}
                required
              />
            </div>

            <div className="goals-form-group">
              <label htmlFor="goal-target">Target Followers</label>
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
              <label htmlFor="goal-date">Target Date</label>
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
                    ? "Updating..."
                    : "Creating..."
                  : editingGoalId !== null
                    ? "Update Goal"
                    : "Create Goal"}
              </button>

              {editingGoalId !== null && (
                <button
                  type="button"
                  className="goals-cancel"
                  onClick={resetForm}
                  disabled={saving}
                >
                  <X size={17} />
                  Cancel
                </button>
              )}
            </div>
          </form>
        )}
      </section>

      <section className="goals-list-section">
        <div className="goals-section-heading">
          <Target size={21} />
          <h2>Your Growth Goals</h2>
          <span className="goals-count">{goals.length}</span>
        </div>

        {loading ? (
          <p className="goals-empty-message">Loading your goals...</p>
        ) : goals.length === 0 ? (
          <div className="goals-empty-state">
            <Target size={34} />
            <h3>No growth goals yet</h3>
            <p>Create your first goal and start tracking your progress.</p>
          </div>
        ) : (
          <div className="goals-grid">
            {goals.map((goal) => (
              <article className="goal-card" key={goal.id}>
                <div className="goal-card-top">
                  <div>
                    <h3>{goal.title}</h3>
                    <p>
                      {goal.platform || "Social account"}
                      {goal.username ? ` · @${goal.username}` : ""}
                    </p>
                  </div>

                  <div className="goal-actions">
                    <button
                      type="button"
                      className="goal-edit"
                      onClick={() => handleEdit(goal)}
                      aria-label={`Edit ${goal.title}`}
                      title="Edit goal"
                    >
                      <Pencil size={17} />
                    </button>

                    <button
                      type="button"
                      className="goal-delete"
                      onClick={() => handleDelete(goal.id)}
                      aria-label={`Delete ${goal.title}`}
                      title="Delete goal"
                    >
                      <Trash2 size={17} />
                    </button>
                  </div>
                </div>

                <div className="goal-progress-numbers">
                  <div>
                    <span>Current followers</span>
                    <strong>{formatNumber(goal.currentFollowers)}</strong>
                  </div>

                  <div>
                    <span>Target followers</span>
                    <strong>{formatNumber(goal.targetFollowers)}</strong>
                  </div>
                </div>

                <div className="goal-progress-track">
                  <div
                    className="goal-progress-fill"
                    style={{
                      width: `${Math.min(
                        100,
                        Math.max(0, Number(goal.progressPercentage) || 0)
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
                      ? "Progress unavailable"
                      : `${formatNumber(goal.remainingFollowers)} followers to go`}
                  </span>
                </div>

                <div className="goal-card-footer">
                  <span className={`goal-status ${goal.status?.toLowerCase()}`}>
                    {goal.status}
                  </span>

                  <span>Target: {goal.targetDate}</span>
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
