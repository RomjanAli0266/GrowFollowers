
import { lazy, Suspense } from "react";

import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
} from "react-router-dom";

import Login from "./Login";

import ProtectedRoute from "./components/ProtectedRoute";
import DashboardLayout from "./layouts/DashboardLayout";
import AdminRoute from "./components/AdminRoute";

// Lazy-loaded pages
const Dashboard = lazy(() => import("./pages/Dashboard"));
const SocialAccounts = lazy(() => import("./pages/SocialAccounts"));
const Analytics = lazy(() => import("./pages/Analytics"));
const Audience = lazy(() => import("./pages/Audience"));
const Settings = lazy(() => import("./pages/Settings"));

const AdminDashboard = lazy(() => import("./pages/AdminDashboard"));
const AdminUsers = lazy(() => import("./pages/AdminUsers"));
const AdminActivityLogs = lazy(
  () => import("./pages/AdminActivityLogs")
);

const Goals = lazy(() => import("./pages/Goals"));
const Notifications = lazy(() => import("./pages/Notifications"));

function App() {
  return (
    <BrowserRouter>
      <Suspense
        fallback={
          <div className="page-loading" role="status">
            Loading page...
          </div>
        }
      >
        <Routes>
          {/* Public route */}
          <Route path="/" element={<Login />} />

          {/* Protected routes */}
          <Route element={<ProtectedRoute />}>
            <Route element={<DashboardLayout />}>
              {/* Admin-only routes */}
              <Route element={<AdminRoute />}>
                <Route
                  path="/admin"
                  element={<AdminDashboard />}
                />
                <Route
                  path="/admin/users"
                  element={<AdminUsers />}
                />
                <Route
                  path="/admin/activity-logs"
                  element={<AdminActivityLogs />}
                />
              </Route>

              {/* User routes */}
              <Route
                path="/dashboard"
                element={<Dashboard />}
              />
              <Route
                path="/audience"
                element={<Audience />}
              />
              <Route
                path="/social-accounts"
                element={<SocialAccounts />}
              />
              <Route
                path="/analytics"
                element={<Analytics />}
              />
              <Route
                path="/goals"
                element={<Goals />}
              />
              <Route
                path="/notifications"
                element={<Notifications />}
              />
              <Route
                path="/settings"
                element={<Settings />}
              />
            </Route>
          </Route>

          {/* Unknown routes */}
          <Route
            path="*"
            element={<Navigate to="/" replace />}
          />
        </Routes>
      </Suspense>
    </BrowserRouter>
  );
}

export default App;
