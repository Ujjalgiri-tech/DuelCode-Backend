import { useState, useEffect } from "react";
import { useParams, useNavigate, Link } from "react-router-dom";
import { questionService } from "../../services/questionService";
import { submissionService } from "../../services/submissionService";
import { Card, CardHeader, CardTitle, CardContent, CardFooter } from "../../components/common/Card";
import { Button } from "../../components/common/Button";
import { Input } from "../../components/common/Input";
import { Select } from "../../components/common/Input";
import { Badge } from "../../components/common/Badge";
import { Spinner, Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { difficultyColor, formatDateTime } from "../../utils/helpers";
import { Search, Filter, Code2, Database, Clock, Play, Send, RefreshCw } from "lucide-react";

const DIFFICULTIES = ["EASY", "MEDIUM", "HARD"];

export default function QuestionsPage() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [problems, setProblems] = useState([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [size] = useState(12);
  const [search, setSearch] = useState("");
  const [difficulty, setDifficulty] = useState("");
  const [sort, setSort] = useState("createdAt,desc");

  useEffect(() => {
    load();
  }, [page, search, difficulty, sort]);

  async function load() {
    setLoading(true);
    try {
      const res = await questionService.list({
        page,
        size,
        sort,
        title: search || undefined,
        difficulty: difficulty || undefined,
      });
      const data = res.data || res;
      setProblems(data.content || []);
      setTotal(data.totalElements || 0);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  const handleSelect = (p) => {
    navigate(`/questions/${p.id}`);
  };

  if (loading) return <Loading message="Loading questions..." />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-text-h">Question library</h1>
          <p className="text-sm text-text">Practice problems across 15 modules</p>
        </div>
        <div className="flex flex-col sm:flex-row gap-2 w-full sm:w-auto">
          <Input
            placeholder="Search problems..."
            value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0); }}
            leftIcon={<Search size={18} strokeWidth={1.5} />}
            className="w-full sm:w-64"
          />
          <Select
            placeholder="All difficulties"
            value={difficulty}
            onChange={(e) => { setDifficulty(e.target.value); setPage(0); }}
            options={DIFFICULTIES.map((d) => ({ value: d, label: d }))}
            className="w-full sm:w-56"
          />
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {problems.map((p) => (
          <Card key={p.id} onClick={() => handleSelect(p)} className="cursor-pointer hover:shadow-card transition-shadow group">
            <CardContent className="pt-5 pb-4">
              <div className="flex items-center justify-between mb-2">
                <h3 className="font-semibold text-text-h group-hover:text-accent">{p.title}</h3>
                <Badge variant={difficultyColor(p.difficulty)}>{p.difficulty}</Badge>
              </div>
              <p className="text-sm text-text line-clamp-2 mb-3">{p.description || ""}</p>
              <div className="flex items-center justify-between text-xs text-text/60">
                <span>{p.supportedLanguages?.join(", ") || "—"}</span>
                <span className="flex items-center gap-1"><Clock size={12} /> {p.timeLimit || 2}s</span>
              </div>
            </CardContent>
            <CardFooter>
              <Button variant="outline" size="sm" onClick={(e) => { e.stopPropagation(); handleSelect(p); }} className="w-full">
                <Code2 size={16} /> Solve
              </Button>
            </CardFooter>
          </Card>
        ))}
      </div>

      {total > size && (
        <div className="flex items-center justify-between">
          <p className="text-sm text-text">Showing {problems.length} of {total}</p>
          <div className="flex gap-2">
            <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
            <Button variant="outline" size="sm" disabled={(page + 1) * size >= total} onClick={() => setPage(page + 1)}>Next</Button>
          </div>
        </div>
      )}
    </div>
  );
}
