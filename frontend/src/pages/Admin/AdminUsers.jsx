import { useState, useEffect } from "react";
import { adminService } from "../../services/adminService";
import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { Button } from "../../components/common/Button";
import { Input } from "../../components/common/Input";
import { Badge } from "../../components/common/Badge";
import { Spinner, Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { Search, Shield, User } from "lucide-react";

export default function AdminUsersPage() {
  const [loading, setLoading] = useState(true);
  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState("");

  useEffect(() => {
    load();
  }, []);

  const load = async () => {
    setLoading(true);
    try {
      const res = await adminService.listUsers({ page: 0, size: 100 });
      const data = res.data || res;
      setUsers(data.content || data || []);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  const handleDeactivate = async (id) => {
    if (!confirm("Deactivate this user?")) return;
    try {
      await adminService.deactivateUser(id);
      await load();
    } catch (e) {
      console.error(e);
    }
  };

  const filtered = users.filter((u) =>
    (u.username || "").toLowerCase().includes(search.toLowerCase()) ||
    (u.email || "").toLowerCase().includes(search.toLowerCase()) ||
    (u.fullName || "").toLowerCase().includes(search.toLowerCase())
  );

  if (loading) return <Loading message="Loading users..." />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-text-h">Users</h1>
          <p className="text-sm text-text">View users, search, manage account status</p>
        </div>
      </div>

      <Input placeholder="Search users..." value={search} onChange={(e) => setSearch(e.target.value)} leftIcon={<Search size={18} />} />

      <Card>
        <CardContent>
          {filtered.length === 0 ? (
            <EmptyState title="No users" description="No users match your search." />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-border text-left">
                    <th className="pb-2 text-text/60 font-medium">Username</th>
                    <th className="pb-2 text-text/60 font-medium">Full name</th>
                    <th className="pb-2 text-text/60 font-medium">Email</th>
                    <th className="pb-2 text-text/60 font-medium">Role</th>
                    <th className="pb-2 text-text/60 font-medium">Status</th>
                    <th className="pb-2 text-text/60 font-medium">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((u) => (
                    <tr key={u.id} className="border-b border-border/50">
                      <td className="py-3 text-text-h flex items-center gap-2">
                        {(u.roles || []).includes("ROLE_ADMIN") ? <Shield size={14} className="text-accent" /> : <User size={14} />}
                        {u.username}
                      </td>
                      <td className="py-3 text-text">{u.fullName || "—"}</td>
                      <td className="py-3 text-text">{u.email}</td>
                      <td className="py-3"><Badge>{u.role}</Badge></td>
                      <td className="py-3"><Badge variant={u.accountStatus === "ACTIVE" ? "accepted" : "rejected"}>{u.accountStatus}</Badge></td>
                      <td className="py-3">
                        <Button size="sm" variant="danger" onClick={() => handleDeactivate(u.id)} disabled={u.accountStatus !== "ACTIVE"}>Deactivate</Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
