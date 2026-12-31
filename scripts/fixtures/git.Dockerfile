FROM maven:3.9.9-eclipse-temurin-21 AS gitbin
FROM python:3.12-slim
COPY --from=gitbin /usr/bin/git /usr/bin/git
COPY --from=gitbin /usr/share/git-core/templates /usr/share/git-core/templates
RUN pip install --only-binary=:all: --no-cache-dir mcp-server-git==2026.12.25
USER 65534:65534
ENTRYPOINT ["sh","-ec","git init -q -b main /fixture/repo && echo fixture-v1 >/fixture/repo/sample.txt && exec mcp-server-git --repository /fixture/repo"]
