import { useState, useEffect } from "react";
import { adminService } from "../../services/adminService";
import { Card, CardHeader, CardTitle, CardContent } from "../../components/common/Card";
import { Button } from "../../components/common/Button";
import { Input } from "../../components/common/Input";
import { Select } from "../../components/common/Input";
import { Textarea } from "../../components/common/Input";
import { Badge } from "../../components/common/Badge";
import { Spinner, Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { difficultyColor } from "../../utils/helpers";
import { Plus, Edit, Trash2, Search } from "lucide-react";

const DIFFICULTIES = ["EASY", "MEDIUM", "HARD"];
const LANGUAGES = ["python", "java", "cpp", "javascript", "typescript", "csharp", "go", "rust", "kotlin"];

export default function AdminQuestionsPage() {
  const [loading, setLoading] = useState(true);
  const [questions, setQuestions] = useState([]);
  const [search, setSearch] = useState("");
  const [editing, setEditing] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    load();
  }, []);

  const load = async () => {
    setLoading(true);
    try {
      const res = await adminService.listQuestions({ page: 0, size: 100, title: search || undefined });
      const data = res.data || res;
      setQuestions(data.content || []);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  const startCreate = () => {
    setEditing({
      title: "", description: "", difficulty: "EASY", constraints: "", inputFormat: "", outputFormat: "", examples: "",
      supportedLanguages: ["python", "java", "cpp", "javascript"], timeLimit: 2, memoryLimit: 256,
    });
  };

  const handleSave = async () => {
    setSaving(true);
    try {
      if (editing.id) {
        await adminService.updateQuestion(editing.id, editing);
      } else {
        await adminService.createQuestion(editing);
      }
      setEditing(null);
      await load();
    } catch (e) {
      console.error(e);
      alert(e.message);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm("Delete this question?")) return;
    try {
      await adminService.deleteQuestion(id);
      await load();
    } catch (e) {
      console.error(e);
    }
  };

  if (loading) return <Loading message="Loading questions..." />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-text-h">Total questions</h1>
          <p className="text-sm text-text">Create, edit, delete, manage modules and test cases</p>
        </div>
        <Button onClick={startCreate}><Plus size={16} /> New question</Button>
      </div>

      <div className="flex gap-2">
        <Input placeholder="Search questions..." value={search} onChange={(e) => setSearch(e.target.value)} leftIcon={<Search size={18} />} />
        <Button variant="outline" onClick={load}>Apply</Button>
      </div>

      <Card>
        <CardContent>
          {questions.length === 0 ? (
            <EmptyState title="No questions" description="Create your first question." />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-border text-left">
                    <th className="pb-2 text-text/60 font-medium">Title</th>
                    <th className="pb-2 text-text/60 font-medium">Difficulty</th>
                    <th className="pb-2 text-text/60 font-medium">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {questions.map((q) => (
                    <tr key={q.id} className="border-b border-border/50">
                      <td className="py-3 text-text-h">{q.title}</td>
                      <td className="py-3"><Badge variant={difficultyColor(q.difficulty)}>{q.difficulty}</Badge></td>
                      <td className="py-3">
                        <div className="flex gap-2">
                          <Button size="sm" variant="outline" onClick={() => setEditing(q)}><Edit size={14} /> Edit</Button>
                          <Button size="sm" variant="danger" onClick={() => handleDelete(q.id)}><Trash2 size={14} /> Delete</Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>

      {editing && (
        <div className="fixed inset-0 z-30 flex items-center justify-center bg-black/30 p-4" onClick={() => setEditing(null)}>
          <Card className="w-full max-w-2xl max-h-[90vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
            <CardHeader>
              <CardTitle>{editing.id ? "Edit question" : "New question"}</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <Input label="Title" value={editing.title || ""} onChange={(e) => setEditing({ ...editing, title: e.target.value })} />
              <Textarea label="Description" rows={4} value={editing.description || ""} onChange={(e) => setEditing({ ...editing, description: e.target.value })} />
              <div className="grid grid-cols-2 gap-4">
                <Select label="Difficulty" value={editing.difficulty || "EASY"} onChange={(e) => setEditing({ ...editing, difficulty: e.target.value })} options={DIFFICULTIES.map((d) => ({ value: d, label: d }))} />
                <Select label="Module / topic" value={editing.moduleId || ""} onChange={(e) => setEditing({ ...editing, moduleId: e.target.value || null })} placeholder="Select module" options={[]} />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <Textarea label="Input format" rows={2} value={editing.inputFormat || ""} onChange={(e) => setEditing({ ...editing, inputFormat: e.target.value })} />
                <Textarea label="Output format" rows={2} value={editing.outputFormat || ""} onChange={(e) => setEditing({ ...editing, outputFormat: e.target.value })} />
              </div>
              <Textarea label="Constraints" rows={2} value={editing.constraints || ""} onChange={(e) => setEditing({ ...editing, constraints: e.target.value })} />
              <Textarea label="Examples (JSON array or text)" rows={3} value={editing.examples || ""} onChange={(e) => setEditing({ ...editing, examples: e.target.value })} />
              <div className="grid grid-cols-2 gap-4">
                <Input label="Time limit (seconds)" type="number" value={editing.timeLimit || 2} onChange={(e) => setEditing({ ...editing, timeLimit: parseInt(e.target.value, 10) })} />
                <Input label="Memory limit (MB)" type="number" value={editing.memoryLimit || 256} onChange={(e) => setEditing({ ...editing, memoryLimit: parseInt(e.target.value, 10) })} />
              </div>
              <div className="flex flex-wrap gap-2">
                {LANGUAGES.map((l) => {
                  const checked = (editing.supportedLanguages || []).includes(l);
                  return (
                    <label key={l} className={`text-xs rounded border p-1.5 cursor-pointer ${checked ? "border-accent bg-accent-bg text-accent" : "border-border"}`}>
                      <input type="checkbox" checked={checked} onChange={(e) => {
                        const list = new Set(editing.supportedLanguages || []);
                        if (e.target.checked) list.add(l); else list.delete(l);
                        setEditing({ ...editing, supportedLanguages: [...list] });
                      }} className="mr-1" />
                      {l}
                    </label>
                  );
                })}
              </div>
              <div className="flex gap-2 justify-end">
                <Button variant="outline" onClick={() => setEditing(null)}>Cancel</Button>
                <Button onClick={handleSave} loading={saving}>Save</Button>
              </div>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  );
}
