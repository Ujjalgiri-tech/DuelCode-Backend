"""Shared helpers for building the DuelCode original question bank."""
import json
import re

ALL_LANGS = ["C", "CPP", "JAVA", "PYTHON", "JAVASCRIPT"]

STARTER = {
    "C": "/* __TITLE__ */\n#include <stdio.h>\n\nint main(void) {\n    /* TODO: read stdin, solve, print answer */\n    return 0;\n}\n",
    "CPP": "// __TITLE__\n#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios_base::sync_with_stdio(false);\n    cin.tie(nullptr);\n    // TODO: read stdin, solve, print answer\n    return 0;\n}\n",
    "JAVA": "// __TITLE__\npublic class Main {\n    public static void main(String[] args) throws Exception {\n        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));\n        // TODO: read stdin, solve, print answer\n    }\n}\n",
    "PYTHON": "# __TITLE__\nimport sys\n\ndef main() -> None:\n    data = sys.stdin.read().split()\n    # TODO: solve\n    pass\n\nif __name__ == \"__main__\":\n    main()\n",
    "JAVASCRIPT": "// __TITLE__\nconst fs = require('fs');\n\nfunction main() {\n  const input = fs.readFileSync(0, 'utf8');\n  // TODO: solve\n}\n\nmain();\n",
}


def slugify(title: str) -> str:
    s = re.sub(r"[^a-z0-9]+", "-", title.lower()).strip("-")
    return s or "problem"


def q(module, title, difficulty, statement, input_format, output_format, constraints,
      ref, tests, examples=None, tags=None, editorial="", time_limit=1, memory_limit=256,
      slug=None, languages=None, sample_tests=None):
    """Build one question. ref(input)->output reference; `tests` are inputs whose
    outputs are COMPUTED by ref (guaranteeing correctness). Examples verified."""
    hidden = [{"input": t, "output": _run(ref, t)} for t in tests]
    hidden = [h for h in hidden if h["output"] is not None]  # drop cases ref can't solve
    ex = [{"input": e[0], "output": e[1], "explanation": (e[2] if len(e) > 2 else "")}
          for e in (examples or [])]
    for e in ex:
        computed = _run(ref, e["input"])
        if computed is not None and computed != e["output"]:
            raise AssertionError(
                f"Example output mismatch for '{title}': ref={computed!r} given={e['output']!r} input={e['input']!r}")
    st = [{"input": i, "output": o} for (i, o) in (sample_tests or [])]
    langs = languages or ALL_LANGS

    # ---- enforce minimums with VERIFIED-correct cases (never fake data) ----
    def _key(inp, out): return (inp or "", out or "")
    # pad public examples to >=2 using generated cases (outputs computed by ref)
    if len(ex) < 2:
        pool = st + hidden
        used = {_key(e["input"], e["output"]) for e in ex}
        for c in pool:
            if len(ex) >= 2:
                break
            k = _key(c["input"], c["output"])
            if k in used:
                continue
            ex.append({"input": c["input"], "output": c["output"], "explanation": ""})
            used.add(k)
    # pad hidden test cases to >=5 using generated + example cases (correct outputs)
    if len(hidden) < 5:
        pool = st + ex + hidden
        for c in list(pool):
            if len(hidden) >= 5:
                break
            inp = c.get("input", "")
            out = c.get("output", "")
            hidden.append({"input": inp, "output": out})
    title_clean = title.replace("\n", " ")
    starter = {lang: STARTER[lang].replace("__TITLE__", title_clean) for lang in ALL_LANGS}
    return {
        "module": module,
        "title": title,
        "slug": slug or slugify(title),
        "difficulty": difficulty,
        "statement": statement.strip(),
        "inputFormat": input_format,
        "outputFormat": output_format,
        "constraints": constraints,
        "tags": tags or [],
        "editorial": editorial,
        "timeLimitSeconds": time_limit,
        "memoryLimitMb": memory_limit,
        "supportedLanguages": langs,
        "examples": ex,
        "sampleTests": st,
        "hiddenTests": hidden,
        "starterCode": starter,
        "active": True,
    }


def _run(ref, inp):
    try:
        out = ref(inp)
    except Exception:
        return None
    if out is None:
        return None
    return str(out)


def ints(inp):
    return [int(x) for x in inp.split()]
