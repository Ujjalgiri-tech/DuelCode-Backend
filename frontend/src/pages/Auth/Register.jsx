import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { authService } from "../../services/authService";
import { Button } from "../../components/common/Button";
import { Input } from "../../components/common/Input";
import { Select } from "../../components/common/Input";
import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { Alert } from "../../components/common/EmptyState";
import { Mail, Lock, User, ArrowRight, Monitor, Code2 } from "lucide-react";

const EXPERIENCE_LEVELS = [
  { value: "beginner", label: "Beginner (just starting)" },
  { value: "intermediate", label: "Intermediate" },
  { value: "advanced", label: "Advanced" },
];

const LANGUAGES = [
  { value: "python", label: "Python" },
  { value: "java", label: "Java" },
  { value: "cpp", label: "C++" },
  { value: "javascript", label: "JavaScript" },
  { value: "csharp", label: "C#" },
  { value: "go", label: "Go" },
  { value: "rust", label: "Rust" },
  { value: "kotlin", label: "Kotlin" },
  { value: "typescript", label: "TypeScript" },
];

export default function RegisterPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    fullName: "",
    username: "",
    email: "",
    password: "",
    confirmPassword: "",
    experience: "",
    language: "",
  });
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [serverError, setServerError] = useState("");

  const handleChange = (e) => {
    const val = e.target.type === "checkbox" ? e.target.checked : e.target.value;
    setForm({ ...form, [e.target.name]: val });
    setErrors({});
    setServerError("");
  };

  const validate = () => {
    const e = {};
    if (!form.fullName.trim()) e.fullName = "Full name is required";
    if (!form.username.trim()) e.username = "Username is required";
    else if (form.username.length < 3) e.username = "Username must be at least 3 characters";
    if (!form.email.trim()) e.email = "Email is required";
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) e.email = "Enter a valid email";
    if (!form.password) e.password = "Password is required";
    else if (form.password.length < 6) e.password = "Password must be at least 6 characters";
    if (form.password !== form.confirmPassword) e.confirmPassword = "Passwords do not match";
    if (!form.experience) e.experience = "Select your experience level";
    if (!form.language) e.language = "Select a preferred language";
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!validate()) return;
    setLoading(true);
    setServerError("");
    try {
      await authService.register({
        fullName: form.fullName,
        username: form.username,
        email: form.email,
        password: form.password,
        experienceLevel: form.experience,
        preferredLanguage: form.language,
      });
      navigate("/dashboard");
    } catch (err) {
      setServerError(err.response?.data?.message || err.message || "Registration failed. Try again.");
      if (err.response?.data?.data && typeof err.response.data.data === "object") {
        Object.assign(errors, err.response.data.data);
        setErrors({ ...errors });
      }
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
            <CardTitle className="text-2xl">Create account</CardTitle>
            <p className="text-sm text-text">Join the coding community</p>
          </CardHeader>
          <CardContent>
            {serverError && <Alert type="error">{serverError}</Alert>}
            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <Input
                  id="fullName"
                  label="Full name"
                  name="fullName"
                  value={form.fullName}
                  onChange={handleChange}
                  placeholder="Jane Doe"
                  error={errors.fullName}
                  required
                  leftIcon={<User size={18} strokeWidth={1.5} />}
                />
                <Input
                  id="username"
                  label="Username"
                  name="username"
                  value={form.username}
                  onChange={handleChange}
                  placeholder="janedoe"
                  error={errors.username}
                  required
                  leftIcon={<Monitor size={18} strokeWidth={1.5} />}
                />
              </div>
              <Input
                id="email"
                label="Email"
                name="email"
                type="email"
                value={form.email}
                onChange={handleChange}
                placeholder="you@example.com"
                error={errors.email}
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
              <Input
                id="confirmPassword"
                label="Confirm password"
                name="confirmPassword"
                type="password"
                value={form.confirmPassword}
                onChange={handleChange}
                placeholder="••••••••"
                error={errors.confirmPassword}
                required
                leftIcon={<Lock size={18} strokeWidth={1.5} />}
              />
              <Select
                id="experience"
                label="Programming experience"
                name="experience"
                value={form.experience}
                onChange={handleChange}
                placeholder="Experience level"
                options={EXPERIENCE_LEVELS}
                error={errors.experience}
                required
              />
              <Select
                id="language"
                label="Preferred programming language"
                name="language"
                value={form.language}
                onChange={handleChange}
                placeholder="Preferred language"
                options={LANGUAGES}
                error={errors.language}
                required
              />
              <Button type="submit" variant="primary" className="w-full" loading={loading}>
                Create account <ArrowRight size={18} />
              </Button>
            </form>
            <p className="text-sm text-text text-center">
              Already have an account?{" "}
              <Link to="/login" className="text-accent font-medium hover:underline">
                Sign in
              </Link>
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
