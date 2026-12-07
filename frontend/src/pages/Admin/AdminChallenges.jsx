import { useState, useEffect } from "react";
import { adminService } from "../../services/adminService";
import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { Badge } from "../../components/common/Badge";
import { Spinner, Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { formatDateTime } from "../../utils/helpers";
import { Swords } from "lucide-react";

export default function AdminChallengesPage() {
  const [loading, setLoading] = useState(true);
  const [contests, setContests] = useState([]);

  useEffect(() => {
    load();
  }, []);

  const load = async () => {
    setLoading(true);
    try {
      const res = await adminService.listContests({ page: 0, size: 100 });
      const data = res.data || res;
      setContests(data.content || []);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  if (loading) return <Loading message="Loading challenges..." />;

  const active = contests.filter((c) => (c.effectiveStatus || c.status) === "RUNNING");
  const upcoming = contests.filter((c) => (c.effectiveStatus || c.status) === "UPCOMING");
  const completed = contests.filter((c) => (c.effectiveStatus || c.status) === "ENDED");

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-text-h">Challenges</h1>
        <p className="text-sm text-text">View active, completed, and history. Monitor status.</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <Section title="Active challenges" items={active} />
        <Section title="Upcoming" items={upcoming} />
        <Section title="Completed / history" items={completed} />
      </div>

      <Card>
        <CardHeader><CardTitle className="text-base">All challenges</CardTitle></CardHeader>
        <CardContent>
          {contests.length === 0 ? (
            <EmptyState title="No challenges" description="No challenges created yet." />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead><tr className="border-b border-border text-left">
                  <th className="pb-2 text-text/60 font-medium">Title</th>
                  <th className="pb-2 text-text/60 font-medium">Status</th>
                  <th className="pb-2 text-text/60 font-medium">Participants</th>
                  <th className="pb-2 text-text/60 font-medium">Time</th>
                </tr></thead>
                <tbody>
                  {contests.map((c) => (
                    <tr key={c.id} className="border-b border-border/50">
                      <td className="py-3 text-text-h flex items-center gap-2"><Swords size={14} /> {c.title}</td>
                      <td className="py-3"><Badge variant={(c.effectiveStatus || c.status) === "RUNNING" ? "running" : (c.effectiveStatus || c.status) === "ENDED" ? "rejected" : "pending"}>{c.effectiveStatus || c.status}</Badge></td>
                      <td className="py-3 text-text">{c.participantCount || 0}</td>
                      <td className="py-3 text-text text-xs">{formatDateTime(c.startTime)} → {formatDateTime(c.endTime)}</td>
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

function Section({ title, items }) {
  return (
    <Card>
      <CardHeader><CardTitle className="text-base">{title}</CardTitle></CardHeader>
      <CardContent>
        {items.length === 0 ? <EmptyState title="None" /> : (
          <div className="space-y-1">
            {items.map((c) => (
              <div key={c.id} className="text-xs rounded p-1.5 bg-[#f3f3ef] text-text-h truncate">{c.title}</div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
