import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { authService } from "../../services/authService";
import { API_BASE } from "../../services/api";
import { Button } from "../../components/common/Button";
import { Input } from "../../components/common/Input";
import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { Alert } from "../../components/common/EmptyState";
import { Mail, Lock, User, ArrowRight } from "lucide-react";

export default function LoginPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ emailOrUsername: "", password: "", remember: false });
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [serverError, setServerError] = useState("");

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.type === "checkbox" ? e.target.checked : e.target.value });
    setErrors({});
    setServerError("");
  };

  const validate = () => {
    const e = {};
    if (!form.emailOrUsername.trim()) e.emailOrUsername = "Email or username is required";
    if (!form.password) e.password = "Password is required";
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!validate()) return;
    setLoading(true);
    setServerError("");
    try {
      const res = await authService.login({
        identifier: form.emailOrUsername,
        password: form.password,
      });
      navigate("/dashboard");
    } catch (err) {
      setServerError(err.response?.data?.message || err.message || "Login failed. Try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-bg flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md">
        <Card className="w-full max-w-md">
          <CardHeader className="text-center">
            <div className="flex items-center justify-center gap-2 mb-4">
              <div className="w-8 h-8 rounded-md bg-accent flex items-center justify-center text-white font-bold">DC</div>
              <span className="text-xl font-bold text-text-h tracking-tighter">Duel<span className="text-accent">Code</span></span>
            </div>
            <CardTitle className="text-2xl">Welcome back</CardTitle>
            <p className="text-sm text-text">Sign in to your account</p>
          </CardHeader>
          <CardContent>
            {serverError && <Alert type="error">{serverError}</Alert>}
            <form onSubmit={handleSubmit} className="space-y-4">
              <Input
                id="emailOrUsername"
                label="Email or username"
                name="emailOrUsername"
                type="text"
                value={form.emailOrUsername}
                onChange={handleChange}
                placeholder="you@example.com or @username"
                error={errors.emailOrUsername}
                required
                leftIcon={<Mail size={18} strokeWidth={1.5} />}
              />
              <Input
                id="password"
                label="Password"
                name="password"
                type="password"
                value={form.password}
                onChange={handleChange}
                placeholder="••••••••"
                error={errors.password}
                required
                leftIcon={<Lock size={18} strokeWidth={1.5} />}
              />
              <div className="flex items-center gap-2">
                <input
                  id="remember"
                  name="remember"
                  type="checkbox"
                  checked={form.remember}
                  onChange={handleChange}
                  className="rounded border-border text-accent focus:ring-accent"
                />
                <label htmlFor="remember" className="text-sm text-text cursor-pointer select-none">
                  Remember me
                </label>
              </div>
              <Button type="submit" variant="primary" className="w-full" loading={loading}>
                Sign in <ArrowRight size={18} />
              </Button>
            </form>
            <div className="mt-4">
              <div className="relative my-3"><div className="absolute inset-0 flex items-center"><div className="w-full border-t border-border" /></div><div className="relative flex justify-center text-xs"><span className="bg-bg px-2 text-text/60">or</span></div></div>
              <Button type="button" variant="outline" className="w-full" onClick={() => { window.location.href = `${API_BASE}/oauth2/authorization/google`; }}>
                Continue with Google
              </Button>
            </div>
            <p className="text-sm text-text text-center">
              Don't have an account?{" "}
              <Link to="/register" className="text-accent font-medium hover:underline">
                Create account
              </Link>
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
