import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { Input } from "../../components/common/Input";
import { Badge } from "../../components/common/Badge";
import { useAuth } from "../../context/AuthContext";

export default function AdminSettingsPage() {
  const { user } = useAuth();

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-text-h">Admin settings</h1>
        <p className="text-sm text-text">Admin profile, platform settings, security preferences</p>
      </div>

      <Card>
        <CardHeader><CardTitle className="text-base">Admin profile</CardTitle></CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <Input label="Full name" defaultValue={user?.fullName || ""} readOnly />
            <Input label="Username" defaultValue={user?.username || ""} readOnly />
          </div>
          <Input label="Email" defaultValue={user?.email || ""} readOnly />
          <div className="flex items-center gap-2"><Badge variant="accepted">ROLE_ADMIN</Badge></div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle className="text-base">Platform settings</CardTitle></CardHeader>
        <CardContent className="space-y-4">
          <Input label="Platform name" defaultValue="DuelCode" readOnly />
          <Input label="Support email" defaultValue="support@duelcode.local" readOnly />
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle className="text-base">Security preferences</CardTitle></CardHeader>
        <CardContent className="space-y-4">
          <label className="flex items-center justify-between rounded-lg border border-border p-3">
            <span className="text-sm text-text-h">Require admin role for all admin endpoints</span>
            <input type="checkbox" checked readOnly className="rounded border-border text-accent" />
          </label>
          <p className="text-xs text-text/60">Admin authorization is enforced on the backend (Spring Security ROLE_ADMIN), not just hidden navigation.</p>
        </CardContent>
      </Card>
    </div>
  );
}
