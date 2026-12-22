
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
} from "react-router-dom";

import Login from "./Login";

import Dashboard from "./pages/Dashboard";
import SocialAccounts from "./pages/SocialAccounts";
import Analytics from "./pages/Analytics";
import Audience from "./pages/Audience";
import Settings from "./pages/Settings";

import ProtectedRoute from "./components/ProtectedRoute";
import DashboardLayout from "./layouts/DashboardLayout";
import AdminRoute from "./components/AdminRoute";
import AdminDashboard from "./pages/AdminDashboard";
import AdminUsers from "./pages/AdminUsers";

function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Public route */}
        <Route path="/" element={<Login />} />

        {/* Protected routes with shared sidebar */}
        <Route element={<ProtectedRoute />}>
          <Route element={<DashboardLayout />}>

             <Route element={<AdminRoute />}>
               <Route path="/admin" element={<AdminDashboard />} />
               <Route path="/admin/users" element={<AdminUsers />} />
             </Route>
            <Route path="/dashboard" element={<Dashboard />} />
            <Route path="/audience" element={<Audience />} />
            <Route path="/social-accounts" element={<SocialAccounts />} />
            <Route path="/analytics" element={<Analytics />} />
            <Route path="/settings" element={<Settings />} />

          </Route>
        </Route>

        {/* Unknown routes */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
