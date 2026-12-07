import { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import { submissionService } from "../../services/submissionService";
import { Icon } from "../../components/common/Icon";
import { Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { formatDateTime } from "../../utils/helpers";

export default function SolvedPage() {
  const [loading, setLoading] = useState(true);
  const [subs, setSubs] = useState([]);
  const [total, setTotal] = useState(0);

  useEffect(() => { load(); }, []);

  async function load() {
    setLoading(true);
    try {
      const res = await submissionService.history({ page: 0, size: 100, sort: "submittedAt,desc" });
      const data = res.data || res;
      setSubs(data.content || []); setTotal(data.totalElements || 0);
    } catch (e) { console.error(e); }
    finally { setLoading(false); }
  }

  const accepted = subs.filter((s) => s.verdict === "ACCEPTED");
  const solvedIds = new Set(accepted.map((s) => s.problemId).filter(Boolean));
  const totalSolved = solvedIds.size;
  const easy = accepted.filter((s) => s.difficulty === "EASY").length;
  const medium = accepted.filter((s) => s.difficulty === "MEDIUM").length;
  const hard = accepted.filter((s) => s.difficulty === "HARD").length;
  const successRate = total ? Math.round((accepted.length / total) * 100) : 0;

  if (loading) return <Loading message="Loading solved..." />;

  return (
    <>
      <div className="page-head">
        <div>
          <span className="kicker">Your progress</span>
          <h1>Solved questions</h1>
          <p>Review accepted solutions and learn from every attempt.</p>
        </div>
        <div className="solved-ring">
          <strong>{totalSolved}</strong>
          <small>total solved</small>
        </div>
      </div>

      <div className="summaries">
        {[["Easy", easy, "78%"], ["Medium", medium, "52%"], ["Hard", hard, "24%"]].map(([x, n]) => (
          <article key={x}>
            <small>{x}</small>
            <strong>{n}</strong>
            <div className="progress"><i style={{ width: totalSolved ? `${Math.round((n / totalSolved) * 100)}%` : "0%" }} /></div>
          </article>
        ))}
      </div>

      <section className="card table-card">
        <header>
          <div><h2>Recent solutions</h2><p>Your latest accepted submissions · success rate {successRate}%</p></div>
          <button>View all</button>
        </header>
        {accepted.length === 0 ? (
          <div style={{ padding: 18 }}><EmptyState title="No accepted submissions yet" description="Solve problems to see them here." /></div>
        ) : (
          <div className="table">
            <div className="row labels"><span>Question</span><span>Difficulty</span><span>Language</span><span>Solved</span><span>Attempts</span></div>
            {accepted.slice(0, 50).map((s) => {
              const attempts = subs.filter((x) => x.problemId === s.problemId).length;
              return (
                <Link to={`/questions/${s.problemId}`} className="row" key={s.id}>
                  <span><strong>#{s.problemId}</strong><small>Problem</small></span>
                  <span><span className={`difficulty ${(s.difficulty || "medium").toLowerCase()}`}>{s.difficulty || "—"}</span></span>
                  <span>{s.programmingLanguage}</span>
                  <span>{formatDateTime(s.submittedAt)}</span>
                  <span>{attempts}<Icon name="chevron" size={15} /></span>
                </Link>
              );
            })}
          </div>
        )}
      </section>
    </>
  );
}
