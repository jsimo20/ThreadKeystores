# Project Name

> One-sentence description of what this project does and why it exists.

A slightly longer paragraph if needed — what problem it solves, who uses it, and what makes it interesting.

## Installation

```bash
git clone git@github.com:jsimo20/<repo-name>.git
cd <repo-name>
uv sync          # or: python -m venv .venv && pip install -e .
```

## Usage

```bash
# minimal example
python -m <package> --help
```

## Development

```bash
ruff check . && ruff format .
pytest
```

PRs are reviewed automatically by [Claude PR Review](.github/workflows/claude-review.yml). The reviewer follows the [Google Python Style Guide](https://google.github.io/styleguide/pyguide.html) and the [OWASP AI Agent Security Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/AI_Agent_Security_Cheat_Sheet.html). See [`CLAUDE.md`](CLAUDE.md) for agent context and [`SECURITY.md`](SECURITY.md) for security policy.

## Contributing

1. Fork / branch (`feat/<short-name>` or `fix/<short-name>`).
2. Make the change. Add tests.
3. `ruff check . && pytest` locally.
4. Open a PR using the template. The Claude reviewer runs on push.
5. Address `CRITICAL`/`HIGH` findings before requesting human review.

## License

<!-- MIT / Apache-2.0 / proprietary — pick one and add LICENSE file -->

---

*Bootstrapped from [`repo-template`](https://github.com/jsimo20/repo-template).*
