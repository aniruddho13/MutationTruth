import { useState, Suspense } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
} from "recharts";
import { Download, RotateCcw } from "lucide-react";
import { Metrics, Code, launch } from "./Workspace";
import {
  data,
  pretty,
  short,
  pct,
  type Mutant,
  type Run,
  type Detail,
} from "./data";
export function filterMutants(ms: Mutant[], term: string, status: string) {
  return ms.filter(
    (m) =>
      (!status ||
        m.status === status ||
        m.analysis?.classification === status) &&
      [m.mutatedClass, m.mutatedMethod, m.mutator, m.test, m.id]
        .join(" ")
        .toLowerCase()
        .includes(term.toLowerCase()),
  );
}
function Explorer({ run }: { run: Detail }) {
  const [q, search] = useState(""),
    [status, filter] = useState(""),
    [sort, order] = useState("id"),
    [page, jump] = useState(0),
    [keys, select] = useState<string[]>([]);
  const go = useNavigate();
  const rows = filterMutants(run.mutants, q, status).sort((a: any, b: any) =>
    String(a[sort]).localeCompare(String(b[sort]), undefined, {
      numeric: true,
    }),
  );
  return (
    <article className="space-y-5">
      <div className="actions">
        <input
          className="max-w-60"
          placeholder="Search mutants or tests"
          value={q}
          onChange={(e) => {
            jump(0);
            search(e.target.value);
          }}
        />
        <select
          aria-label="Filter status"
          value={status}
          onChange={(e) => {
            jump(0);
            filter(e.target.value);
          }}
        >
          <option value="">All results</option>
          {Array.from(
            new Set(
              run.mutants.flatMap((m) => [
                m.status,
                m.analysis?.classification,
              ]),
            ),
          )
            .filter(Boolean)
            .map((x) => (
              <option value={x} key={x}>
                {pretty(x)}
              </option>
            ))}
        </select>
        <select aria-label="Sort" onChange={(e) => order(e.target.value)}>
          {["id", "line", "mutator", "status", "mutatedMethod"].map((x) => (
            <option key={x} value={x}>
              Sort by {x}
            </option>
          ))}
        </select>
        <button
          className="btn"
          disabled={!keys.length || keys.length > 20}
          onClick={() => launch({ ...run.config, replayOf: run.id, keys }, go)}
        >
          Replay {keys.length} selected
        </button>
      </div>
      <div className="scroll">
        <table>
          <thead>
            <tr>
              {[
                "ID",
                "Location",
                "PIT",
                "Assessment",
                "Pairs",
                "Original fail",
                "Mutant fail",
                "95% CI for A",
                "Time (ms)",
              ].map((x) => (
                <th key={x}>{x}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.slice(page * 10, page * 10 + 10).map((m) => (
              <tr key={m.id}>
                <td>
                  <input
                    aria-label={"Select " + m.id}
                    type="checkbox"
                    disabled={!m.test || !m.mutantHash}
                    checked={keys.includes(m.key)}
                    onChange={(e) =>
                      select(
                        e.target.checked
                          ? [...keys, m.key]
                          : keys.filter((x) => x !== m.key),
                      )
                    }
                  />{" "}
                  #{m.id}
                </td>
                <td>
                  <Link
                    className="link"
                    to={"/investigate/" + run.id + "/" + m.id}
                  >
                    {short(m.mutatedClass)}.{m.mutatedMethod} · {m.line}
                  </Link>
                  <details>
                    <summary>{short(m.mutator)}</summary>
                    <p>{m.description}</p>
                    <p>{m.killingTest || "No killing test"}</p>
                  </details>
                </td>
                <td>{m.status}</td>
                <td>{pretty(m.analysis?.classification || "pending")}</td>
                <td>{m.analysis?.n ?? 0}</td>
                <td>{pct(m.analysis?.originalRate)}</td>
                <td>{pct(m.analysis?.mutantRate)}</td>
                <td>{m.analysis?.onlyCI?.join(" – ") || "N/A"}</td>
                <td>{m.analysis?.wallMs || "N/A"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="actions">
        <button disabled={!page} onClick={() => jump(page - 1)}>
          Previous
        </button>
        {rows.length} results · page {page + 1}
        <button
          disabled={rows.length <= (page + 1) * 10}
          onClick={() => jump(page + 1)}
        >
          Next
        </button>
      </div>
    </article>
  );
}
function Inspector({ run, m }: { run: Detail; m: Mutant }) {
  const go = useNavigate(),
    [cell, setCell] = useState("");
  const a = m.analysis,
    rows = run.pairs.filter(
      (x) => x.key === m.key && (!cell || x.cell === cell),
    );
  return (
    <>
      <article className="space-y-4">
        <div className="heading">
          <select
            aria-label="Select mutant"
            value={m.id}
            onChange={(e) =>
              go("/investigate/" + run.id + "/" + e.target.value)
            }
          >
            {run.mutants.map((x) => (
              <option key={x.id} value={x.id}>
                #{x.id} · {x.mutatedMethod} · L{x.line} · {short(x.mutator)}
              </option>
            ))}
          </select>
          <div className="actions">
            <button
              className="btn"
              disabled={!m.test || !m.mutantHash}
              onClick={() =>
                launch({ ...run.config, replayOf: run.id, keys: [m.key] }, go)
              }
            >
              <RotateCcw />
              Replay mutant
            </button>
            <a href={"/api/reports/" + run.id + "/pdf?mutant=" + m.id}>PDF</a>
          </div>
        </div>
        <h2>
          {m.mutatedClass}.{m.mutatedMethod}
        </h2>
        <p>
          PIT {m.status} · {m.description} ·{" "}
          {m.test || "No supported test selector"}
        </p>
        <details>
          <summary>Mutation identity and bytecode</summary>
          <pre>
            {m.methodDescription} · indexes {m.indexes.join(", ")}
            {"\n"}
            {m.mutator}
            {"\n"}Original {m.originalHash}
            {"\n"}Mutant {m.mutantHash || "Unavailable"}
          </pre>
          {m.mutantCode && (
            <>
              <p>Original and mutant · javap disassembly</p>
              <Suspense fallback={<p>Loading comparison…</p>}>
                <Code original={m.originalCode} modified={m.mutantCode} />
              </Suspense>
            </>
          )}
          <pre>
            {m.source?.split("\n").map((line, i) => (
              <div key={i} className={i + 1 === m.line ? "changed" : ""}>
                {i + 1} {line}
              </div>
            ))}
          </pre>
        </details>
      </article>
      {a && (
        <>
          <div className="grid lg:grid-cols-2 gap-5">
            <article className="space-y-4">
              <h3>Evidence assessment</h3>
              <span className="tag">{pretty(a.classification)}</span>
              <p>{a.reason}</p>
              <p>
                {a.shared} exact shared fingerprints.{" "}
                {a.differenceFlag
                  ? "Consistent mutant-only differences observed. "
                  : ""}
                {a.environmentFlag ? "Environmental signals present." : ""}
              </p>
              <p>
                Exact paired p = {a.pValue ?? "N/A"} · Adjusted p ={" "}
                {a.adjustedP ?? "N/A"}. {a.warning}. A signature match alone
                cannot prove a shared cause.
              </p>
            </article>
            <article>
              <h3>Paired outcomes</h3>
              <div className="matrix">
                {Object.entries({
                  A: "Pass / Fail",
                  C: "Pass / Pass",
                  B: "Fail / Fail",
                  D: "Fail / Pass",
                  X: "Excluded",
                }).map(([c, text]) => (
                  <button
                    key={c}
                    className={cell === c ? "chosen" : ""}
                    onClick={() => setCell(cell === c ? "" : c)}
                  >
                    <strong>{a.cells[c]}</strong> {c} · {text}
                  </button>
                ))}
              </div>
              <p>Original / mutant · Select a cell to filter trials.</p>
            </article>
          </div>
          <Metrics
            items={{
              "Original failures": pct(a.originalRate),
              "Mutant failures": pct(a.mutantRate),
              "Difference (pp)": a.difference,
              "A · 95% CI": a.onlyCI?.join("–"),
              "Overhead vs pair 1": pct(a.overhead),
            }}
          />
        </>
      )}
      <article>
        <h3>
          Paired evidence · {run.config.mode} · seed {run.config.seed}
        </h3>
        {rows.length === 0 && <p>No pairs for this selection.</p>}
        {rows.map((p) => (
          <details key={p.iteration}>
            <summary>
              #{p.iteration} {p.original.outcome} / {p.mutant.outcome} ·{p.cell}{" "}
              · {p.condition}
              {m.test.endsWith("#testPassBoundary") ? " · marks = 40" : ""}
            </summary>
            <p>{p.original_first ? "Original" : "Mutant"} first</p>
            <div className="grid md:grid-cols-2 gap-3">
              {["original", "mutant"].map((k) => (
                <div key={k} className="min-w-0">
                  <h3>
                    {k} · {p[k].wallMs} ms
                  </h3>
                  <pre>
                    {p[k].timestamp}
                    {"\n"}Loaded {p[k].loaded || "unverified"}
                    {"\n"}
                    {JSON.stringify(p[k].fingerprint, null, 2)}
                    {"\n"}
                    {p[k].trace || p[k].message}
                  </pre>
                </div>
              ))}
            </div>
            {a?.matches
              .filter((x: any) => x.iteration === p.iteration)
              .map((x: any) => (
                <p key={x.iteration}>
                  Exact match {String(x.exact)} · token similarity{" "}
                  {x.tokens ?? "N/A"} · frame similarity {x.frames ?? "N/A"}
                </p>
              ))}
          </details>
        ))}
      </article>
    </>
  );
}
function Analytics({ run, runs }: { run: Detail; runs: Run[] }) {
  const dist = Array.from(
    new Set(run.mutants.map((x) => short(x.mutator))),
  ).map((op) => {
    const l = run.mutants.filter(
      (m) =>
        short(m.mutator) === op && ["KILLED", "SURVIVED"].includes(m.status),
    );
    return {
      op: op.replace("Mutator", ""),
      rate: l.length
        ? (100 * l.filter((m) => m.status === "KILLED").length) / l.length
        : null,
    };
  });
  const failures = run.pairs.flatMap((p) =>
    [p.original, p.mutant]
      .filter((x) => x.fingerprint)
      .map(() => p.test + " · " + p.key.slice(0, 8)),
  );
  return (
    <>
      <Metrics
        items={{
          "PIT score": pct(run.pit_score),
          Eligible: run.summary?.eligible,
          "Observed kills": pct(run.summary?.observed),
          Supported: pct(run.summary?.supported),
          "Replay coverage": pct(run.summary?.replayCoverage),
          "Unresolved kills": run.summary?.unresolved,
        }}
      />
      <article>
        <h3>Kill rate by operator</h3>
        <ResponsiveContainer width="100%" height={300}>
          <BarChart layout="vertical" data={dist}>
            <XAxis type="number" domain={[0, 100]} />
            <YAxis type="category" width={170} dataKey="op" />
            <Bar fill="#3982fa" dataKey="rate" />
            <Tooltip />
          </BarChart>
        </ResponsiveContainer>
      </article>
      <article>
        <h3>Experiment comparison</h3>
        <div className="scroll">
          <table>
            <thead>
              <tr>
                {[
                  "ID",
                  "Condition",
                  "Repetitions",
                  "PIT",
                  "Supported",
                  "Suspected",
                  "Duration (s)",
                ].map((x) => (
                  <th key={x}>{x}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {runs
                .filter((r) => r.summary)
                .map((r) => (
                  <tr key={r.id}>
                    <td>#{r.id}</td>
                    <td>{r.config.mode}</td>
                    <td>{r.config.repetitions}</td>
                    <td>{pct(r.pit_score)}</td>
                    <td>{pct(r.summary.supported)}</td>
                    <td>{pct(r.summary.suspected)}</td>
                    <td>
                      {r.ended &&
                        (
                          (Date.parse(r.ended) - Date.parse(r.created)) /
                          1000
                        ).toFixed(1)}
                    </td>
                  </tr>
                ))}
            </tbody>
          </table>
        </div>
      </article>
      <article>
        <h3>Failure clusters · exploratory</h3>
        {run.clusters?.length ? (
          run.clusters.map((c: any) => (
            <details key={c.id}>
              <summary>
                Group {c.id} · {c.count} observations
              </summary>
              <p>{c.representative}</p>
              <pre>
                {Array.from(
                  new Set(c.members.map((i: number) => failures[i])),
                ).join("\n")}
              </pre>
            </details>
          ))
        ) : (
          <p>Insufficient similar failures to form a group.</p>
        )}
      </article>
    </>
  );
}
export function Evidence({
  view,
  run,
  runs,
  mutantId,
}: {
  view: string;
  run: Detail;
  runs: Run[];
  mutantId: number;
}) {
  const [compare, setCompare] = useState(""),
    prefs = data("/settings");
  if (view === "reports")
    return (
      <article className="space-y-6">
        <h2>Export evidence</h2>
        <p>
          Run #{run.id} · {run.name} · {run.completed} recorded pairs. The
          workbook separates PIT results, flaky tests, injected conditions and
          assessments.
        </p>
        <label>
          Comparison for PDF, Excel and JSON
          <select value={compare} onChange={(e) => setCompare(e.target.value)}>
            <option value="">Single experiment</option>
            {runs
              .filter((x) => x.id !== run.id && x.summary)
              .map((x) => (
                <option value={x.id} key={x.id}>
                  #{x.id} {x.name} · {x.config.mode}
                </option>
              ))}
          </select>
        </label>
        <div className="actions">
          {["pdf", "xlsx", "csv", "json"].map((fmt) => (
            <a
              className={
                "btn " +
                ((prefs.data?.format || "pdf") === fmt ? "" : "secondary")
              }
              href={
                "/api/reports/" +
                run.id +
                "/" +
                fmt +
                (compare ? "?compare=" + compare : "")
              }
              key={fmt}
            >
              <Download />
              {fmt.toUpperCase()}
            </a>
          ))}
        </div>
      </article>
    );
  if (!run.mutants.length)
    return (
      <Link className="link" to={"/monitor/" + run.id}>
        No mutation report yet. Check the monitor →
      </Link>
    );
  if (view === "analytics") return <Analytics run={run} runs={runs} />;
  if (view === "mutants") return <Explorer run={run} />;
  if (view === "flaky")
    return (
      <article>
        <h3>Original execution timelines</h3>
        <p>
          Green indicates pass, red indicates failure and gray indicates a
          missing observation.
        </p>
        {run.mutants
          .filter((m) => m.analysis?.n)
          .map((m) => {
            const rows = run.pairs
              .filter((p) => p.key === m.key)
              .map((p) => p.original);
            return (
              <section className="mt-6 space-y-2" key={m.id}>
                <Link
                  className="link"
                  to={"/investigate/" + run.id + "/" + m.id}
                >
                  #{m.id} · {m.test}
                </Link>
                <p>
                  {m.analysis.flaky ? "Variable" : "No variation observed"} ·{" "}
                  {rows.length} executions ·{" "}
                  {rows.filter((x) => x.outcome === "PASS").length} passed ·{" "}
                  {rows.filter((x) => x.outcome === "FAIL").length} failed ·{" "}
                  {pct(m.analysis.originalRate)} failure rate · SD{" "}
                  {m.analysis.originalSD} ms
                </p>
                <div className="flex flex-wrap gap-1">
                  {rows.map((x, i) => (
                    <span
                      key={i}
                      className={"trial " + x.outcome}
                      title={
                        "#" + (i + 1) + " " + x.outcome + " " + x.wallMs + " ms"
                      }
                    />
                  ))}
                </div>
                <p>
                  {[
                    ...new Set(rows.map((x) => x.exception).filter(Boolean)),
                  ].join(", ")}
                </p>
              </section>
            );
          })}
      </article>
    );
  const m = run.mutants.find((x) => x.id === mutantId) || run.mutants[0];
  return <Inspector run={run} key={m.id} m={m} />;
}
