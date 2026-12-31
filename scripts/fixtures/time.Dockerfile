FROM python:3.12-slim
RUN python -m pip install --only-binary=:all: --no-cache-dir --report /report.json mcp-server-time==2026.12.25
USER 65534:65534
ENTRYPOINT ["mcp-server-time","--local-timezone=UTC"]
