import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { setToken } from "../../services/api";
import { authService } from "../../services/authService";
import { useAuth } from "../../context/AuthContext";
import { Loading } from "../../components/common/Spinner";

/**
 * OAuth2 (Google) callback. Backend redirects here with ?token=<app-jwt>
 * or ?error=<reason>. Stores the app JWT, loads the user, routes in.
 * No OAuth2 client secrets ever touch the frontend.
 */
export default function OAuthCallbackPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const { login } = useAuth();
  const [error, setError] = useState(null);

  useEffect(() => {
    const token = params.get("token");
    const err = params.get("error");
    if (err) { setError(err); return; }
    if (!token) { setError("Missing token"); return; }
    setToken(token);
    authService.me()
      .then((u) => { login(u); navigate("/dashboard", { replace: true }); })
      .catch(() => { setError("Failed to load user"); });
  }, [params, navigate, login]);

  if (error) {
    return <div className="p-6 text-sm text-red-600">OAuth login failed: {error}</div>;
  }
  return <Loading message="Signing you in..." />;
}
