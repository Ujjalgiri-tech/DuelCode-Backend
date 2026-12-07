import { useState, useEffect } from "react";
import { useAuth } from "../../context/AuthContext";
import { useTheme } from "../../context/ThemeContext";
import { authService } from "../../services/authService";
import { userService } from "../../services/userService";
import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { Button } from "../../components/common/Button";
import { Input } from "../../components/common/Input";
import { Select } from "../../components/common/Input";
import { Badge } from "../../components/common/Badge";
import { Avatar } from "../../components/common/Avatar";
import { Spinner, Loading } from "../../components/common/Spinner";
import { Alert } from "../../components/common/EmptyState";
import { User, Lock, Moon, Sun, Code2, Bell, Shield, Save } from "lucide-react";

const LANGUAGES = [
  { value: "python", label: "Python" },
  { value: "java", label: "Java" },
  { value: "cpp", label: "C++" },
  { value: "javascript", label: "JavaScript" },
  { value: "typescript", label: "TypeScript" },
  { value: "csharp", label: "C#" },
  { value: "go", label: "Go" },
  { value: "rust", label: "Rust" },
  { value: "kotlin", label: "Kotlin" },
];

const TABS = [
  { key: "profile", label: "Profile", icon: User },
  { key: "appearance", label: "Appearance", icon: Moon },
  { key: "editor", label: "Editor", icon: Code2 },
  { key: "notifications", label: "Notifications", icon: Bell },
  { key: "security", label: "Security", icon: Shield },
];

