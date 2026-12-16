# Repository Guidelines

## Project Structure

Cupping is at the initial documentation stage. The root `README.md` contains the project title, and `AGENTS.md` holds contributor guidance. When adding the first source files, tests, or assets, update the README with their locations so contributors can find them from the repository root.

## Development and Testing

The repository defines no build command, local runtime, test runner, or coverage target yet. For documentation changes, run these commands from the repository root:

- `git status --short` lists changed and newly created files.
- `git diff --cached` shows the content staged for the next commit.
- `git diff --cached --check` checks staged changes for whitespace errors.

Preview edited Markdown and verify any links or example commands you add. When introducing executable code, document its prerequisites, the command to run it locally, and how to verify its behavior.

## Style and Naming

Follow the README’s Markdown style. Use a single `#` title, descriptive `##` section headings, and backticks for commands and paths. Preserve the project name’s capitalization as `Cupping`. Language-specific indentation, test naming, and formatting conventions can be documented alongside the first implementation.

## Commits and Pull Requests

The Git history contains one subject, `first commit`. Use a short, descriptive subject such as `Document local setup`. In a pull request, explain what changed, why it matters, and how you checked it. Link a related issue when one exists.
