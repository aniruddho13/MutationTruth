FROM maven:3.9.11-eclipse-temurin-21
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends python3-venv && python3 -m venv /opt/venv
ENV PATH="/opt/venv/bin:${PATH}" MT_CACHE=/opt/cache MAVEN_CONFIG=/tmp/m2
COPY mutation-engine/requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY mutation-engine/ mutation-engine/
COPY sample-projects/ sample-projects/
RUN mvn -B -ntp -Dmaven.repo.local=/opt/cache -f mutation-engine package && \
    mvn -B -ntp -Dmaven.repo.local=/opt/cache -f sample-projects/grade test org.pitest:pitest-maven:mutationCoverage && \
    useradd -u 10001 -d /tmp runner && chmod -R a+rX /app /opt/cache
USER runner
WORKDIR /app/mutation-engine
ENTRYPOINT ["python","-m","uvicorn","worker:app","--host","0.0.0.0","--port","8091"]
