import { useEffect, useState, lazy, Suspense } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import {
  BarChart,
  Bar,
  LineChart,
  Line,
  ResponsiveContainer,
  PieChart,
  Pie,
  Tooltip,
  XAxis,
  YAxis,
  CartesianGrid,
} from "recharts";
import {
  FlaskConical,
  Play,
  Plus,
  Archive,
  Trash2,
  RotateCcw,
  ArrowUpRight,
} from "lucide-react";
import {
  api,
  data,
  defaults,
  error,
  labels,
  notify,
  pct,
  pretty,
  refresh,
  type Project,
  type Run,
  type Detail,
  type Config,
} from "./data";
export const Code = lazy(() => import("./Code"));
export function Metrics({ items }: { items: Record<string, any> }) {
  return (
    <div className="metrics">
      {Object.entries(items).map(([k, v]) => (
        <article key={k}>
          <p>{k}</p>
          <strong>{v ?? "N/A"}</strong>
        </article>
      ))}
    </div>
  );
}
export function Dashboard({ runs }: { runs: Run[] }) {
  const { data: d, isError } = data("/dashboard", true, 8000);
  if (isError)
    return (
      <article>Dashboard unavailable. Check the analysis service.</article>
    );
  if (!d) return <div className="skeleton" />;
  const trend = runs
    .filter((r) => r.summary)
    .slice(0, 15)
    .reverse()
    .map((r) => ({ ...r.summary, id: "#" + r.id }));
  const dist = [
    { name: "Killed", value: d.killed, fill: "#458aff" },
    { name: "Survived", value: d.survived, fill: "#9677ff" },
    { name: "Uncovered", value: d.uncovered, fill: "#f4aa39" },
    {
      name: "Other",
      value: d.total - d.killed - d.survived - d.uncovered,
      fill: "#8295ac",
    },
  ];
  return (
    <>
      <Metrics
        items={{
          Projects: d.projects,
          "Test cases": d.tests,
          "PIT mutants": d.total,
          "PIT kills": d.killed,
          "Strong support": d.strong,
          "Flaky tests": d.flaky,
        }}
      />
      {!d.total ? (
        <article className="space-y-4">
          <FlaskConical />
          <h2>Start your first experiment</h2>
          <p>Pick a sample project to generate real JUnit and PIT results.</p>
          <Link to="/projects" className="btn">
            Choose project
          </Link>
        </article>
      ) : (
        <>
          <div className="grid lg:grid-cols-2 gap-5">
            <article>
              <h3>Mutation distribution</h3>
              <div className="flex items-center">
                <div className="w-1/2">
                  <ResponsiveContainer width="100%" height={210}>
                    <PieChart>
                      <Pie
                        isAnimationActive={false}
                        data={dist}
                        dataKey="value"
                        innerRadius="62%"
                        outerRadius="88%"
                        stroke="none"
                      />
                      <Tooltip />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
                <div className="grow">
                  {dist.map((s) => (
                    <div key={s.name} className="stat">
                      <span style={{ color: s.fill }}>●</span> {s.name}
                      <b className="ml-auto">{s.value}</b>
                    </div>
                  ))}
                </div>
              </div>
            </article>
            <article>
              <h3>Reliability by experiment</h3>
              <p>Conclusive PIT kills only</p>
              <ResponsiveContainer width="100%" height={190}>
                <LineChart data={trend}>
                  <CartesianGrid vertical={false} stroke="#61779a33" />
                  <XAxis dataKey="id" />
                  <YAxis domain={[0, 100]} width={42} unit="%" />
                  <Line
                    isAnimationActive={false}
                    dataKey="reliability"
                    stroke="#13c9bb"
                    strokeWidth={3}
                    dot={{ r: 5 }}
                  />
                  <Tooltip />
                </LineChart>
              </ResponsiveContainer>
            </article>
          </div>
          <Metrics
            items={{
              "Observed kills": pct(d.scores.observed),
              "Evidence supported": pct(d.scores.supported),
              "Kill reliability": pct(d.scores.reliability),
              "Replay coverage": pct(d.scores.replayCoverage),
              "Unresolved kills": d.scores.unresolved,
              "Suspected false": d.suspected,
              "Suspicion rate": pct(d.scores.suspected),
              Inconclusive: d.inconclusive,
              "Active jobs": d.active,
              "Mean time (s)": d.seconds,
            }}
          />
          <p>
            Totals count mutants per completed run. Eligible population of{" "}
            {d.scores.eligible} includes killed and survived mutants. N/A
            indicates no denominator.
          </p>
          <div className="grid lg:grid-cols-2 gap-5">
            <article>
              <h3>Replay assessments</h3>
              <ResponsiveContainer width="100%" height={175}>
                <BarChart
                  data={[
                    { name: "Strong", value: d.strong, fill: "#10b981" },
                    { name: "Suspected", value: d.suspected, fill: "#ef4444" },
                    {
                      name: "Inconclusive",
                      value: d.inconclusive,
                      fill: "#f5ab40",
                    },
                  ]}
                >
                  <Bar dataKey="value" radius={[5, 5, 0, 0]} />
                  <XAxis dataKey="name" />
                  <Tooltip />
                </BarChart>
              </ResponsiveContainer>
            </article>
            <article>
              <h3>Unstable and suspicious results</h3>
              {d.flags.length ? (
                d.flags.map((f: any, i: number) => (
                  <Link key={i} className="stat" to={"/investigate/" + f.id}>
                    #{f.id} {f.test}
                    <b>{pct(f.statistics.originalRate)}</b>
                  </Link>
                ))
              ) : (
                <p>No flags in completed runs.</p>
              )}
            </article>
          </div>
        </>
      )}
      <HistoryList runs={runs.slice(0, 5)} />
    </>
  );
}
export function HistoryList({ runs }: { runs: Run[] }) {
  return (
    <article>
      <h3>Experiment history</h3>
      {!runs.length ? (
        <p>No runs yet.</p>
      ) : (
        <div className="scroll">
          <table>
            <thead>
              <tr>
                {[
                  "Project",
                  "Condition",
                  "State",
                  "Pairs",
                  "PIT score",
                  "Supported",
                  "Actions",
                ].map((x) => (
                  <th key={x}>{x}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {runs.map((r) => (
                <tr key={r.id}>
                  <td>
                    <Link className="link" to={"/monitor/" + r.id}>
                      #{r.id} {r.name}
                    </Link>
                    <p>{new Date(r.created).toLocaleString()}</p>
                  </td>
                  <td>{r.config.mode}</td>
                  <td>
                    <span className="tag">{pretty(r.state)}</span>
                  </td>
                  <td>
                    {r.completed} / {r.planned}
                  </td>
                  <td>{pct(r.pit_score)}</td>
                  <td>{pct(r.summary?.supported)}</td>
                  <td>
                    <Link
                      aria-label="Reproduce"
                      title="Reproduce settings"
                      to={"/lab?copy=" + r.id}
                    >
                      <RotateCcw />
                    </Link>

                    <Link
                      title="Inspect"
                      aria-label="Inspect"
                      to={"/investigate/" + r.id}
                    >
                      <ArrowUpRight />
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </article>
  );
}
export function Projects({ runs }: { runs: Run[] }) {
  const projects = data<Project[]>("/projects"),
    health = data("/health");
  const [name, setName] = useState(""),
    [sample, pick] = useState("grade");
  const go = useNavigate();
  return (
    <>
      <article>
        <h3>Create a project</h3>
        <form
          className="flex flex-wrap gap-4 items-end"
          onSubmit={async (e) => {
            e.preventDefault();
            try {
              const r = await api.post("/projects", { name, sample });
              await refresh();
              go("/lab?project=" + r.data.id);
            } catch (e) {
              error(e);
            }
          }}
        >
          <label className="grow">
            Project name
            <input
              value={name}
              required
              maxLength={90}
              placeholder="Boundary study"
              onChange={(e) => setName(e.target.value)}
            />
          </label>
          <label className="grow">
            Java project
            <select value={sample} onChange={(e) => pick(e.target.value)}>
              {health.data?.worker.samples.map((s: string) => (
                <option key={s} value={s}>
                  {labels[s]}
                </option>
              ))}
            </select>
          </label>
          <button className="btn" disabled={!health.data}>
            <Plus />
            Create project
          </button>
        </form>
      </article>
      {projects.data?.map((p) => (
        <article key={p.id}>
          <div className="heading">
            <div>
              <h3>
                {p.name} {p.archived ? "· Archived" : ""}
              </h3>
              <p>{labels[p.sample]}</p>
            </div>
            <div className="actions">
              {!p.archived && (
                <Link className="btn" to={"/lab?project=" + p.id}>
                  Open lab
                </Link>
              )}
              <button
                onClick={async () => {
                  await api.patch(
                    "/projects/" + p.id + "?archived=" + !p.archived,
                  );
                  refresh();
                }}
              >
                <Archive />
                {p.archived ? "Restore" : "Archive"}
              </button>
              <button
                title="Delete project"
                onClick={async () => {
                  if (
                    confirm("Delete " + p.name + " and all its experiments?")
                  ) {
                    await api.delete("/projects/" + p.id, {
                      params: { confirm: p.name },
                    });
                    refresh();
                  }
                }}
              >
                <Trash2 />
              </button>
            </div>
          </div>
          <details>
            <summary>Previous experiments</summary>
            <HistoryList runs={runs.filter((r) => r.project_id === p.id)} />
          </details>
        </article>
      ))}
    </>
  );
}
export function ConfigFields({
  cfg,
  set,
  lab = false,
}: {
  cfg: any;
  set: (x: any) => void;
  lab?: boolean;
}) {
  const health = data("/health");
  const numeric = (k: string, title: string, min: number, max: number) => (
    <label>
      {title}
      <input
        type="number"
        min={min}
        max={max}
        required
        value={cfg[k] ?? ""}
        onChange={(e) =>
          set({
            ...cfg,
            [k]: e.target.value ? Number(e.target.value) : undefined,
          })
        }
      />
    </label>
  );
  return (
    <>
      <div className="grid grid-cols-2 gap-4">
        {numeric("repetitions", "Pairs per mutant", 1, 100)}
        {numeric("budget", "Mutant budget", 1, 20)}
        {numeric("timeout", "Timeout (s)", 1, 60)}
        {numeric("minimum", "Minimum pairs", 3, 100)}
        {lab && (
          <>
            {numeric("seed", "Random seed", 0, 2147483647)}
            <label>
              Condition
              <select
                value={cfg.mode}
                onChange={(e) => set({ ...cfg, mode: e.target.value })}
              >
                {health.data?.worker.modes.map((m: string) => (
                  <option key={m}>{m}</option>
                ))}
              </select>
            </label>
          </>
        )}
      </div>
      {lab && !["stable", "genuine"].includes(cfg.mode) && (
        <label className="warn">
          Controlled simulation · {cfg.probability}%
          <input
            type="range"
            step={5}
            min={0}
            max={50}
            value={cfg.probability}
            onChange={(e) => set({ ...cfg, probability: +e.target.value })}
          />
        </label>
      )}
      <details>
        <summary>Mutation operators · {cfg.operators.join(", ")}</summary>
        {health.data?.worker.operators.map((op: string) => (
          <label className="check" key={op}>
            <input
              type="checkbox"
              checked={cfg.operators.includes(op)}
              onChange={(e) => {
                const ops = cfg.operators.filter(
                  (x: string) => x !== op && x !== "DEFAULTS",
                );
                if (e.target.checked) ops.push(op);
                set({
                  ...cfg,
                  operators:
                    !ops.length || op === "DEFAULTS" ? ["DEFAULTS"] : ops,
                });
              }}
            />
            {op}
          </label>
        ))}
      </details>
    </>
  );
}
export async function launch(config: Config, go: (s: string) => void) {
  try {
    const r = await api.post("/experiments", config);
    await refresh();
    go("/monitor/" + r.data.id);
  } catch (e) {
    error(e);
  }
}
export function Lab() {
  const [params] = useSearchParams(),
    go = useNavigate();
  const projects = data<Project[]>("/projects"),
    settings = data("/settings"),
    copy = data<Detail>(
      "/experiments/" + params.get("copy"),
      !!params.get("copy"),
    );
  const [cfg, set] = useState<Config>(defaults),
    [file, pick] = useState("");
  const active = projects.data?.filter((p) => !p.archived);
  const project = active?.find((x) => x.id === cfg.projectId);
  const source = data("/source-files/" + project?.sample, !!project);
  useEffect(() => {
    if (!projects.data || !settings.data || (params.has("copy") && !copy.data))
      return;
    const p =
      projects.data.find((x) => x.id === +(params.get("project") || 0)) ||
      projects.data.find((x) => !x.archived);
    set({
      ...defaults,
      ...settings.data,
      ...p?.settings,
      projectId: p?.id || 0,
      keys: [],
      ...copy.data?.config,
      replayOf: copy.data?.id,
    });
  }, [projects.data, settings.data, copy.data, params]);
  if (!active?.length)
    return (
      <Link className="btn" to="/projects">
        Create an active project to begin
      </Link>
    );
  const files = source.data?.files || {},
    path = file || Object.keys(files).sort()[0];
  return (
    <div className="labgrid">
      <article>
        <form
          className="space-y-5"
          onSubmit={(e) => {
            e.preventDefault();
            launch(cfg, go);
          }}
        >
          <label>
            Project
            <select
              value={cfg.projectId}
              onChange={(e) => {
                pick("");
                set({
                  ...cfg,
                  testClass: "",
                  keys: [],
                  projectId: +e.target.value,
                  replayOf: undefined,
                });
              }}
            >
              {active.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name}
                </option>
              ))}
            </select>
          </label>
          <label>
            JUnit class
            <select
              value={cfg.testClass}
              onChange={(e) => set({ ...cfg, testClass: e.target.value })}
            >
              <option value="">All tests</option>
              {source.data?.tests.map((x: string) => (
                <option key={x}>{x}</option>
              ))}
            </select>
          </label>
          <ConfigFields cfg={cfg} set={set} lab />
          {cfg.keys?.length > 0 && (
            <button type="button" onClick={() => set({ ...cfg, keys: [] })}>
              Clear {cfg.keys.length} selected mutants
            </button>
          )}
          <button disabled={!project} className="btn w-full">
            <Play />
            Start experiment
          </button>
        </form>
      </article>
      <article className="space-y-5">
        <h3>Source explorer</h3>
        <div className="actions">
          {Object.keys(files)
            .sort()
            .map((x) => (
              <button
                className={path === x ? "chosen" : ""}
                onClick={() => pick(x)}
                key={x}
              >
                {x.split("/").pop()}
              </button>
            ))}
        </div>
        <Suspense fallback={<pre>{files[path]}</pre>}>
          <Code original={files[path] || ""} />
        </Suspense>
        <p>
          Inspect the exact instruction diff after PIT runs. The budget limits
          replay, while the full PIT population stays in the report.
        </p>
      </article>
    </div>
  );
}
export function Monitor({ run }: { run: Detail }) {
  const [live, set] = useState<any>(run);
  useEffect(() => {
    set(run);
    if (run.ended) return;
    const stream = new EventSource("/api/experiments/" + run.id + "/events");
    stream.onmessage = (e) => {
      const row = JSON.parse(e.data);
      set(row);
      if (row.ended) {
        stream.close();
        refresh();
      }
    };
    return () => stream.close();
  }, [run.id, run.ended]);
  const done = live.ended,
    pc =
      live.state === "COMPLETE"
        ? 100
        : live.planned
          ? Math.floor((live.completed * 100) / live.planned)
          : 0;
  return (
    <>
      <article className="space-y-4">
        <div className="heading">
          <h2>
            #{run.id} {run.name}
          </h2>
          <span className="tag">{live.state}</span>
        </div>
        <p>{live.stage}</p>
        <progress value={pc} max={100} />
        <div className="stat">
          {pc}% · {live.completed} / {live.planned} pairs ·{" "}
          {Math.max(0, live.planned - live.completed)} remaining{" "}
          <span className="ml-auto">
            {Math.round(
              (+new Date(done || Date.now()) - Date.parse(run.created)) / 1000,
            )}{" "}
            s
          </span>
        </div>
        <div className="actions">
          {!done ? (
            <button
              className="btn secondary"
              onClick={async () => {
                await api.post("/experiments/" + run.id + "/cancel");
                refresh();
              }}
            >
              Stop experiment
            </button>
          ) : (
            <>
              <Link className="btn" to={"/investigate/" + run.id}>
                Inspect pairs
              </Link>
              <Link to={"/lab?copy=" + run.id}>Reproduce</Link>
            </>
          )}
        </div>
      </article>
      <Metrics
        items={{
          "Baseline tests": run.tests.length,
          "PIT mutants": run.mutants.length,
          "JaCoCo lines":
            run.coverage?.covered != null
              ? run.coverage.covered +
                " / " +
                (run.coverage.covered + run.coverage.missed)
              : "N/A",
          ...Object.fromEntries(
            ["PASS", "FAIL"].map((x) => [
              x,
              live[x === "PASS" ? "passed" : "failed"] ??
                run.pairs
                  .flatMap((p) => [p.original, p.mutant])
                  .filter((p) => p.outcome === x).length,
            ]),
          ),
        }}
      />
      <article>
        <h3>Worker log</h3>
        <pre>
          {run.logs.map((x) => x.created + "   " + x.message).join("\n")}
        </pre>
      </article>
      <article>
        <h3>Baseline · JUnit 5</h3>
        {run.tests.map((t) => (
          <details key={t.test}>
            <summary>
              {t.test} · {t.outcome} · {t.duration} ms
            </summary>
            <pre>{t.trace || "No exception recorded"}</pre>
          </details>
        ))}
      </article>
    </>
  );
}
export function Preferences({ name }: { name: string }) {
  const prefs = data("/settings"),
    [cfg, set] = useState<any>(defaults);
  const go = useNavigate();
  useEffect(() => {
    if (prefs.data) set({ ...defaults, ...prefs.data });
  }, [prefs.data]);
  return (
    <div className="grid md:grid-cols-2 gap-5">
      <article>
        <form
          className="space-y-4"
          onSubmit={async (e) => {
            e.preventDefault();
            await api.put("/settings", cfg);
            refresh();
            notify("Defaults saved");
          }}
        >
          <h3>New project defaults</h3>
          <ConfigFields cfg={cfg} set={set} />
          <label>
            Preferred export
            <select
              value={cfg.format || "pdf"}
              onChange={(e) => set({ ...cfg, format: e.target.value })}
            >
              {["pdf", "xlsx", "json", "csv"].map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </label>
          <button className="btn">Save changes</button>
        </form>
      </article>
      <article className="space-y-6">
        <h3>Account · {name}</h3>
        <form
          className="space-y-4"
          onSubmit={async (e) => {
            e.preventDefault();
            await api.post(
              "/auth/password",
              Object.fromEntries(new FormData(e.currentTarget)),
            );
            go("/login");
            notify("Sign in with the new password");
          }}
        >
          <label>
            Current password
            <input name="current" required type="password" />
          </label>
          <label>
            New password
            <input type="password" required name="replacement" minLength={8} />
          </label>
          <button className="btn secondary">Change password</button>
        </form>
        <h3>Data retention</h3>
        <button
          className="warn"
          onClick={async () => {
            if (confirm("Delete your completed records older than 30 days?")) {
              await api.delete("/experiments?days=30");
              refresh();
              notify("Old records removed");
            }
          }}
        >
          Purge runs older than 30 days
        </button>
      </article>
    </div>
  );
}
