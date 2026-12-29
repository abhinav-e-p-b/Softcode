import { Eye, EyeOff } from "lucide-react";
import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useNavigate } from "react-router";
import { Badge, Button, Card, Input } from "../components/ui";
import { useAuth } from "../hooks/useAuth";
import { useToast } from "../hooks/useToast";
import { USE_MOCK_API } from "../lib/api";
import { AuthApiError } from "../services/authService";

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export default function LoginPage() {
  const navigate = useNavigate();
  const { login } = useAuth();
  const { showToast } = useToast();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [errors, setErrors] = useState<{ email?: string; password?: string; form?: string }>({});
  const [submitting, setSubmitting] = useState(false);

  const validate = () => {
    const next: { email?: string; password?: string } = {};
    if (!email.trim()) next.email = "Enter your email address.";
    else if (!EMAIL_RE.test(email.trim())) next.email = "Enter a valid email address.";
    if (!password) next.password = "Enter your password.";
    return next;
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const fieldErrors = validate();
    if (Object.keys(fieldErrors).length > 0) {
      setErrors(fieldErrors);
      return;
    }

    setErrors({});
    setSubmitting(true);
    try {
      const user = await login({ email, password });
      showToast(`Welcome back, ${user.name}!`, "success");
      navigate(user.role === "ADMIN" ? "/admin" : "/dashboard");
    } catch (err) {
      if (err instanceof AuthApiError) {
        setErrors({ form: err.payload.message });
      } else {
        setErrors({ form: "Something went wrong. Please try again." });
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-md flex-col gap-5 py-6">
      <div className="text-center">
        <h1 className="font-pixel text-4xl font-bold text-fg">Log in</h1>
        <p className="mt-2 text-sm text-muted">
          Continue your Spring Boot challenges and review your evidence reports.
        </p>
      </div>

      <Card>
        <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-4">
          {errors.form && (
            <div
              role="alert"
              className="rounded-[3px] border-2 border-danger bg-danger/15 px-3 py-2 text-sm font-semibold text-fg"
            >
              {errors.form}
            </div>
          )}

          <Input
            label="Email"
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            error={errors.email}
            required
          />

          <div className="relative">
            <Input
              label="Password"
              type={showPassword ? "text" : "password"}
              autoComplete="current-password"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              error={errors.password}
              className="pr-10"
              required
            />
            <button
              type="button"
              onClick={() => setShowPassword((prev) => !prev)}
              aria-label={showPassword ? "Hide password" : "Show password"}
              className="absolute right-2.5 top-[34px] rounded-[2px] p-1 text-muted hover:text-fg cursor-pointer"
            >
              {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>

          <Button type="submit" fullWidth disabled={submitting}>
            {submitting ? "Logging in..." : "Log in"}
          </Button>

          <p className="text-center text-sm text-muted">
            New to SoftCode?{" "}
            <Link to="/register" className="font-bold text-secondary hover:underline">
              Create an account
            </Link>
          </p>
        </form>
      </Card>

      {USE_MOCK_API && (
        <div className="pixel-card bg-surface-alt/70 px-4 py-3 text-xs text-muted">
          <div className="mb-1.5 flex items-center gap-2">
            <Badge tone="practice">Mock data</Badge>
            <span className="font-bold text-fg">
              Demo account (Phase 1 preview)
            </span>
          </div>
          <p className="font-mono">demo@softcode.dev / example-pass-123</p>
        </div>
      )}
    </div>
  );
}