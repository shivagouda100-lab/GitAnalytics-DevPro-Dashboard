import { useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";

import { login } from "@/api/auth.api";
import { useAuth } from "@/context/AuthContext";

function LoginPage() {
  const [form, setForm] = useState({ email: "", password: "" });
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const location = useLocation();
  const { isAuthenticated, isReady, setSession } = useAuth();

  const mutation = useMutation({
    mutationFn: login,
    onSuccess: (data) => {
      setSession(data);
      const redirectTo = location.state?.from?.pathname || "/app/dashboard";
      navigate(redirectTo, { replace: true });
    },
    onError: (err) => {
      setError(err?.response?.data?.message || "Login failed");
    },
  });

  if (isReady && isAuthenticated) {
    return <Navigate to="/app/dashboard" replace />;
  }

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <p className="eyebrow">GitPulse 360</p>
        <h1 className="auth-title">Welcome back</h1>
        <p className="auth-subtitle">Track delivery speed, quality, and bottlenecks in one place.</p>

        <form
          className="space-y-4 mt-6"
          onSubmit={(event) => {
            event.preventDefault();
            setError("");
            mutation.mutate(form);
          }}
        >
          <label className="field-label" htmlFor="email">Email</label>
          <input
            id="email"
            type="email"
            className="field-input"
            value={form.email}
            onChange={(event) => setForm((prev) => ({ ...prev, email: event.target.value }))}
            required
          />

          <label className="field-label" htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            className="field-input"
            value={form.password}
            onChange={(event) => setForm((prev) => ({ ...prev, password: event.target.value }))}
            required
          />

          {error && <p className="text-sm text-rose-300">{error}</p>}

          <button type="submit" className="btn-primary w-full" disabled={mutation.isPending}>
            {mutation.isPending ? "Signing in..." : "Login"}
          </button>
        </form>

        <p className="text-sm text-[var(--text-muted)] mt-6">
          New here? <Link to="/signup" className="text-[var(--accent-main)]">Create account</Link>
        </p>
      </div>
    </div>
  );
}

export default LoginPage;
