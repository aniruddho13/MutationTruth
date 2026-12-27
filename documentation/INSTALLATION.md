# Installation

## Windows with Docker Desktop

Use Docker Desktop in Linux container mode with Compose v2. The initial build needs internet access. Open PowerShell in the cloned repository and run the following.

```powershell
.\scripts\setup.ps1
.\scripts\start.ps1
```

Setup generates local database secrets only when .env is absent. It validates the configuration and builds images. Start waits for database, analysis, worker and proxied application readiness. Visit http://localhost:5173 and register. Stop with `.\scripts\stop.ps1`. The database volume persists. Back up .env with the database. Changing the password file does not rotate an existing MySQL account.

If local policy prevents running scripts, use `python scripts/init.py` with Python 3, followed by `docker compose up --build`. The optional `.\scripts\run-demo.ps1` requires the Python launcher. For the native test script install the development dependencies below.

## Linux and macOS

```sh
./scripts/setup.sh
./scripts/start.sh
./scripts/run-demo.sh
./scripts/stop.sh
```

The scripts require Bash, Python 3 and Docker Compose. The setup step can be skipped on first start because start builds the images. With a prepared .env, `docker compose up --build` works directly.

## Native services with a containerized database

Install JDK 21, Maven 3.9, Node.js 22 or later and Python 3.12. Start from the repository root. The Maven Wrapper handles builds. The worker needs a local mvn command and the warmed offline cache.

```sh
python3 scripts/init.py
docker compose up -d --wait mysql
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r analysis-service/requirements.txt -r mutation-engine/requirements.txt
./mvnw -B -ntp -f mutation-engine package
./mvnw -B -ntp -f sample-projects/grade test org.pitest:pitest-maven:mutationCoverage
./mvnw -B -ntp -f backend package
(cd frontend && npm ci)
```

Run each in a separate terminal. Activate the virtual environment for Python. Start the worker without the database environment variables. The example uses generated shell-safe .env values and default ports.

```sh
python -m uvicorn analysis:app --app-dir analysis-service --port 8000
python -m uvicorn worker:app --app-dir mutation-engine --port 8091
(set -a && source .env && set +a && java -jar backend/target/backend-1.0.0.jar)
(cd frontend && npm run dev)
```

Use Ctrl+C to stop native services. Set API_TARGET for Vite and ANALYSIS_URL or WORKER_URL for Spring if ports change. MT_CACHE may specify a local Maven repository. The optional MT_APPROVED_PROJECT variable is an administrator-set path on the worker to one audited Maven fixture with the same plugins and layout. Only pom.xml and src are copied. Additional dependencies are outside the tested replay classpath. Never point this at untrusted code.

## Troubleshooting

Check `docker compose ps` and `docker compose logs --tail 80 worker backend`. Change occupied host ports in .env and restart Compose. Check /api/health before running tests. A missing baseline usually means an offline dependency or a failed test. Run the sample directly to inspect its Surefire and PIT reports. Reserve roughly 6 GB of free disk for the complete toolchains and images.
