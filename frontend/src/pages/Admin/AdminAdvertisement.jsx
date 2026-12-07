import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { EmptyState } from "../../components/common/EmptyState";

export default function AdminAdvertisementPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-text-h">Advertisement</h1>
        <p className="text-sm text-text">Create, edit, delete, activate or deactivate advertisements; manage placement.</p>
      </div>
      <Card>
        <CardContent>
          <EmptyState
            title="Advertisements not available"
            description="No advertisement backend is connected. Ad management will appear here once an advertising integration is added. We do not invent advertisement records."
          />
        </CardContent>
      </Card>
    </div>
  );
}
