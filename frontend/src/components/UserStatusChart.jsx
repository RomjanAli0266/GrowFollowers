
import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Tooltip,
  Legend,
} from "recharts";
import { Users, UserCheck } from "lucide-react";
import "./UserStatusChart.css";

function UserStatusChart({ activeUsers = 0, inactiveUsers = 0 }) {
  const active = Number(activeUsers) || 0;
  const inactive = Number(inactiveUsers) || 0;
  const total = active + inactive;

  const data = [
    { name: "Active Users", value: active, color: "#22c55e" },
    { name: "Inactive Users", value: inactive, color: "#f97316" },
  ];

  const activePercentage =
    total > 0 ? ((active / total) * 100).toFixed(1) : "0.0";

  const inactivePercentage =
    total > 0 ? ((inactive / total) * 100).toFixed(1) : "0.0";

  return (
    <section className="user-status-chart-section">
      <div className="user-status-chart-heading">
        <div className="user-status-chart-icon">
          <UserCheck size={21} />
        </div>

        <div>
          <h2>Account Status Overview</h2>
          <p>Active and inactive account distribution.</p>
        </div>
      </div>

      <div className="user-status-chart-content">
        <div className="user-status-pie">
          {total === 0 ? (
            <div className="user-status-empty">
              <Users size={28} />
              <span>No user accounts available.</span>
            </div>
          ) : (
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={data}
                  dataKey="value"
                  nameKey="name"
                  cx="50%"
                  cy="50%"
                  innerRadius="58%"
                  outerRadius="82%"
                  paddingAngle={3}
                  stroke="none"
                >
                  {data.map((entry) => (
                    <Cell key={entry.name} fill={entry.color} />
                  ))}
                </Pie>

                <Tooltip
                  contentStyle={{
                    backgroundColor: "#111827",
                    border: "1px solid #334155",
                    borderRadius: "8px",
                    color: "#f8fafc",
                  }}
                  formatter={(value) => [
                    `${value} users`,
                    "Accounts",
                  ]}
                />

                <Legend
                  verticalAlign="bottom"
                  iconType="circle"
                  wrapperStyle={{
                    color: "#cbd5e1",
                    fontSize: "12px",
                  }}
                />
              </PieChart>
            </ResponsiveContainer>
          )}

          {total > 0 && (
            <div className="user-status-pie-center">
              <strong>{total}</strong>
              <span>Total Users</span>
            </div>
          )}
        </div>

        <div className="user-status-breakdown">
          <article className="user-status-item active">
            <span className="user-status-dot" />
            <div>
              <span>Active Users</span>
              <strong>{active.toLocaleString("en-IN")}</strong>
              <small>{activePercentage}% of all accounts</small>
            </div>
          </article>

          <article className="user-status-item inactive">
            <span className="user-status-dot" />
            <div>
              <span>Inactive Users</span>
              <strong>{inactive.toLocaleString("en-IN")}</strong>
              <small>{inactivePercentage}% of all accounts</small>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}

export default UserStatusChart;