export default function SettingsPage() {
  const { user, refreshUser } = useAuth();
  const { theme, setTheme } = useTheme();
  const [active, setActive] = useState("profile");
  const [loading, setLoading] = useState(false);
  const [profile, setProfile] = useState({ fullName: "", username: "", profilePicture: "" });
  const [success, setSuccess] = useState("");
  const [error, setError] = useState("");
  const [prefs, setPrefs] = useState({
    defaultLanguage: "python",
    editorFontSize: 14,
    editorTheme: "system",
  });
  const [notif, setNotif] = useState({
    emailNotifications: true,
    challengeNotifications: true,
    submissionNotifications: true,
    newsletter: false,
  });
  const [pwd, setPwd] = useState({ current: "", next: "", confirm: "" });

  useEffect(() => {
    if (user) {
      setProfile({
        fullName: user.fullName || "",
        username: user.username || "",
        profilePicture: user.profilePicture || "",
      });
    }
  }, [user]);

  useEffect(() => {
    userService.preferences().then((res) => {
      const d = res.data || res;
      setPrefs({
        defaultLanguage: d.defaultLanguage || "python",
        editorFontSize: d.editorFontSize || 14,
        editorTheme: d.editorTheme || "system",
      });
    }).catch(() => {});
  }, []);

  const saveProfile = async () => {
    setLoading(true);
    setSuccess("");
    setError("");
    try {
      await authService.updateProfile(profile);
      await refreshUser();
      setSuccess("Profile updated");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  const savePrefs = async () => {
    setLoading(true);
    setSuccess("");
    setError("");
    try {
      await userService.updatePreferences(prefs);
      setSuccess("Preferences saved");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  const saveNotif = async () => {
    setLoading(true); setSuccess(""); setError("");
    try {
      await userService.updatePreferences(notif);
      setSuccess("Notifications saved");
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  const handleChangePassword = async () => {
    setSuccess(""); setError("");
    if (!pwd.current) { setError("Current password is required"); return; }
    if (pwd.next.length < 6) { setError("New password must be at least 6 characters"); return; }
    if (pwd.next !== pwd.confirm) { setError("New passwords do not match"); return; }
    try {
      await userService.changePassword({ currentPassword: pwd.current, newPassword: pwd.next });
      setSuccess("Password changed");
      setPwd({ current: "", next: "", confirm: "" });
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-text-h">Settings</h1>
        <p className="text-sm text-text">Manage your account and preferences</p>
      </div>

      {success && <Alert type="success">{success}</Alert>}
      {error && <Alert type="error">{error}</Alert>}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-3 space-y-1">
          {TABS.map((t) => {
            const Icon = t.icon;
            return (
              <button
                key={t.key}
                onClick={() => setActive(t.key)}
                className={`w-full flex items-center gap-3 px-4 py-3 rounded-lg text-sm font-medium transition-colors text-left ${
                  active === t.key ? "bg-accent-bg text-accent" : "text-text hover:bg-[#f3f3ef] hover:text-accent"
                }`}
              >
                <Icon size={18} /> {t.label}
              </button>
            );
          })}
        </div>

        <div className="lg:col-span-9 space-y-4">
          {active === "profile" && (
            <Card>
              <CardHeader>
                <CardTitle>Profile information</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="flex items-center gap-4">
                  <Avatar src={profile.profilePicture} name={profile.fullName} size="lg" />
                  <div className="flex-1">
                    <label className="text-sm font-medium text-text-h block mb-1">Profile photo</label>
                    <Input value={profile.profilePicture} onChange={(e) => setProfile({ ...profile, profilePicture: e.target.value })} placeholder="https://example.com/photo.jpg" />
                  </div>
                </div>
                <div className="grid grid-cols-2 gap-4">
                  <Input label="Full name" value={profile.fullName} onChange={(e) => setProfile({ ...profile, fullName: e.target.value })} />
                  <Input label="Username" value={profile.username} onChange={(e) => setProfile({ ...profile, username: e.target.value })} />
                </div>
                <Input label="Email" value={user?.email || ""} disabled type="email" />
                <Button onClick={saveProfile} loading={loading}><Save size={16} /> Save profile</Button>
              </CardContent>
            </Card>
          )}

          {active === "appearance" && (
            <Card>
              <CardHeader>
                <CardTitle>Appearance</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <label className="text-sm font-medium text-text-h block mb-2">Theme</label>
                <div className="flex gap-3">
                  {[{ key: "light", label: "Light", icon: Sun }, { key: "dark", label: "Dark", icon: Moon }].map((t) => {
                    const Icon = t.icon;
                    return (
                      <button
                        key={t.key}
                        onClick={() => { setTheme(t.key); }}
                        className={`flex-1 flex items-center justify-center gap-2 rounded-lg border p-3 transition-colors ${
                          theme === t.key ? "border-accent bg-accent-bg text-accent" : "border-border hover:bg-[#f3f3ef]"
                        }`}
                      >
                        <Icon size={18} /> {t.label}
                      </button>
                    );
                  })}
                </div>
                <p className="text-xs text-text/60">Theme is saved across page refreshes.</p>
              </CardContent>
            </Card>
          )}

          {active === "editor" && (
            <Card>
              <CardHeader>
                <CardTitle>Editor preferences</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <Select label="Default programming language" value={prefs.defaultLanguage} onChange={(e) => setPrefs({ ...prefs, defaultLanguage: e.target.value })} options={LANGUAGES} />
                <div>
                  <label className="text-sm font-medium text-text-h block mb-2">Editor font size</label>
                  <Input type="number" min={10} max={24} value={prefs.editorFontSize} onChange={(e) => setPrefs({ ...prefs, editorFontSize: parseInt(e.target.value, 10) })} />
                </div>
                <Select label="Editor theme" value={prefs.editorTheme} onChange={(e) => setPrefs({ ...prefs, editorTheme: e.target.value })} options={[{ value: "system", label: "System" }, { value: "light", label: "Light" }, { value: "dark", label: "Dark" }]} />
                <Button onClick={savePrefs} loading={loading}><Save size={16} /> Save preferences</Button>
              </CardContent>
            </Card>
          )}

          {active === "notifications" && (
            <Card>
              <CardHeader>
                <CardTitle>Notifications</CardTitle>
              </CardHeader>
              <CardContent className="space-y-3">
                {[
                  { key: "emailNotifications", label: "Email notifications" },
                  { key: "challengeNotifications", label: "Challenge invitations" },
                  { key: "submissionNotifications", label: "Submission results" },
                  { key: "newsletter", label: "Newsletter" },
                ].map((n) => (
                  <label key={n.key} className="flex items-center justify-between rounded-lg border border-border p-3 cursor-pointer">
                    <span className="text-sm text-text-h">{n.label}</span>
                    <input
                      type="checkbox"
                      checked={notif[n.key]}
                      onChange={(e) => setNotif({ ...notif, [n.key]: e.target.checked })}
                      className="rounded border-border text-accent focus:ring-accent"
                    />
                  </label>
                ))}
                <Button onClick={saveNotif} loading={loading}><Save size={16} /> Save notifications</Button>
              </CardContent>
            </Card>
          )}

          {active === "security" && (
            <Card>
              <CardHeader>
                <CardTitle>Privacy &amp; security</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <Input label="Current password" type="password" placeholder="••••••••" id="curpass" name="curpass" value={pwd.current} onChange={(e) => setPwd({ ...pwd, current: e.target.value })} />
                <Input label="New password" type="password" placeholder="••••••••" id="newpass" name="newpass" value={pwd.next} onChange={(e) => setPwd({ ...pwd, next: e.target.value })} />
                <Input label="Confirm new password" type="password" placeholder="••••••••" id="confpass" name="confpass" value={pwd.confirm} onChange={(e) => setPwd({ ...pwd, confirm: e.target.value })} />
                <Button onClick={handleChangePassword}><Lock size={16} /> Change password</Button>
                <div className="border-t border-border pt-4 space-y-2">
                  <h3 className="text-sm font-semibold text-text-h">Account</h3>
                  <div className="flex items-center gap-2"><Badge variant="accepted">{user?.accountStatus || "ACTIVE"}</Badge></div>
                  <p className="text-xs text-text/60">Roles: {(user?.roles || []).join(", ")}</p>
                </div>
              </CardContent>
            </Card>
          )}
        </div>
      </div>
    </div>
  );
}
