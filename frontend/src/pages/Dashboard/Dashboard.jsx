import { useState, useEffect } from "react";
import { useAuth } from "../../context/AuthContext";
import { submissionService } from "../../services/submissionService";
import { questionService } from "../../services/questionService";
import { CodeEditor } from "../../components/editor/CodeEditor";
import { Icon } from "../../components/common/Icon";
import { Spinner, Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { formatDateTime } from "../../utils/helpers";

const DEFAULT_LANGUAGE = "python";

export default function DashboardPage() {
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [stats, setStats] = useState({ solved: 0, total: 0, successRate: 0, streak: 0, skillScore: 0 });
  const [recommended, setRecommended] = useState(null);
  const [submissions, setSubmissions] = useState([]);
  const [editorValue, setEditorValue] = useState("");
  const [language, setLanguage] = useState(DEFAULT_LANGUAGE);
  const [customInput, setCustomInput] = useState("");
  const [output, setOutput] = useState(null);
  const [runLoading, setRunLoading] = useState(false);
  const [submitLoading, setSubmitLoading] = useState(false);
  const [outputTab, setOutputTab] = useState("results");

  useEffect(() => { loadData(); }, []);

  async function loadData() {
    setLoading(true);
    try {
      const [subRes, probRes] = await Promise.all([
        submissionService.history({ page: 0, size: 50, sort: "submittedAt,desc" }),
        questionService.list({ page: 0, size: 20 }),
      ]);
      const subs = (subRes.data || subRes).content || [];
      const problems = (probRes.data || probRes).content || [];
      setSubmissions(subs);
      computeStats(subs, problems);
      setRecommended(pickRecommended(problems, subs));
    } catch (e) { console.error("Failed to load dashboard", e); }
    finally { setLoading(false); }
  }

  function computeStats(subs, problems) {
    const byId = {}; problems.forEach((p) => (byId[p.id] = p));
    const accepted = subs.filter((s) => s.verdict === "ACCEPTED");
    const solvedIds = new Set(accepted.map((s) => s.problemId).filter(Boolean));
    const solved = solvedIds.size;
    const total = subs.length;
    const successRate = total ? Math.round((accepted.length / total) * 100) : 0;
    const streak = computeStreak(accepted);
    const skillScore = Math.round(
      solved * 10 +
        accepted.filter((s) => byId[s.problemId]?.difficulty === "MEDIUM").length * 5 +
        accepted.filter((s) => byId[s.problemId]?.difficulty === "HARD").length * 15
    );
    setStats({ solved, total, successRate, streak, skillScore });
  }

  function computeStreak(accepted) {
    if (!accepted.length) return 0;
    const days = accepted.map((s) => new Date(s.submittedAt).toDateString()).sort((a, b) => b.localeCompare(a));
    const unique = [...new Set(days)];
    let streak = 1;
    const today = new Date().toDateString();
    if (unique[0] !== today && unique[0] !== new Date(Date.now() - 86400000).toDateString()) return 0;
    for (let i = 1; i < unique.length; i++) {
      const d1 = new Date(unique[i - 1]); const d2 = new Date(unique[i]);
      if (d1 - d2 === 86400000) streak++; else break;
    }
    return streak;
  }

  function pickRecommended(problems, subs) {
    const solvedIds = new Set(subs.filter((s) => s.verdict === "ACCEPTED").map((s) => s.problemId));
    const unsolved = problems.filter((p) => !solvedIds.has(p.id));
    return unsolved.length ? unsolved[0] : problems[0] || null;
  }

  async function handleRun() {
    if (!recommended) return;
    setRunLoading(true); setOutput(null);
    try {
      const res = await submissionService.submit({ problemId: recommended.id, sourceCode: editorValue, programmingLanguage: language });
      setOutput({ ...(res.data || res), type: "run" });
    } catch (err) { setOutput({ error: err.message, type: "run" }); }
    finally { setRunLoading(false); }
  }

  async function handleSubmit() {
    if (!recommended) return;
    setSubmitLoading(true); setOutput(null);
    try {
      const res = await submissionService.submit({ problemId: recommended.id, sourceCode: editorValue, programmingLanguage: language });
      setOutput({ ...(res.data || res), type: "submit" });
      setTimeout(loadData, 1500);
    } catch (err) { setOutput({ error: err.message, type: "submit" }); }
    finally { setSubmitLoading(false); }
  }

  if (loading) return <Loading message="Loading dashboard..." />;

  const difficulty = (recommended?.difficulty || "MEDIUM").toLowerCase();

  return (
    <>
      <div className="welcome">
        <div>
          <span className="kicker">{new Date().toLocaleDateString(undefined, { weekday: "long", day: "numeric", month: "long" })}</span>
          <h1>Welcome back, {user?.fullName || user?.username}.</h1>
          <p>Keep the momentum going—your next recommended problem is ready.</p>
        </div>
        <div className="streak">
          <Icon name="flame" />
          <span><small>Learning streak</small><strong>{stats.streak} days</strong></span>
        </div>
      </div>

      <div className="stats">
        {[
          ["check", "Questions solved", String(stats.solved), `+${stats.total ? Math.round((stats.solved / stats.total) * 100) : 0}% accepted`],
          ["target", "Success rate", stats.successRate + "%", `${stats.total} total attempts`],
          ["flame", "Current streak", stats.streak + " days", `Personal best: ${stats.streak}`],
          ["chart", "Skill score", stats.skillScore.toLocaleString(), `${stats.solved} solved`],
        ].map(([icon, label, value, detail]) => (
          <article key={label}>
            <span><Icon name={icon} /></span>
            <div>
              <small>{label}</small>
              <strong>{value}</strong>
              <em>{detail}</em>
            </div>
          </article>
        ))}
      </div>

      <div className="workspace-title">
        <div>
          <h2>Recommended for you</h2>
          <p>Based on your recent performance</p>
        </div>
        <span><Icon name="sparkle" size={14} /> Recommended</span>
      </div>

      <section className="workspace">
        <div className="problem">
          <header>
            <div>
              <span className={`difficulty ${difficulty}`}>{recommended?.difficulty || "Medium"}</span>
              <span>{recommended?.moduleName || "Arrays"}{recommended?.moduleName ? " · " : ""}{recommended?.supportedLanguages?.[0] || ""}</span>
            </div>
            <button>•••</button>
          </header>
          <div>
            <h2>{recommended?.title || "Two Sum"}</h2>
            <p>{recommended?.description || ""}</p>
            {recommended?.inputFormat && <><h3>Input format</h3><p>{recommended.inputFormat}</p></>}
            {recommended?.outputFormat && <><h3>Output format</h3><p>{recommended.outputFormat}</p></>}
            {recommended?.examples && <><h3>Example</h3><pre>{recommended.examples}</pre></>}
            {recommended?.constraints && (
              <>
                <h3>Constraints</h3>
                <ul>{String(recommended.constraints).split("\n").map((c, i) => <li key={i}>{c}</li>)}</ul>
              </>
            )}
          </div>
        </div>

        <div className="editor">
          <header>
            <label>
              <Icon name="code" size={15} />
              <select value={language} onChange={(e) => setLanguage(e.target.value)} aria-label="Language">
                {["python", "javascript", "java", "cpp", "typescript", "csharp", "go", "rust", "kotlin"].map((l) => (
                  <option key={l} value={l}>{l === "cpp" ? "C++" : l === "csharp" ? "C#" : capitalize(l)}</option>
                ))}
              </select>
            </label>
            <button onClick={() => setEditorValue("")}>Reset</button>
          </header>

          <div className="code-area" style={{ gridRow: "2" }}>
            <div style={{ gridColumn: "1 / -1", minHeight: 0 }}>
              <CodeEditor value={editorValue} language={language} onChange={setEditorValue} height="100%" />
            </div>
          </div>

          <div className="output">
            <nav>
              <button className={outputTab === "results" ? "active" : ""} onClick={() => setOutputTab("results")}>Test results</button>
              <button className={outputTab === "custom" ? "active" : ""} onClick={() => setOutputTab("custom")}>Custom input</button>
            </nav>
            {outputTab === "results" ? (
              output ? (
                output.error ? (
                  <div className="backend-note"><Icon name="lock" /><span><strong>Error</strong><small>{output.error}</small></span></div>
                ) : (
                  <div className="empty" style={{ height: "auto", padding: "10px 14px", justifyContent: "flex-start" }}>
                    <span style={{ color: output.verdict === "ACCEPTED" ? "var(--success)" : "var(--danger)" }}>
                      <Icon name={output.verdict === "ACCEPTED" ? "check" : "x"} size={15} />
                    </span>
                    <span>
                      {output.verdict || "DONE"} · {output.executionTime ?? "-"}s
                      {output.memoryUsed != null ? ` · ${output.memoryUsed} KB` : ""}
                    </span>
                  </div>
                )
              ) : (
                <div className="empty"><Icon name="terminal" /><span>Run your code to see execution results</span></div>
              )
            ) : (
              <div style={{ padding: "10px 14px" }}>
                <textarea
                  value={customInput}
                  onChange={(e) => setCustomInput(e.target.value)}
                  placeholder="Enter custom input..."
                  rows={4}
                  className="w-full rounded border p-2 text-xs"
                  style={{ background: "transparent", borderColor: "#263449", color: "#d6dfec" }}
                />
              </div>
            )}
          </div>

          <footer>
            <span><i /> Real execution via backend + Judge0</span>
            <div>
              <button className="btn secondary" onClick={handleRun} disabled={runLoading || submitLoading}>
                <Icon name="play" size={16} /> Run code
              </button>
              <button className="btn primary" onClick={handleSubmit} disabled={runLoading || submitLoading}>
                <Icon name="check" size={16} /> Submit solution
              </button>
            </div>
          </footer>
        </div>
      </section>

      <section className="card" style={{ marginTop: 28 }}>
        <header>
          <div><h2>Recent submissions</h2><p>Your latest activity</p></div>
        </header>
        {submissions.length === 0 ? (
          <div style={{ padding: 18 }}><EmptyState title="No submissions yet" description="Submit your first solution to see it here." /></div>
        ) : (
          <div className="table">
            <div className="row labels"><span>Question</span><span>Difficulty</span><span>Language</span><span>Solved</span><span>Verdict</span></div>
            {submissions.slice(0, 5).map((s) => (
              <div className="row" key={s.id}>
                <span><strong>#{s.problemId}</strong><small>{formatDateTime(s.submittedAt)}</small></span>
                <span><span className="difficulty pending">—</span></span>
                <span>{s.programmingLanguage}</span>
                <span>{formatDateTime(s.submittedAt)}</span>
                <span><span className={`difficulty ${s.verdict === "ACCEPTED" ? "easy" : "hard"}`}>{s.verdict}</span></span>
              </div>
            ))}
          </div>
        )}
      </section>
    </>
  );
}

function capitalize(s) { return s ? s.charAt(0).toUpperCase() + s.slice(1) : s; }
