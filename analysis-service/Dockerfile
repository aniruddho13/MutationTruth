FROM python:3.12-slim
WORKDIR /app
COPY analysis-service/requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY analysis-service/analysis.py .
USER 10001
CMD ["python","-m","uvicorn","analysis:app","--host","0.0.0.0","--port","8000"]
