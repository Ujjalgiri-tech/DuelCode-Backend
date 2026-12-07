import { useEffect, useRef, useCallback } from "react";
import MonacoEditor from "@monaco-editor/react";
import { useTheme } from "../../context/ThemeContext";

const LANGUAGE_MAP = {
  python: "python",
  java: "java",
  cpp: "cpp",
  javascript: "javascript",
  typescript: "typescript",
  csharp: "csharp",
  go: "go",
  rust: "rust",
  kotlin: "kotlin",
  swift: "swift",
  ruby: "ruby",
  php: "php",
  c: "c",
};

const MONACO_THEME = { light: "vs", dark: "vs-dark" };

export function CodeEditor({ value, language = "python", onChange, readOnly = false, height = "520px" }) {
  const { theme } = useTheme();
  const editorRef = useRef(null);
  const monacoRef = useRef(null);

  const editorDidMount = useCallback((editor, monaco) => {
    editorRef.current = editor;
    monacoRef.current = monaco;
  }, []);

  const formatCode = useCallback(() => {
    if (!editorRef.current) return;
    const action = editorRef.current.getAction("editor.action.formatDocument");
    if (action) action.run();
  }, []);

  const resetCode = useCallback((starter) => {
    if (editorRef.current) {
      editorRef.current.setValue(starter || "");
    }
  }, []);

  const getValue = useCallback(() => {
    return editorRef.current ? editorRef.current.getValue() : "";
  }, []);

  return (
    <div className="flex flex-col h-full border border-border rounded-xl bg-bg shadow-sm">
      <div className="flex items-center justify-between border-b border-border px-3 py-2 bg-[#f8f8f6]/60">
        <span className="text-xs font-medium text-text/70 uppercase tracking-wider">{language.toUpperCase()}</span>
        <div className="flex gap-1">
          <button
            onClick={formatCode}
            className="p-1.5 text-text/60 hover:text-text hover:bg-[#e7e5e4] rounded transition-colors"
            title="Format code"
          >
            <span className="text-xs">⌘K ⌘F</span>
          </button>
        </div>
      </div>
      <MonacoEditor
        width="100%"
        height={height}
        language={LANGUAGE_MAP[language] || language}
        theme={MONACO_THEME[theme]}
        value={value}
        onChange={onChange}
        editorDidMount={editorDidMount}
        loaderOptions={{
          paths: { vs: "https://unpkg.com/min-monaco-editor@0.24.0/min/vs" },
        }}
        options={{
          lineNumbers: "on",
          minimap: { enabled: false },
          fontSize: 14,
          fontFamily: '"Consolas", "Monaco", "Courier New", monospace',
          wordWrap: "on",
          automaticLayout: true,
          readOnly,
          scrollBeyondLastLine: false,
          tabSize: 2,
        }}
      />
    </div>
  );
}

export default CodeEditor;
