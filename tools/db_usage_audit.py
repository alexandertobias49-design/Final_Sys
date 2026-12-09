#!/usr/bin/env python3
"""Read-only audit: which schema tables/columns are referenced by the app code.

Usage: python3 tools/db_usage_audit.py
"""
import os
import re
import sys
from collections import OrderedDict

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCHEMA = os.path.join(ROOT, "database", "01_schema.sql")
SRC_DIRS = [os.path.join(ROOT, "src", "main", "java"),
            os.path.join(ROOT, "src", "main", "resources")]
EXTS = (".java", ".fxml", ".sql", ".properties")


def load_sources():
    files = []
    for base in SRC_DIRS:
        for dirpath, _dirs, names in os.walk(base):
            for n in names:
                if n.endswith(EXTS):
                    files.append(os.path.join(dirpath, n))
    return files


def parse_schema():
    with open(SCHEMA, encoding="utf-8") as fh:
        text = fh.read()
    tables = OrderedDict()
    for m in re.finditer(r"CREATE TABLE IF NOT EXISTS (\w+) \((.*?)\n\) ENGINE", text, re.S):
        name, body = m.group(1), m.group(2)
        cols = []
        for line in body.splitlines():
            line = line.strip().rstrip(",")
            if not line:
                continue
            if re.match(r"(PRIMARY KEY|UNIQUE KEY|KEY|CONSTRAINT|FOREIGN KEY|INDEX)", line, re.I):
                continue
            cm = re.match(r"(\w+)\s+[A-Z]", line)
            if cm:
                cols.append(cm.group(1))
        tables[name] = cols
    view = None
    vm = re.search(r"CREATE OR REPLACE VIEW (\w+) AS\s+SELECT(.*?)\nFROM", text, re.S)
    if vm:
        cols = []
        for line in vm.group(2).splitlines():
            line = line.strip().rstrip(",")
            am = re.search(r"\bAS\s+(\w+)$", line)
            if am:
                cols.append(am.group(1))
                continue
            if line.startswith("r.") or line.startswith("u.") or line.startswith("ro.") \
                    or line.startswith("rv.") or line.startswith("c.") or line.startswith("cr.") \
                    or line.startswith("er."):
                cols.append(line.split(".")[-1])
        view = (vm.group(1), cols)
    return tables, view


def main():
    sources = load_sources()
    tables, view = parse_schema()
    blobs = {}
    for path in sources:
        with open(path, encoding="utf-8", errors="replace") as fh:
            blobs[path] = fh.read()

    def hits(word, sql_only=False):
        pat = re.compile(r"\b" + re.escape(word) + r"\b", re.I)
        found = []
        for path, text in blobs.items():
            if sql_only:
                # only look at SQL statements in quoted strings
                for s in re.findall(r'"(?:[^"\\]|\\.)*"', text):
                    if pat.search(s):
                        found.append(path)
                        break
            elif pat.search(text):
                found.append(path)
        return found

    print("=" * 78)
    print("TABLE USAGE (SQL keyword + table name)")
    print("=" * 78)
    unused_tables = []
    for t in tables:
        sql = re.compile(r"\b(FROM|JOIN|INTO|UPDATE|TABLE)\s+`?" + re.escape(t) + r"\b", re.I)
        refs = [p for p, txt in blobs.items() if sql.search(txt)]
        status = "USED" if refs else "NOT REFERENCED"
        if not refs:
            unused_tables.append(t)
        print(f"  {t:26s} {status:16s} {len(refs):3d} file(s)")
    if view:
        refs = [p for p, txt in blobs.items() if view[0] in txt]
        print(f"  {view[0]:26s} {'USED' if refs else 'NOT REFERENCED':16s} {len(refs):3d} file(s)")

    print()
    print("=" * 78)
    print("COLUMN USAGE (word match in java/fxml/sql/resources)")
    print("=" * 78)
    unused_cols = {}
    for t, cols in tables.items():
        print(f"\n-- {t}")
        for c in cols:
            f = hits(c)
            if not f:
                unused_cols.setdefault(t, []).append(c)
            print(f"   {c:28s} {'USED' if f else 'NO MATCH':8s} {len(f):3d} file(s)")
    if view:
        print(f"\n-- {view[0]} (view columns)")
        for c in view[1]:
            f = hits(c)
            if not f:
                unused_cols.setdefault(view[0], []).append(c)
            print(f"   {c:28s} {'USED' if f else 'NO MATCH':8s} {len(f):3d} file(s)")

    print()
    print("=" * 78)
    print("SUMMARY")
    print("=" * 78)
    print(f"tables: {len(tables)} (+1 view), not referenced: {unused_tables or 'none'}")
    if unused_cols:
        for t, cols in unused_cols.items():
            print(f"  {t}: no match for {', '.join(cols)}")
    else:
        print("  every column matched at least once")
    return 0


if __name__ == "__main__":
    sys.exit(main())
