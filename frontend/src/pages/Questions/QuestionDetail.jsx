import { useState, useEffect, useCallback, useMemo } from "react";
import { useParams, useNavigate, Link } from "react-router-dom";
import { questionService } from "../../services/questionService";
import { codeService } from "../../services/codeService";
import { authHeaders, API_BASE } from "../../services/api";
import { Card, CardHeader, CardTitle, CardContent, CardFooter } from "../../components/common/Card";
import { Button } from "../../components/common/Button";
import { Badge } from "../../components/common/Badge";
import { Select } from "../../components/common/Input";
import { CodeEditor } from "../../components/editor/CodeEditor";
import { Spinner, Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { difficultyColor, verdictColor } from "../../utils/helpers";
import { Play, Send, RefreshCw, CheckCircle, Terminal, Clock, List, XCircle } from "lucide-react";

// canonical key -> Monaco language id
const MONACO = { C: "c", CPP: "cpp", JAVA: "java", PYTHON: "python", JAVASCRIPT: "javascript" };

export default function QuestionDetailPage() {
  const { id } = useParams();

  const [loading, setLoading] = useState(true);
  const [problem, setProblem] = useState(null);
  const [languages, setLanguages] = useState([]); // from GET /api/languages
  const [languageId, setLanguageId] = useState(null); // Judge0 numeric id
  const [editorValue, setEditorValue] = useState("");
  const [customInput, setCustomInput] = useState("");
  const [output, setOutput] = useState(null);
  const [runLoading, setRunLoading] = useState(false);
  const [submitLoading, setSubmitLoading] = useState(false);
  const [testCases, setTestCases] = useState([]);
  const [error, setError] = useState(null);

  const selectedLanguage = useMemo(
    () => languages.find((l) => String(l.id) === String(languageId)) || null,
    [languages, languageId]
  );
  const langKey = selectedLanguage?.canonicalKey || "PYTHON";
  const monacoLang = MONACO[langKey] || "plaintext";

  const starterFor = useCallback(
    (key) => (problem?.starterCode && problem.starterCode[key]) || "",
    [problem]
  );

  useEffect(() => { loadProblem(); }, [id]);

  useEffect(() => { loadLanguages(); }, []);

  async function loadLanguages() {
    try {
      const res = await codeService.languages();
      const data = res.data || res;
      const list = Array.isArray(data) ? data : [];
      setLanguages(list);
      // restrict to languages supported by this question if provided
      if (list.length > 0) setLanguageId((prev) => prev ?? list[0].id);
    } catch (e) {
      setLanguages([]);
      setError("Could not load languages from the backend.");
    }
  }

  async function loadProblem() {
    setLoading(true);
    setError(null);
    try {
      const pRes = await questionService.get(id);
      const data = pRes.data || pRes;
      setProblem(data);
      setOutput(null);
      // sample test cases
      try {
        const tcRes = await fetchSampleCases(id);
        setTestCases(tcRes || []);
      } catch { setTestCases([]); }
    } catch (e) {
      console.error(e);
      setError("Could not load this question.");
    } finally {
      setLoading(false);
    }
  }

  async function fetchSampleCases(problemId) {
    const res = await fetch(`${API_BASE}/api/testcases/problem/${problemId}`, { headers: { ...authHeaders() } });
    if (!res.ok) return [];
    const json = await res.json();
    const data = json.data || json;
    return Array.isArray(data) ? data.filter((t) => t.isSample) : [];
  }

  // apply starter code when problem + language are ready / language changes
  useEffect(() => {
    if (!problem) return;
    setEditorValue(starterFor(langKey));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [langKey, problem?.id]);

  const handleRun = async () => {
    if (!problem || languageId == null) return;
    setRunLoading(true);
    setOutput(null);
    setError(null);
    try {
      const res = await codeService.run({ sourceCode: editorValue, languageId, input: customInput });
      const d = res.data || res;
      setOutput({ ...d, type: "run" });
    } catch (err) {
      setOutput({ error: err.message || "Run failed", type: "run" });
    } finally {
      setRunLoading(false);
    }
  };

  const handleSubmit = async () => {
    if (!problem || languageId == null) return;
    setSubmitLoading(true);
    setOutput(null);
    setError(null);
    try {
      const res = await codeService.submit({ questionId: problem.id, sourceCode: editorValue, languageId });
      const d = res.data || res;
      setOutput({ ...d, type: "submit" });
    } catch (err) {
      setOutput({ error: err.message || "Submit failed", type: "submit" });
    } finally {
      setSubmitLoading(false);
    }
  };

  const handleReset = () => setEditorValue(starterFor(langKey));



  const busy = runLoading || submitLoading;
  const supportedLangs = useMemo(() => {
    const supported = problem?.supportedLanguages?.map((s) => s.toUpperCase()) || null;
    const list = supported && supported.length
      ? languages.filter((l) => supported.includes((l.canonicalKey || "").toUpperCase()))
      : languages;
    return list.length ? list : languages;
  }, [problem, languages]);

  if (loading) return <Loading message="Loading problem..." />;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link to="/questions" className="text-sm text-text hover:text-accent"><span className="mr-2">←</span> Back to library</Link>
        {error && <span className="text-xs text-red-600">{error}</span>}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Problem statement */}
        <div className="lg:col-span-5 space-y-4">
          <Card>
            <CardHeader>
              <div className="flex items-center gap-2">
                <CardTitle className="text-lg">{problem?.title}</CardTitle>
                <Badge variant={difficultyColor(problem?.difficulty)}>{problem?.difficulty}</Badge>
              </div>
            </CardHeader>
            <CardContent>
              <div className="text-sm text-text leading-relaxed whitespace-pre-wrap mb-3">{problem?.description}</div>
              {problem?.inputFormat && (<div className="space-y-1"><span className="text-xs font-semibold text-text-h uppercase tracking-wider">Input format</span><div className="text-sm text-text bg-[#f3f3ef] rounded p-2 whitespace-pre-wrap">{problem.inputFormat}</div></div>)}
              {problem?.outputFormat && (<div className="space-y-1"><span className="text-xs font-semibold text-text-h uppercase tracking-wider">Output format</span><div className="text-sm text-text bg-[#f3f3ef] rounded p-2 whitespace-pre-wrap">{problem.outputFormat}</div></div>)}
              {problem?.constraints && (<div className="space-y-1"><span className="text-xs font-semibold text-text-h uppercase tracking-wider">Constraints</span><div className="text-sm text-text bg-[#f3f3ef] rounded p-2 whitespace-pre-wrap">{problem.constraints}</div></div>)}
              {problem?.examples && (<div className="space-y-1"><span className="text-xs font-semibold text-text-h uppercase tracking-wider">Examples</span><div className="text-sm text-text bg-[#f3f3ef] rounded p-2 whitespace-pre-wrap">{problem.examples}</div></div>)}
            </CardContent>
          </Card>

          <Card>
            <CardHeader><CardTitle className="text-lg">Sample test cases</CardTitle></CardHeader>
            <CardContent>
              {testCases.length === 0 ? <EmptyState title="No sample test cases" description="Sample cases will appear here." /> : (
                <div className="space-y-2">
                  {testCases.map((tc, i) => (
                    <Card key={tc.id} className="p-3 border-l-2 border-l-accent/50">
                      <div className="text-xs font-semibold text-text-h mb-1">Example {i + 1}</div>
                      <div className="flex gap-3 text-xs">
                        <div className="flex-1"><span className="text-text/60 block mb-1">Input</span><div className="bg-[#f3f3ef] rounded p-1.5 text-text text-[11px] whitespace-pre-wrap break-all">{tc.input}</div></div>
                        <div className="flex-1"><span className="text-text/60 block mb-1">Expected output</span><div className="bg-[#f3f3ef] rounded p-1.5 text-text text-[11px] whitespace-pre-wrap break-all">{tc.expectedOutput}</div></div>
                      </div>
                    </Card>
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
                <div><CardTitle className="text-lg">Code editor</CardTitle><p className="text-xs text-text">{langKey}</p></div>
                <div className="flex gap-2">
                  <Select
                    value={languageId == null ? "" : String(languageId)}
                    onChange={(e) => setLanguageId(e.target.value === "" ? null : Number(e.target.value))}
                    options={supportedLangs.map((l) => ({ value: String(l.id), label: l.name || l.canonicalKey || String(l.id) }))}
                    className="w-44"
                  />
                </div>
              </div>
            </CardHeader>
            <CardContent className="p-0"><CodeEditor value={editorValue} language={monacoLang} onChange={setEditorValue} /></CardContent>
            <CardFooter className="pt-3 pb-2">
              <div className="flex gap-2">
                <Button variant="outline" onClick={handleReset} disabled={busy}><RefreshCw size={16} /> Reset Code</Button>
                <Button onClick={handleRun} loading={runLoading} disabled={busy || languageId == null}><Play size={18} /> Run Code</Button>
                <Button variant="primary" onClick={handleSubmit} loading={submitLoading} disabled={busy || languageId == null}><Send size={18} /> Submit Solution</Button>
              </div>
            </CardFooter>
          </Card>

          {(busy || output) && (
            <Card>
              <CardHeader>
                <div className="flex items-center gap-2">
                  {output?.type === "submit" ? <CheckCircle size={18} className="text-accent" /> : <Terminal size={18} className="text-text" />}
                  <CardTitle className="text-base">{output?.type === "submit" ? "Submission result" : "Run result"}</CardTitle>
                  {busy && <Spinner size={16} />}
                </div>
              </CardHeader>
              <CardContent>
                {busy && !output ? (
                  <div className="flex items-center gap-2 text-sm text-text/70"><Spinner size={16} /> {submitLoading ? "Judging against test cases…" : "Executing on Judge0…"}</div>
                ) : output?.error ? (
                  <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-red-700 text-sm whitespace-pre-wrap">{output.error}</div>
                ) : output ? (
                  <div className="space-y-2">
                    {output.verdict && (<div className="flex justify-between"><span className="text-xs text-text/60">Verdict</span><Badge variant={verdictColor(output.verdict)}>{output.verdict}</Badge></div>)}
                    {output.status && !output.verdict && (<div className="flex justify-between"><span className="text-xs text-text/60">Status</span><Badge variant={verdictColor(output.status)}>{output.status}</Badge></div>)}
                    {output.type === "submit" && output.totalTestCases != null && (
                      <div className="flex justify-between"><span className="text-xs text-text/60">Tests passed</span><span className="text-xs text-text">{output.passedTestCases ?? 0}/{output.totalTestCases}</span></div>
                    )}
                    {(output.executionTime != null || output.time != null) && (
                      <div className="flex justify-between items-center gap-1"><span className="text-xs text-text/60 flex items-center gap-1"><Clock size={12} /> Time</span><span className="text-xs text-text">{output.executionTime ?? output.time}s</span></div>
                    )}
                    {(output.memoryUsed != null || output.memory != null) && (
                      <div className="flex justify-between"><span className="text-xs text-text/60">Memory</span><span className="text-xs text-text">{output.memoryUsed ?? output.memory} KB</span></div>
                    )}
                    {/* Output console: actual results, not hardcoded */}
                    {output.type === "run" && (
                      <div className="space-y-2 mt-2">
                        <ConsoleBlock title="stdout" body={output.stdout} />
                        <ConsoleBlock title="stderr" body={output.stderr} tone="red" />
                        <ConsoleBlock title="compile output" body={output.compileOutput} tone="amber" />
                        {!output.stdout && !output.stderr && !output.compileOutput && <div className="text-xs text-text/60">No output.</div>}
                      </div>
                    )}
                    {output.type === "submit" && output.compilationOutput && <ConsoleBlock title="compilation error" body={output.compilationOutput} tone="amber" />}
                    {output.type === "submit" && output.stderr && <ConsoleBlock title="stderr" body={output.stderr} tone="red" />}
                    {output.type === "submit" && <div className="flex items-center gap-1 text-xs text-text/60"><XCircle size={12} /> Hidden test details are not revealed.</div>}
                  </div>
                ) : null}
              </CardContent>
            </Card>
          )}

          <div className="space-y-2">
            <span className="text-xs font-semibold text-text-h uppercase tracking-wider">Custom input</span>
            <textarea value={customInput} onChange={(e) => setCustomInput(e.target.value)} rows={3}
              className="w-full rounded-md border border-border bg-bg px-2 py-2 text-sm text-text-h focus:dc-focus focus:outline-none" placeholder="Enter custom input..." />
            <Button variant="outline" size="sm" onClick={handleRun} disabled={busy || languageId == null}><List size={16} /> Run with input</Button>
          </div>
        </div>
      </div>
    </div>
  );
}

function ConsoleBlock({ title, body, tone }) {
  if (body == null || body === "") return null;
  const toneCls = tone === "red" ? "text-red-700" : tone === "amber" ? "text-amber-700" : "text-text";
  return (
    <div>
      <span className="text-[10px] uppercase tracking-wider text-text/50 block mb-0.5">{title}</span>
      <pre className={`rounded bg-[#0f0f0f] p-2 text-[11px] overflow-x-auto whitespace-pre-wrap ${toneCls}`} style={{ color: tone === "red" ? "#fca5a5" : tone === "amber" ? "#fcd34d" : "#e5e7eb" }}>{body}</pre>
    </div>
  );
}



