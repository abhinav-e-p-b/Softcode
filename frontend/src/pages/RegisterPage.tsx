import { Eye, EyeOff } from "lucide-react";
import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useNavigate } from "react-router";
import { Button, Card, Input } from "../components/ui";
import { useAuth } from "../hooks/useAuth";
import { useToast } from "../hooks/useToast";
import { AuthApiError } from "../services/authService";

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

interface RegisterErrors {
  name?: string;
  email?: string;
  password?: string;
  confirmPassword?: string;
  form?: string;
}

export default function RegisterPage() {
  const navigate = useNavigate();
  const { register } = useAuth();
  const { showToast } = useToast();

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [errors, setErrors] = useState<RegisterErrors>({});
  const [submitting, setSubmitting] = useState(false);

  const validate = (): RegisterErrors => {
    const next: RegisterErrors = {};
    const trimmedName = name.trim();
    const trimmedEmail = email.trim();

    if (!trimmedName) next.name = "Enter your full name.";
    else if (trimmedName.length > 100) next.name = "Name must be 100 characters or fewer.";

    if (!trimmedEmail) next.email = "Enter your email address.";
    else if (trimmedEmail.length > 254 || !EMAIL_RE.test(trimmedEmail)) {
      next.email = "Enter a valid email address.";
    }

    if (!password) next.password = "Create a password.";
    else if (password.length < 8) next.password = "Password must be at least 8 characters.";
    else if (password.length > 72) next.password = "Password must be 72 characters or fewer.";

    if (!confirmPassword) next.confirmPassword = "Confirm your password.";
    else if (confirmPassword !== password) next.confirmPassword = "Passwords do not match.";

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
      const user = await register({ name, email, password });
      showToast(`Account created! Welcome, ${user.name}.`, "success");
      navigate("/dashboard");
    } catch (err) {
      if (err instanceof AuthApiError) {
        const next: RegisterErrors = { form: err.payload.message };
        err.payload.fields?.forEach((f) => {
          if (f.field === "name" || f.field === "email" || f.field === "password") {
            next[f.field] = f.message;
          }
        });
        setErrors(next);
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
        <h1 className="font-pixel text-4xl font-bold text-fg">Create account</h1>
        <p className="mt-2 text-sm text-muted">
          Sign up as a candidate to submit Spring Boot projects and view reports.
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
            label="Full name"
            type="text"
            autoComplete="name"
            placeholder="Your name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            error={errors.name}
            required
          />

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
              autoComplete="new-password"
              placeholder="At least 8 characters"
              helperText="8 to 72 characters."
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

          <Input
            label="Confirm password"
            type={showPassword ? "text" : "password"}
            autoComplete="new-password"
            placeholder="Re-enter your password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            error={errors.confirmPassword}
            required
          />

          <p className="text-xs text-muted">
            New accounts are created as candidate accounts. Admin access is
            managed by the team.
          </p>

          <Button type="submit" fullWidth disabled={submitting}>
            {submitting ? "Creating account..." : "Sign up"}
          </Button>

          <p className="text-center text-sm text-muted">
            Already have an account?{" "}
            <Link to="/login" className="font-bold text-secondary hover:underline">
              Log in
            </Link>
          </p>
        </form>
      </Card>
    </div>
  );
}