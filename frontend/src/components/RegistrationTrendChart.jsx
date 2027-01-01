
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from "recharts";
import { RefreshCw, TrendingUp } from "lucide-react";
import { getRegistrationTrends } from "../services/dashboardService";
import "./RegistrationTrendChart.css";

const formatDate = (date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
};

const RegistrationTrendChart = () => {
  const [period, setPeriod] = useState(30);
  const [trends, setTrends] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchTrends = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const endDate = new Date();
      const startDate = new Date();
      startDate.setDate(startDate.getDate() - (period - 1));

      const data = await getRegistrationTrends(
        formatDate(startDate),
        formatDate(endDate)
      );

      setTrends(Array.isArray(data) ? data : []);
    } catch (err) {
      console.error("Failed to load registration trends:", err);
      setError(
        err.response?.data?.message ||
        "Unable to load registration trends."
      );
    } finally {
      setLoading(false);
    }
  }, [period]);

  useEffect(() => {
    let active = true;

    const loadTrends = async () => {
      try {
        const endDate = new Date();
        const startDate = new Date();
        startDate.setDate(startDate.getDate() - (period - 1));

        const data = await getRegistrationTrends(
          formatDate(startDate),
          formatDate(endDate)
        );

        if (active) {
          setTrends(Array.isArray(data) ? data : []);
          setError("");
        }
      } catch (err) {
        if (!active) return;

        console.error("Failed to load registration trends:", err);
        setError(
          err.response?.data?.message ||
            "Unable to load registration trends."
        );
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    loadTrends();

    return () => {
      active = false;
    };
  }, [period]);

  useEffect(() => {
    const intervalId = window.setInterval(fetchTrends, 60000);
    return () => window.clearInterval(intervalId);
  }, [fetchTrends]);

  const chartData = useMemo(
    () =>
      trends.map((item) => ({
        ...item,
        label: item.date.slice(5),
      })),
    [trends]
  );

  const totalRegistrations = useMemo(
    () => trends.reduce(
      (total, item) => total + Number(item.registrations || 0),
      0
    ),
    [trends]
  );

  const peakRegistrations = useMemo(
    () => trends.reduce(
      (peak, item) => Math.max(peak, Number(item.registrations || 0)),
      0
    ),
    [trends]
  );

  return (
    <section className="registration-trend-section">
      <div className="registration-trend-header">
        <div className="registration-trend-title">
          <div className="registration-trend-heading-icon">
            <TrendingUp size={20} />
          </div>

          <div>
            <h2>User Registration Growth</h2>
            <p>Daily new user registrations</p>
          </div>
        </div>

        <div className="registration-trend-actions">
          <select
            value={period}
            onChange={(event) => setPeriod(Number(event.target.value))}
            aria-label="Registration chart date range"
          >
            <option value={7}>Last 7 days</option>
            <option value={30}>Last 30 days</option>
            <option value={90}>Last 90 days</option>
            <option value={365}>Last 365 days</option>
          </select>

          <button
            type="button"
            className="registration-trend-refresh"
            onClick={fetchTrends}
            disabled={loading}
            aria-label="Refresh registration chart"
            title="Refresh"
          >
            <RefreshCw size={17} className={loading ? "spinning" : ""} />
          </button>
        </div>
      </div>

      <div className="registration-trend-summary">
        <div>
          <span>Total registrations</span>
          <strong>{loading ? "—" : totalRegistrations}</strong>
        </div>

        <div>
          <span>Peak registrations/day</span>
          <strong>{loading ? "—" : peakRegistrations}</strong>
        </div>
      </div>

      <div className="registration-trend-chart">
        {loading ? (
          <div className="registration-trend-message">
            Loading registration data...
          </div>
        ) : error ? (
          <div className="registration-trend-message error">
            {error}
          </div>
        ) : chartData.length === 0 ? (
          <div className="registration-trend-message">
            No registration data available for this period.
          </div>
        ) : (
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart
              data={chartData}
              margin={{ top: 12, right: 18, left: 0, bottom: 8 }}
            >
              <defs>
                <linearGradient
                  id="registrationGrowthGradient"
                  x1="0"
                  y1="0"
                  x2="0"
                  y2="1"
                >
                  <stop
                    offset="0%"
                    stopColor="#38bdf8"
                    stopOpacity={0.35}
                  />
                  <stop
                    offset="95%"
                    stopColor="#38bdf8"
                    stopOpacity={0.02}
                  />
                </linearGradient>
              </defs>

              <CartesianGrid
                stroke="#334155"
                strokeDasharray="4 4"
                vertical={false}
              />

              <XAxis
                dataKey="label"
                stroke="#94a3b8"
                tick={{ fill: "#94a3b8", fontSize: 11 }}
                tickLine={false}
                axisLine={false}
                minTickGap={20}
              />

              <YAxis
                allowDecimals={false}
                domain={[0, (max) => Math.max(1, max)]}
                stroke="#94a3b8"
                tick={{ fill: "#94a3b8", fontSize: 11 }}
                tickLine={false}
                axisLine={false}
                width={35}
              />

              <Tooltip
                contentStyle={{
                  backgroundColor: "#111827",
                  border: "1px solid #334155",
                  borderRadius: "8px",
                  color: "#f8fafc",
                }}
                labelStyle={{ color: "#cbd5e1" }}
                formatter={(value) => [
                  `${value} registrations`,
                  "New users",
                ]}
                labelFormatter={(label) => `Date: ${label}`}
              />

              <Area
                type="monotone"
                dataKey="registrations"
                name="Registrations"
                stroke="#38bdf8"
                strokeWidth={3}
                fill="url(#registrationGrowthGradient)"
                activeDot={{ r: 6, strokeWidth: 0 }}
                dot={{ r: 3, fill: "#38bdf8", strokeWidth: 0 }}
              />
            </AreaChart>
          </ResponsiveContainer>
        )}
      </div>
    </section>
  );
};

export default RegistrationTrendChart;
