# Agent Instructions

## Before You Start

- Do only the requested task. Do not work ahead.
- Get maintainer approval before adding a dependency, tool, or crate. Show the options and link to their official sources.
- Verify every API and version in official documentation. Do not rely on memory.

## Code

- The code is public. Keep it simple, readable, and free of unnecessary additions.
- Prefer the standard library, then existing code, then an established library.
- Use English names, full words, and official Rust and Kotlin conventions. Keep brand names out of the code.
- Use the official formatter (`rustfmt`, ktlint). Treat warnings as errors.
- Rust: `#![forbid(unsafe_code)]`, Clippy `pedantic`, and no `unwrap` or `expect` outside tests.
- Kotlin: no `!!`.
- Do not leave dead code, commented-out code, or `TODO` comments.
- Do not implement custom cryptography. Keep sensitive data out of logs and tests.
- Test every public function.

## Git

- Use one short branch per topic and follow Conventional Commits for commit messages.

## Done

CI passes without warnings, tests are in place, and the changes stay within the task. End with a short summary of what was done and what could be removed.
