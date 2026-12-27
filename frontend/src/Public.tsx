import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";
import {
  ArrowRight,
  GitFork,
  Play,
  CodeXml,
  Fingerprint,
  Check,
  X,
  Activity,
  FlaskConical,
  BookOpen,
} from "lucide-react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { api, client, error, defaults, refresh, type Project } from "./data";
export const repo = "https://github.com/aniruddho13/MutationTruth";
export function Brand() {
  return (
    <Link to="/" className="brand">
      <img src="/logo.svg" width="36" alt="" />
      Mutation<span>Truth</span>
    </Link>
  );
}
export function Example() {
  const [marks, setMarks] = useState(40);
  return (
    <div className="example">
      <div className="sourcebox">
        <div className="flex items-center gap-3">
          <CodeXml size={17} className="text-sky-400" /> GradeCalculator.java{" "}
          <span className="ml-auto little">JAVA</span>
        </div>
        <div className="sourcebody">
          <div>
            <i>5</i>
            <b>boolean</b> <em>isPassed</em>(<b>int</b> marks) {"{"}
          </div>
          <div className="minus">
            <i>−</i> <b>return</b> marks <strong>&gt;=</strong> 40;
          </div>
          <div className="plus">
            <i>+</i> <b>return</b> marks <strong>&gt;</strong> 40;
          </div>
          <div>
            <i>7</i>
            {"}"}
          </div>
        </div>
        <div className="range flex items-center justify-between">
          <span>Test input</span>
          <div>
            {[39, 40, 41].map((n) => (
              <button
                key={n}
                className={marks === n ? "chosen" : ""}
                onClick={() => setMarks(n)}
              >
                {n}
              </button>
            ))}
          </div>
        </div>
      </div>
      <svg viewBox="0 0 420 74" aria-hidden className="branch">
        <path
          d="M210 0v15q0 21-23 21h-60q-25 0-25 22v16M210 0v15q0 21 23 21h60q25 0 25 22v16"
          stroke="currentColor"
          strokeWidth="2"
          fill="none"
        />
        {[0, 1].map((n) => (
          <circle key={n} r="4" fill={n ? "#5993ff" : "#22d3ee"}>
            <animateMotion
              dur="2s"
              repeatCount="indefinite"
              path={
                n
                  ? "M210 0v15q0 21 23 21h60q25 0 25 22v16"
                  : "M210 0v15q0 21-23 21h-60q-25 0-25 22v16"
              }
            />
          </circle>
        ))}
      </svg>
      <div className="grid grid-cols-2 gap-5">
        {[marks >= 40, marks > 40].map((v, i) => (
          <div className="terminal" key={i}>
            <div>
              {i ? "Mutant" : "Original"}
              <span className={v ? "ok" : "bad"}>
                {v ? <Check size={18} /> : <X size={18} />}
              </span>
            </div>
            <code>
              isPassed({marks}){" "}
              <span className={v ? "ok" : "bad"}>{String(v)}</span>
            </code>
          </div>
        ))}
      </div>
    </div>
  );
}
export function Landing() {
  return (
    <div className="landing">
      <header className="wrap">
        <Brand />
        <nav className="wide">
          <a href="#how">Workflow</a>
          <Link to="/learn">Learn</Link>
          <Link to="/research">Research</Link>
          <a href={repo}>GitHub ↗</a>
        </nav>
        <div className="flex gap-5 items-center">
          <Link to="/login" className="wide">
            Sign in
          </Link>
          <Link className="btn" to="/register">
            Open lab <ArrowRight />
          </Link>
        </div>
      </header>
      <div className="hero wrap">
        <section>
          <div className="eyebrow">
            <span className="dot" /> JAVA MUTATION TESTING
          </div>
          <h1>
            Discover What
            <br />
            Really Killed
            <br />
            <span>Your Mutants.</span>
          </h1>
          <p>
            Detect unstable tests, investigate suspicious mutation kills and
            measure software testing reliability through controlled execution.
          </p>
          <div className="flex gap-3 flex-wrap">
            <Link className="btn" to="/register">
              Start an experiment <ArrowRight />
            </Link>
            <Link className="btn secondary" to="/learn">
              <Play /> Live demo
            </Link>
          </div>
        </section>
        <Example />
      </div>
      <div className="stack">
        <div className="wrap flex flex-wrap items-center justify-between gap-6">
          {[
            "Java 21",
            "JUnit 5",
            "PIT",
            "Spring Boot",
            "FastAPI",
            "MySQL",
            "React",
          ].map((x) => (
            <span key={x}>{x}</span>
          ))}
        </div>
      </div>
      <section id="how" className="wrap space-y-8 py-20">
        <div className="eyebrow">THE WORKFLOW</div>
        <h2>Every mutation kill deserves an explanation.</h2>
        <p>
          A flaky test can fail even when the code is unchanged. Repeat the test
          against both versions to see which failures follow the mutation.
        </p>
        <div className="grid md:grid-cols-3 gap-5">
          {[
            [
              FlaskConical,
              "01   Generate mutants",
              "Run the original JUnit suite and measure coverage. PIT changes individual bytecode instructions and reports the tests that fail.",
            ],
            [
              GitFork,
              "02   Replay in pairs",
              "Verify the class loaded by each JVM. Alternate execution order and compare both versions under matched conditions.",
            ],
            [
              Fingerprint,
              "03   Inspect failures",
              "Compare traces, failure rates and uncertainty. Keep the original PIT verdict alongside the independent evidence.",
            ],
          ].map(([I, title, body]: any) => (
            <article key={title}>
              <I />
              <h3 className="mt-6">{title}</h3>
              <p>{body}</p>
            </article>
          ))}
        </div>
      </section>
      <footer className="wrap">
        Aniruddho Saha · Software Engineering · Daffodil International
        University <a href={repo}>GitHub ↗</a>
      </footer>
    </div>
  );
}
export const loginSchema = z.object({
  username: z
    .string()
    .regex(
      /^[a-zA-Z0-9_.-]{3,48}$/,
      "Use 3–48 letters, numbers, dots, underscores or hyphens",
    ),
  password: z.string().min(8).max(64),
});
export function Auth({ registering = false }) {
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(loginSchema) });
  const go = useNavigate();
  return (
    <div className="gate">
      <article className="space-y-6">
        <Brand />
        <h2>{registering ? "Create your workspace" : "Welcome back"}</h2>
        <form
          className="space-y-5"
          onSubmit={handleSubmit(async (fields) => {
            try {
              const r = await api.post(
                "/auth/" + (registering ? "register" : "login"),
                fields,
              );
              client.clear();
              client.setQueryData(["/auth/me"], r.data);
              go(location.search === "?demo=1" ? "/learn" : "/dashboard");
            } catch (e) {
              error(e);
            }
          })}
        >
          <label>
            Username
            <input {...register("username")} autoComplete="username" />
            <small>{errors.username?.message}</small>
          </label>
          <label>
            Password
            <input
              {...register("password")}
              type="password"
              autoComplete={registering ? "new-password" : "current-password"}
              placeholder="At least 8 characters"
            />
            <small>{errors.password?.message}</small>
          </label>
          <button className="btn w-full" disabled={isSubmitting}>
            {registering ? "Create account" : "Sign in"} <ArrowRight />
          </button>
        </form>
        <Link
          className="link"
          to={(registering ? "/login" : "/register") + location.search}
        >
          {registering ? "Already registered? Sign in" : "Create an account"}
        </Link>
      </article>
    </div>
  );
}
function Demo() {
  const go = useNavigate();
  const [pending, setPending] = useState(false);
  async function start(mode: string) {
    setPending(true);
    try {
      const { data: projects } = await api.get<Project[]>("/projects");
      const grade =
        projects.find((p) => !p.archived && p.sample === "grade") ||
        (
          await api.post("/projects", {
            name: "Boundary demo " + Date.now(),
            sample: "grade",
          })
        ).data;
      const result = await api.post("/experiments", {
        ...defaults,
        projectId: grade.id,
        mode,
        probability: 30,
      });
      await refresh();
      go("/monitor/" + result.data.id);
    } catch (e) {
      if ((e as any)?.response?.status === 401) go("/login?demo=1");
      else error(e);
    } finally {
      setPending(false);
    }
  }
  return (
    <div className="space-y-4">
      <p>
        Sign in to run ten pairs at 40. A grade project will be created if
        needed.
      </p>
      <div className="actions">
        <button
          disabled={pending}
          className="btn"
          onClick={() => start("stable")}
        >
          Run stable pairs
        </button>
        <button disabled={pending} onClick={() => start("network")}>
          Simulate network failures · 30%
        </button>
      </div>
    </div>
  );
}
export function Learn({ research = false }) {
  return (
    <main className="wrap guide">
      <Brand />
      {research ? (
        <>
          <BookOpen />
          <h1>About the research</h1>
          <h3>
            An Evidence-Based Framework for Detecting False Mutation Kills
            Through Controlled Test Re-Execution
          </h3>
          <p>
            Aniruddho Saha · Software Engineering · Daffodil International
            University
          </p>
          <p>
            How often do unstable tests produce suspicious kills? Can failure
            comparison distinguish changed behavior from unrelated errors? What
            does repetition cost, and can it preserve genuine kills?
          </p>
          <h2>Method</h2>
          <p>
            Spring Boot sends trusted fixtures to the Java worker. PIT supplies
            candidate mutants. Original and mutant trials alternate in fresh
            JVMs, sharing the same seeded condition. MySQL retains the outcomes.
            Python compares discordant pairs with an exact binomial test and
            estimates the mutant-only rate with a Wilson interval.
          </p>
          <h2>Interpretation</h2>
          <p>
            An exact fingerprint match supports a shared explanation. It cannot
            establish a cause. Repeated trials may be dependent, and synthetic
            faults need validation on larger applications. Next steps include
            additional open-source projects and independently labelled failures.
          </p>
          <a className="link" href={repo + "/tree/main/documentation"}>
            Read the methodology and references ↗
          </a>
        </>
      ) : (
        <>
          <Activity />
          <h1>Why does 40 matter?</h1>
          <p>
            Choose an input below. This interactive Java expression preview
            evaluates both comparisons locally. Start a lab run for measured
            JUnit records.
          </p>
          <Example />
          <h2>1. Test the boundary</h2>
          <p>
            The original accepts 40. The changed operator rejects it. An
            assertion expecting true at 40 kills the mutant. Both programs agree
            at 39 and 41. With only those tests, this mutant can survive. An
            equivalent mutant would agree for every input.
          </p>
          <h2>2. Run the test in pairs</h2>
          <p>
            Create a Student Grade Calculator project, select the stable
            condition and run ten repetitions. The first replay tests the
            boundary. Repeat with the network condition to see what happens when
            a shared failure masks the difference.
          </p>
          <Demo />
          <h2>3. Read the evidence</h2>
          <p>
            The observed score divides killed mutants by killed plus survived. A
            flaky test alternates outcomes. A failure unrelated to the edit may
            cause a false kill. A small sample leaves substantial uncertainty
            even when every trial agrees.
          </p>
        </>
      )}
      <Link to="/lab" className="btn">
        Open mutation lab <ArrowRight />
      </Link>
    </main>
  );
}
