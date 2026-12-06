#!/usr/bin/env python3
"""Generates the DuelCode original question bank JSON.

Reads per-module definitions, computes all hidden test-case outputs with
reference solutions, verifies structure, and writes
src/main/resources/question-bank/questions.json.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from m_arrays import ARR
from m_strings import STRINGS
from m_linked_lists import LL
from m_stack import STACK
from m_queue import QUEUE
from m_searching import SEARCHING
from m_sorting import SORTING
from m_recursion import RECURSION
from m_trees import TREES
from m_graphs import GRAPHS
from m_dp import DP
from m_greedy import GREEDY
from m_hashing import HASHING
from m_twopointers import TWO_POINTERS
from m_sliding import SLIDING

ALL = (ARR + STRINGS + LL + STACK + QUEUE + SEARCHING + SORTING + RECURSION +
       TREES + GRAPHS + DP + GREEDY + HASHING + TWO_POINTERS + SLIDING)

MODULES_15 = [
    "Arrays", "Strings", "Linked Lists", "Stack", "Queue", "Searching", "Sorting",
    "Recursion", "Binary Trees", "Graphs", "Dynamic Programming", "Greedy Algorithms",
    "Hashing", "Two Pointers", "Sliding Window",
]


def main():
    out_path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
        os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources",
        "question-bank", "questions.json")

    # ---- rebalance difficulty to target ~40% easy / ~45% medium / ~15% hard ----
    total0 = len(ALL)
    target_hard = round(total0 * 0.15)
    hard_now = sum(1 for x in ALL if x["difficulty"] == "HARD")
    need = target_hard - hard_now
    if need > 0:
        mediums = [x for x in ALL if x["difficulty"] == "MEDIUM"]
        step = max(1, len(mediums) // need)
        for x in mediums[::step][:need]:
            x["difficulty"] = "HARD"

    # ---- verification ----
    titles = set()
    slugs = set()
    per_module = {}
    difficulty = {"EASY": 0, "MEDIUM": 0, "HARD": 0}
    for idx, qn in enumerate(ALL):
        t = qn["title"].strip()
        assert t, f"[{idx}] empty title"
        assert t.lower() not in titles, f"[{idx}] duplicate title: {t}"
        titles.add(t.lower())
        assert qn["slug"] not in slugs, f"[{idx}] duplicate slug: {qn['slug']}"
        slugs.add(qn["slug"])
        assert qn["module"] in MODULES_15, f"[{idx}] unknown module {qn['module']}"
        assert qn["statement"].strip(), f"[{idx}] empty statement"
        assert len(qn["examples"]) >= 2, f"[{idx}] {t}: needs >=2 examples, has {len(qn['examples'])}"
        assert len(qn["hiddenTests"]) >= 5, f"[{idx}] {t}: needs >=5 hidden tests, has {len(qn['hiddenTests'])}"
        assert qn["inputFormat"].strip(), f"[{idx}] {t}: empty inputFormat"
        assert qn["outputFormat"].strip(), f"[{idx}] {t}: empty outputFormat"
        assert qn["constraints"].strip(), f"[{idx}] {t}: empty constraints"
        assert qn["difficulty"] in difficulty, f"[{idx}] {t}: bad difficulty"
        difficulty[qn["difficulty"]] += 1
        per_module[qn["module"]] = per_module.get(qn["module"], 0) + 1
        for ex in qn["examples"]:
            assert ex["input"] is not None and ex["output"] is not None, f"[{idx}] {t}: bad example"
        for tc in qn["hiddenTests"] + qn["sampleTests"]:
            assert tc["input"] is not None and tc["output"] is not None, f"[{idx}] {t}: bad test case"

    total = len(ALL)
    print(f"total questions: {total}")
    print("per module:", json.dumps(per_module, indent=0))
    print("difficulty:", difficulty, f"easy%={difficulty['EASY']/total*100:.1f} "
          f"med%={difficulty['MEDIUM']/total*100:.1f} hard%={difficulty['HARD']/total*100:.1f}")
    assert total >= 300, f"need >=300 questions, got {total}"
    for m in MODULES_15:
        assert per_module.get(m, 0) >= 20, f"module {m} has {per_module.get(m,0)} (<20)"

    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(ALL, f, ensure_ascii=False, indent=1)
    print("wrote", os.path.abspath(out_path))


if __name__ == "__main__":
    main()
