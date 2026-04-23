import { useState } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";

import { signup } from "@/api/auth.api";
import { useAuth } from "@/context/AuthContext";

function SignupPage() {
  const [form, setForm] = useState({ fullName: "", email: "", password: "", role: "DEVELOPER" });
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const { isAuthenticated, isReady, setSession } = useAuth();

  const mutation = useMutation({
    mutationFn: signup,
    onSuccess: (data) => {
      setSession(data);
      navigate("/app/dashboard", { replace: true });
    },
    onError: (err) => {
      setError(err?.response?.data?.message || "Signup failed");
    },
  });

  if (isReady && isAuthenticated) {
    return <Navigate to="/app/dashboard" replace />;
  }

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <p className="eyebrow">GitPulse 360</p>
        <h1 className="auth-title">Create your workspace</h1>
        <p className="auth-subtitle">Sign up as a developer or manager and connect GitHub.</p>

        <form
          className="space-y-4 mt-6"
          onSubmit={(event) => {
            event.preventDefault();
            setError("");
            mutation.mutate(form);
          }}
        >
          <label className="field-label" htmlFor="fullName">Full name</label>
          <input
            id="fullName"
            className="field-input"
            value={form.fullName}
            onChange={(event) => setForm((prev) => ({ ...prev, fullName: event.target.value }))}
            required
          />

          <label className="field-label" htmlFor="email">Email</label>
          <input
            id="email"
            type="email"
            className="field-input"
            value={form.email}
            onChange={(event) => setForm((prev) => ({ ...prev, email: event.target.value }))}
            required
          />

          <label className="field-label" htmlFor="role">Role</label>
          <select
            id="role"
            className="field-input"
            value={form.role}
            onChange={(event) => setForm((prev) => ({ ...prev, role: event.target.value }))}
          >
            <option value="DEVELOPER">Developer</option>
            <option value="MANAGER">Manager</option>
          </select>

          <label className="field-label" htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            className="field-input"
            minLength={8}
            value={form.password}
            onChange={(event) => setForm((prev) => ({ ...prev, password: event.target.value }))}
            required
          />

          {error && <p className="text-sm text-rose-300">{error}</p>}

          <button type="submit" className="btn-primary w-full" disabled={mutation.isPending}>
            {mutation.isPending ? "Creating..." : "Sign up"}
          </button>
        </form>

        <p className="text-sm text-[var(--text-muted)] mt-6">
          Already have an account? <Link to="/login" className="text-[var(--accent-main)]">Login</Link>
        </p>
      </div>
    </div>
  );
}

export default SignupPage;
