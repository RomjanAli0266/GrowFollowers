import { useState } from "react";
import { useNavigate, useLocation } from "react-router-dom";

import {
  ArrowRight,
  Eye,
  EyeOff,
  TrendingUp,
  Users,
  ChartNoAxesCombined,
  ShieldCheck,
} from "lucide-react";

import {
  registerUser,
  loginUser,
  testInvalidToken,
} from "./services/authService";

import "./App.css";

function App() {
  const navigate = useNavigate();
  const location = useLocation();

  const [isLogin, setIsLogin] = useState(true);
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);

  const [formData, setFormData] = useState({
    fullName: "",
    email: "",
    password: "",
  });

  const [message, setMessage] = useState(
    location.state?.message || ""
  );

  const [messageType, setMessageType] = useState(
    location.state?.message ? "success" : ""
  );

  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));

    setMessage("");
    setMessageType("");
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    setIsLoading(true);
    setMessage("");
    setMessageType("");

    try {
      if (isLogin) {
        const userData = await loginUser({
          email: formData.email,
          password: formData.password,
        });

        if (userData.role === "ADMIN") {
          navigate("/admin");
        } else {
          navigate("/dashboard");
        }
      } else {
        const searchParams = new URLSearchParams(location.search);

        const referralCode = (
          searchParams.get("ref") ||
          searchParams.get("referral") ||
          ""
        ).trim().toUpperCase();

        const hasCampaignParams =
          searchParams.has("utm_source") ||
          searchParams.has("utm_medium") ||
          searchParams.has("utm_campaign");

        const acquisitionSource = hasCampaignParams
          ? "CAMPAIGN"
          : "WEBSITE";

        await registerUser({
          fullName: formData.fullName,
          email: formData.email,
          password: formData.password,
          acquisitionSource,
          ...(referralCode ? { referralCode } : {}),
        });

        setIsLogin(true);

        setFormData((previous) => ({
          ...previous,
          fullName: "",
          password: "",
        }));

        setMessage(
          "Account created successfully! Please sign in."
        );

        setMessageType("success");
      }
    } catch (error) {
      console.error("Authentication error:", error);

      const errorMessage =
        error.response?.data?.message ||
        error.response?.data?.error ||
        error.response?.data?.detail ||
        (typeof error.response?.data === "string"
          ? error.response.data
          : null) ||
        (error.response
          ? `Request failed with status ${error.response.status}.`
          : "Unable to connect to the server. Please try again.");

      setMessage(errorMessage);
      setMessageType("error");
    } finally {
      setIsLoading(false);
    }
  };

  const switchMode = () => {
    setIsLogin((previous) => !previous);
    setShowPassword(false);

    setFormData({
      fullName: "",
      email: "",
      password: "",
    });

    setMessage("");
    setMessageType("");
  };

  return (
    <main className="auth-page">
      <section className="auth-visual">
        <div className="brand">
          <div className="brand-icon">
            <ChartNoAxesCombined size={25} />
          </div>
          <span>GrowFollowers</span>
        </div>

        <div className="visual-content">
          <div className="visual-badge">
            <TrendingUp size={15} />
            Your growth starts here
          </div>

          <h1>
            Grow your social presence.
            <span> Track every milestone.</span>
          </h1>

          <p className="visual-description">
            One powerful platform to manage your social accounts,
            understand your audience, and monitor your growth.
          </p>

          <div className="social-preview">
            <div className="social-icon instagram">
              <TrendingUp size={23} />
            </div>

            <div className="social-icon youtube">
              <Users size={23} />
            </div>

            <div className="social-text">
              <strong>All your platforms, one place.</strong>
              <span>Instagram · YouTube</span>
            </div>
          </div>

          <div className="visual-stats">
            <div>
              <Users size={19} />
              <strong>Audience insights</strong>
              <span>Understand your followers</span>
            </div>

            <div>
              <TrendingUp size={19} />
              <strong>Growth analytics</strong>
              <span>Track your progress</span>
            </div>
          </div>
        </div>

        <div className="visual-footer">
          <ShieldCheck size={16} />
          Built for creators and growing businesses
        </div>
      </section>

      <section className="auth-section">
        <div className="auth-card">
          <div className="mobile-brand">
            <div className="brand-icon">
              <ChartNoAxesCombined size={22} />
            </div>
            <span>GrowFollowers</span>
          </div>

          <div className="auth-heading">
            <span className="welcome-label">
              {isLogin ? "WELCOME BACK" : "GET STARTED"}
            </span>

            <h2>
              {isLogin
                ? "Welcome back!"
                : "Create your account"}
            </h2>

            <p>
              {isLogin
                ? "Enter your details to access your dashboard."
                : "Join GrowFollowers and start tracking your growth."}
            </p>
          </div>

          <form onSubmit={handleSubmit}>
            {!isLogin && (
              <div className="form-group">
                <label htmlFor="fullName">Full name</label>

                <input
                  id="fullName"
                  name="fullName"
                  type="text"
                  autoComplete="name"
                  placeholder="Enter your full name"
                  value={formData.fullName}
                  onChange={handleChange}
                  minLength={3}
                  maxLength={100}
                  required
                />
              </div>
            )}

            <div className="form-group">
              <label htmlFor="email">Email address</label>

              <input
                id="email"
                name="email"
                type="email"
                autoComplete="email"
                placeholder="you@example.com"
                value={formData.email}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="password">Password</label>

              <div className="password-wrapper">
                <input
                  id="password"
                  name="password"
                  type={showPassword ? "text" : "password"}
                  autoComplete={
                    isLogin ? "current-password" : "new-password"
                  }
                  placeholder={
                    isLogin
                      ? "Enter your password"
                      : "Create a password"
                  }
                  value={formData.password}
                  onChange={handleChange}
                  minLength={isLogin ? undefined : 8}
                  maxLength={isLogin ? undefined : 100}
                  required
                />

                <button
                  type="button"
                  className="password-toggle"
                  onClick={() =>
                    setShowPassword((previous) => !previous)
                  }
                  aria-label={
                    showPassword ? "Hide password" : "Show password"
                  }
                >
                  {showPassword ? (
                    <EyeOff size={19} />
                  ) : (
                    <Eye size={19} />
                  )}
                </button>
              </div>
            </div>

            {isLogin && (
              <div className="form-options">
                <label className="remember-option">
                  <input type="checkbox" />
                  <span>Remember me</span>
                </label>

                <span className="forgot-password">
                  Forgot password?
                </span>
              </div>
            )}

            {!isLogin && (
              <p className="terms-text">
                By creating an account, you agree to our Terms of
                Service and Privacy Policy.
              </p>
            )}

            <button
              type="submit"
              className="submit-button"
              disabled={isLoading}
            >
              {isLoading
                ? "Please wait..."
                : isLogin
                  ? "Sign in"
                  : "Create account"}

              {!isLoading && <ArrowRight size={19} />}
            </button>

            {message && (
              <div
                className={`form-message ${messageType}`}
                role="status"
                aria-live="polite"
              >
                {message}
              </div>
            )}
          </form>

          <div className="auth-switch">
            {isLogin
              ? "Don't have an account?"
              : "Already have an account?"}

            <button
              type="button"
              onClick={switchMode}
              disabled={isLoading}
            >
              {isLogin ? "Create account" : "Sign in"}
            </button>
          </div>

          <div className="auth-security">
            <ShieldCheck size={16} />
            Secure authentication powered by GrowFollowers
          </div>

          {/* Temporary JWT testing button */}
          <button
            type="button"
            onClick={testInvalidToken}
            style={{ marginTop: "15px" }}
          >
            Test Invalid JWT
          </button>
        </div>
      </section>
    </main>
  );
}

export default App;
