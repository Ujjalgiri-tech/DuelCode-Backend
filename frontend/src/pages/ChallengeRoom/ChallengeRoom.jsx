import { useState, useEffect, useRef, useCallback } from "react";
import { useParams, Link } from "react-router-dom";
import { challengeService } from "../../services/challengeService";
import { submissionService } from "../../services/submissionService";
import { questionService } from "../../services/questionService";
import { Card, CardHeader, CardTitle, CardContent, CardFooter } from "../../components/common/Card";
import { Button } from "../../components/common/Button";
import { Badge } from "../../components/common/Badge";
import { CodeEditor } from "../../components/editor/CodeEditor";
import { Spinner, Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { difficultyColor, verdictColor } from "../../utils/helpers";
import { Swords, Clock, Send, Trophy, Users, CheckCircle, XCircle, Play } from "lucide-react";

export default function ChallengeRoomPage() {
  const { id } = useParams();
  const [loading, setLoading] = useState(true);
  const [contest, setContest] = useState(null);
  const [problem, setProblem] = useState(null);
  const [leaderboard, setLeaderboard] = useState([]);
  const [mySubmissions, setMySubmissions] = useState([]);
  const [language, setLanguage] = useState("python");
  const [editorValue, setEditorValue] = useState("");
  const [submitLoading, setSubmitLoading] = useState(false);
  const [timeLeft, setTimeLeft] = useState(null);
  const [myVerdict, setMyVerdict] = useState(null);
  const timerRef = useRef(null);
  const pollRef = useRef(null);

  useEffect(() => {
    load();
    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
      if (pollRef.current) clearInterval(pollRef.current);
    };
  }, [id]);

  async function load() {
    setLoading(true);
    try {
      const cRes = await challengeService.get(id);
      const c = cRes.data || cRes;
      setContest(c);
      if (c.problemIds && c.problemIds.length) {
        const pRes = await questionService.get(c.problemIds[0]);
        setProblem(pRes.data || pRes);
      }
      // start timer
      if (c.endTime) {
        updateTimer(c.endTime);
        timerRef.current = setInterval(() => updateTimer(c.endTime), 1000);
      }
      // poll leaderboard for live updates
      await refreshBoard(id);
      pollRef.current = setInterval(() => refreshBoard(id), 5000);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  const updateTimer = (endTime) => {
    const end = new Date(endTime).getTime();
    const now = Date.now();
    const diff = Math.max(0, Math.floor((end - now) / 1000));
    setTimeLeft(diff);
  };

  const refreshBoard = async (cid) => {
    try {
      const lbRes = await fetch(`/api/leaderboard/contest/${cid}`, {
        headers: { Authorization: `Bearer ${localStorage.getItem("duelcode_token")}` },
      });
      if (lbRes.ok) {
        const j = await lbRes.json();
        setLeaderboard(j.data || j || []);
      }
      const subRes = await submissionService.history({ page: 0, size: 100 });
      const data = subRes.data || subRes;
      const contestSubs = (data.content || []).filter((s) => s.contestId === parseInt(id, 10));
      setMySubmissions(contestSubs);
      const myAccepted = contestSubs.filter((s) => s.verdict === "ACCEPTED");
      if (myAccepted.length) setMyVerdict("ACCEPTED");
      else if (contestSubs.length) setMyVerdict(contestSubs[0].verdict);
    } catch (e) {
      // ignore polling errors
    }
  };

  const handleSubmit = async () => {
    if (!problem || !contest) return;
    setSubmitLoading(true);
    try {
      await submissionService.submit({
        problemId: problem.id,
        sourceCode: editorValue,
        programmingLanguage: language,
        contestId: contest.id,
      });
      await refreshBoard(id);
    } catch (e) {
      console.error(e);
    } finally {
      setSubmitLoading(false);
    }
  };

  const fmt = (s) => {
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const sec = s % 60;
    return `${h > 0 ? h + ":" : ""}${String(m).padStart(2, "0")}:${String(sec).padStart(2, "0")}`;
  };

  if (loading) return <Loading message="Loading challenge room..." />;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link to="/challenges" className="text-sm text-text hover:text-accent">← Back to challenges</Link>
        <div className="flex items-center gap-2 text-sm">
          <Clock size={16} className="text-accent" /> Time left: {timeLeft != null ? fmt(timeLeft) : "--"}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Problem */}
        <div className="lg:col-span-5 space-y-4">
          <Card>
            <CardHeader>
              <div className="flex items-center gap-2">
                <Swords size={18} className="text-accent" />
                <CardTitle className="text-base">{contest?.title}</CardTitle>
              </div>
              <p className="text-xs text-text/60">Shared question · Same time limit</p>
            </CardHeader>
            <CardContent>
              <div className="flex items-center gap-2 mb-3">
                <h3 className="font-semibold text-text-h">{problem?.title}</h3>
                <Badge variant={difficultyColor(problem?.difficulty)}>{problem?.difficulty}</Badge>
              </div>
              <div className="text-sm text-text leading-relaxed whitespace-pre-wrap mb-3">{problem?.description}</div>
              {problem?.constraints && (
                <div className="space-y-1">
                  <span className="text-xs font-semibold text-text-h uppercase tracking-wider">Constraints</span>
                  <div className="text-xs text-text bg-[#f3f3ef] rounded p-2 whitespace-pre-wrap">{problem.constraints}</div>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Live score */}
          <Card>
            <CardHeader>
              <CardTitle className="text-base flex items-center gap-2"><Trophy size={16} /> Live score</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="mb-3">
                <span className="text-xs text-text/60 block mb-1">Your status</span>
                <Badge variant={myVerdict ? verdictColor(myVerdict) : "pending"}>{myVerdict || "No submission yet"}</Badge>
              </div>
              <div className="mb-3">
                <span className="text-xs text-text/60 block mb-1">My submissions</span>
                <span className="text-sm font-semibold text-text-h">{mySubmissions.length}</span>
              </div>
              <span className="text-xs text-text/60 block mb-2 flex items-center gap-1"><Users size={14} /> Opponent progress</span>
              {leaderboard.length === 0 ? (
                <p className="text-xs text-text/60">No scores yet. Be the first!</p>
              ) : (
                <div className="space-y-1">
                  {leaderboard.map((e) => (
                    <div key={e.userId} className="flex items-center justify-between text-xs rounded p-1.5 bg-[#f3f3ef]">
                      <span className="text-text-h truncate">#{e.rank} {e.username}</span>
                      <span className="font-semibold text-accent">{e.score} solved</span>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>
        </div>

        {/* Editor */}
        <div className="lg:col-span-7 space-y-4">
          <Card>
            <CardHeader>
              <div className="flex items-center justify-between">
                <CardTitle className="text-base">Independent editor</CardTitle>
                <span className="text-xs text-text/60">{language.toUpperCase()}</span>
              </div>
            </CardHeader>
            <CardContent className="p-0">
              <CodeEditor value={editorValue} language={language} onChange={setEditorValue} />
            </CardContent>
            <CardFooter className="pt-3 pb-2">
              <div className="flex gap-2">
                <select
                  value={language}
                  onChange={(e) => setLanguage(e.target.value)}
                  className="text-sm rounded border border-border px-2 py-1"
                >
                  {["python","java","cpp","javascript","typescript","csharp","go","rust","kotlin"].map((l) => (
                    <option key={l} value={l}>{l.toUpperCase()}</option>
                  ))}
                </select>
                <Button onClick={handleSubmit} loading={submitLoading} disabled={submitLoading}>
                  <Send size={18} /> Submit Solution
                </Button>
              </div>
            </CardFooter>
          </Card>
        </div>
      </div>
    </div>
  );
}
