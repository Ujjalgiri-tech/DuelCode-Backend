import { Card, CardContent } from "../../components/common/Card";
import { EmptyState } from "../../components/common/EmptyState";

export default function AdminRevenuePage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-text-h">Revenue</h1>
        <p className="text-sm text-text">Real revenue and transaction records where payment functionality exists.</p>
      </div>
      <Card>
        <CardContent>
          <EmptyState
            title="No revenue data"
            description="No payment integration exists yet. Revenue statistics and transaction records will appear here when payment functionality is added. We do not invent financial records."
          />
        </CardContent>
      </Card>
    </div>
  );
}
