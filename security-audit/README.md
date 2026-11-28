# security-audit

Артефакти аудиту захищеності WebGoat (РГР, варіант 15, профіль «ін'єкції»).

- `semgrep/injection.yml` — власні правила статичного аналізу для CWE-89, CWE-78 і CWE-611.
- `scripts/confirm_vulnerabilities.sh` — відтворення ручного підтвердження п'яти вразливостей (етап 3) проти стенду на `127.0.0.1`.
- `scripts/run_scans.sh` — прогін Semgrep, CycloneDX + Trivy і gitleaks з тими самими версіями й налаштуваннями, що й до виправлень.
- `scripts/regression_before_after.sh` — запуск регресійних тестів `*RegressionTest` на коміті з тестами до виправлень і на `HEAD`.

## Стенд

```
docker compose -f ../docker-compose.rgr.yml up -d --build
```

## Відтворення підтверджень

```
OUT_DIR=/tmp/evidence bash scripts/confirm_vulnerabilities.sh
```

Змінні середовища: `WEBGOAT_URL` (типово `http://127.0.0.1:8080/WebGoat`), `OUT_DIR`, `WEBGOAT_USER`, `WEBGOAT_PASS`.

Увага: підтвердження V2 (зміна зарплати) змінює дані уроку, тому повторний запуск потребує чистого стенду:

```
docker compose -f ../docker-compose.rgr.yml down && docker compose -f ../docker-compose.rgr.yml up -d
```

## Регресійні тести до і після виправлень

```
OUT_DIR=/tmp/regression bash scripts/regression_before_after.sh
```

На коміті `test(security): add regression tests for confirmed injections` тести безпеки падають, на `HEAD` усі проходять.

## Повторний прогін інструментів

```
OUT_DIR=/tmp/scans bash scripts/run_scans.sh
```
