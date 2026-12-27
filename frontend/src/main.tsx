import { createRoot } from "react-dom/client";
import { useState, useEffect } from "react";
import { QueryClientProvider } from "@tanstack/react-query";
import {
  BrowserRouter,
  Routes,
  Route,
  Link,
  NavLink,
  Navigate,
  useLocation,
  useNavigate,
} from "react-router-dom";
import {
  Activity,
  ChartNoAxesCombined,
  Fingerprint,
  Files,
  FlaskConical,
  GitFork,
  LayoutDashboard,
  Folder,
  Settings,
  History,
  LogOut,
  BookOpen,
  PanelLeft,
  ScanSearch,
  Sun,
  Moon,
} from "lucide-react";
import { motion } from "framer-motion";
import { Landing, Learn, Auth, Brand } from "./Public";
import { data, api, client, error, type Run, type Detail } from "./data";
import {
  Dashboard,
  Projects,
  Lab,
  HistoryList,
  Preferences,
  Monitor,
} from "./Workspace";
import { Evidence } from "./Evidence";
import "@fontsource-variable/inter";
import "@fontsource/jetbrains-mono/400.css";
import "./style.css";

const sections = [
  ["dashboard", "Overview", LayoutDashboard],
  ["projects", "Projects", Folder],
  ["lab", "Mutation lab", FlaskConical],
  ["experiments", "Experiments", History],
  ["monitor", "Live monitor", Activity],
  ["mutants", "Mutant explorer", GitFork],
  ["investigate", "Investigator", Fingerprint],
  ["flaky", "Flaky tests", ScanSearch],
  ["analytics", "Analytics", ChartNoAxesCombined],
  ["reports", "Reports", Files],
  ["settings", "Settings", Settings],
] as const;
function Shell() {
  const path = useLocation().pathname.split("/"),
    page = path[1],
    go = useNavigate();
  const me = data("/auth/me"),
    runs = data<Run[]>("/experiments", !!me.data, 8000);
  const [collapsed, toggle] = useState(innerWidth < 940),
    [light, setLight] = useState(localStorage.theme === "light");
  const history = runs.data || [],
    selected = Number(path[2]) || history[0]?.id;
  const detailPage = [
    "monitor",
    "mutants",
    "investigate",
    "flaky",
    "analytics",
    "reports",
  ].includes(page);
  const detail = data<Detail>(
    "/experiments/" + selected,
    !!selected && detailPage && !!me.data,
    history.find((x) => x.id === selected && !x.ended) ? 3000 : undefined,
  );
  const current = sections.find((s) => s[0] === page);
  if (me.isPending) return <div className="skeleton" />;
  if (!me.data) return <Navigate to="/login" replace />;
  if (!current) return <Navigate to="/dashboard" replace />;
  return (
    <div
      className={
        "shell " + (collapsed ? "closed " : "") + (light ? "light" : "")
      }
    >
      <aside>
        <Brand />
        <div className="little">WORKSPACE</div>
        {sections.map(([id, title, Icon]) => (
          <NavLink
            onClick={() => innerWidth < 940 && toggle(true)}
            key={id}
            to={
              "/" +
              id +
              ([
                "monitor",
                "mutants",
                "investigate",
                "flaky",
                "analytics",
                "reports",
              ].includes(id) && selected
                ? "/" + selected
                : "")
            }
            className={"side " + (page === id ? "on" : "")}
          >
            <Icon />
            {title}
          </NavLink>
        ))}
        <div className="mt-auto">
          <Link to="/learn" className="side">
            <BookOpen />
            Learning guide
          </Link>
          <button
            className="side"
            onClick={async () => {
              await api.post("/auth/logout");
              client.clear();
              go("/");
            }}
          >
            <LogOut />
            Sign out
          </button>
        </div>
      </aside>
      <main>
        <div className="bar">
          <button
            aria-label="Toggle navigation"
            onClick={() => toggle(!collapsed)}
          >
            <PanelLeft />
          </button>{" "}
          <span>Workspace</span> / <b>{current[1]}</b>
          <button
            className="ml-auto"
            aria-label="Toggle color mode"
            onClick={() => {
              setLight(!light);
              localStorage.theme = light ? "dark" : "light";
            }}
          >
            {light ? <Moon /> : <Sun />}
          </button>
          <span className="avatar">
            {me.data.username.slice(0, 2).toUpperCase()}
          </span>
        </div>
        {!collapsed && (
          <button
            className="shade"
            aria-label="Close navigation"
            onClick={() => toggle(true)}
          />
        )}
        <motion.section
          key={location.pathname}
          initial={{ opacity: 0, y: 6 }}
          animate={{ opacity: 1, y: 0 }}
          className="content space-y-6"
        >
          <div className="heading">
            <h1>{current[1]}</h1>
            {detailPage && selected ? (
              <select
                aria-label="Experiment"
                value={selected}
                onChange={(e) => go("/" + page + "/" + e.target.value)}
              >
                {history.map((r) => (
                  <option key={r.id} value={r.id}>
                    #{r.id} · {r.name} · {r.config.mode}
                  </option>
                ))}
              </select>
            ) : (
              page !== "lab" && (
                <Link className="btn" to="/lab">
                  <FlaskConical />
                  New experiment
                </Link>
              )
            )}
          </div>
          {runs.isError || detail.isError ? (
            <article>
              Could not load records.{" "}
              <button onClick={() => location.reload()}>Retry</button>
            </article>
          ) : runs.isPending ? (
            <div className="skeleton" />
          ) : page === "dashboard" ? (
            <Dashboard runs={history} />
          ) : page === "projects" ? (
            <Projects runs={history} />
          ) : page === "lab" ? (
            <Lab />
          ) : page === "settings" ? (
            <Preferences name={me.data.username} />
          ) : page === "experiments" ? (
            <HistoryList runs={history} />
          ) : !selected ? (
            <Empty />
          ) : !detail.data ? (
            <div className="skeleton" />
          ) : page === "monitor" ? (
            <Monitor run={detail.data} />
          ) : (
            <Evidence
              key={selected}
              view={page}
              run={detail.data}
              runs={history}
              mutantId={Number(path[3])}
            />
          )}
        </motion.section>
      </main>
    </div>
  );
}
function Empty() {
  return (
    <article className="space-y-4">
      <h3>No experiment records yet</h3>
      <p>Start with a bundled Java project and choose how many pairs to run.</p>
      <Link className="btn" to="/projects">
        Create project
      </Link>
    </article>
  );
}
function App() {
  const [notice, set] = useState("");
  useEffect(() => {
    let timer: number;
    const show = (e: Event) => {
      set((e as CustomEvent).detail);
      clearTimeout(timer);
      timer = window.setTimeout(() => set(""), 4500);
    };
    const fail = (e: PromiseRejectionEvent) => error(e.reason);
    window.addEventListener("notice", show);
    window.addEventListener("unhandledrejection", fail);
    return () => {
      window.removeEventListener("notice", show);
      window.removeEventListener("unhandledrejection", fail);
    };
  }, []);
  return (
    <>
      {notice && (
        <div role="alert" className="toast">
          {notice}
        </div>
      )}
      <Routes>
        <Route path="/" element={<Landing />} />
        <Route path="/login" element={<Auth />} />
        <Route path="/register" element={<Auth registering />} />
        <Route path="/learn" element={<Learn />} />
        <Route path="/research" element={<Learn research />} />
        <Route path="*" element={<Shell />} />
      </Routes>
    </>
  );
}
createRoot(document.getElementById("root")!).render(
  <QueryClientProvider client={client}>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </QueryClientProvider>,
);
