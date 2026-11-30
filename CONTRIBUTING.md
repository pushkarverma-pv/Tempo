# Contributing to Tempo

## Prerequisites

- JDK 25
- Apache Maven
- Apache Tomcat 10.1

## Fork, clone, build and run

1. Fork the repository on GitHub, then clone your fork:
   ```powershell
   git clone https://github.com/YOUR-USERNAME/Tempo.git
   cd Tempo
   ```
2. Build and run the full verification suite:
   ```powershell
   mvn clean verify
   ```
3. Run locally with the included PowerShell script:
   ```powershell
   .\scripts\run-local.ps1
   ```
   The script expects Tomcat at `C:\tomcat` by default; pass another location if needed:
   ```powershell
   .\scripts\run-local.ps1 -TomcatHome "C:\path\to\tomcat"
   ```
   Alternatively, copy `target/tempo.war` into Tomcat's `webapps` directory and start Tomcat. Open `http://localhost:8080/tempo`.

## Branches and commits

- Use `feature/...` for new features, `fix/...` for bug fixes, and `docs/...` for documentation.
- Keep changes small and focused.
- Write clear commit messages that describe what changed.
- Open a pull request against `main` and complete the pull request template.

## Code style

- Follow the existing layered structure: `model / dao / service / servlet / filter / util`, plus the existing listener and exception packages where appropriate.
- Add Javadoc to public classes.
- Use `PreparedStatement` only for SQL operations.
- Route input validation through `Validator`.
- Never commit secrets, passwords, database credentials or real environment values.

## Tests and CI

- Add or update JUnit tests for every change.
- Run `mvn clean verify` before opening a pull request.
- The GitHub Actions build in `.github/workflows/build.yml` must be green before merging.

## Reporting issues

Report bugs and suggest features through GitHub Issues.

For bugs, include:
- Steps to reproduce
- Expected behavior
- Actual behavior
- Environment (JDK, Maven, Tomcat and operating system)
- Relevant logs or screenshots

For feature requests, include:
- The problem or use case
- The proposed behavior
- Acceptance criteria
- Any alternatives considered

Be respectful and constructive. Keep discussions focused on the code and the problem.
