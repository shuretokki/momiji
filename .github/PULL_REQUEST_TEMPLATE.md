<!--
Summarize the change and explain why it is needed.
Link the issue it closes, for example `Closes #123`.
For a dependency update, link the changelog or describe breaking changes.
-->

## Requirements and evidence

<!--
List each affected requirement and acceptance criterion on its own line.
Describe what changes and what stays intact. For interface work, name shared
parts and link their gallery examples. Explain any missing part or example.
Give one Check: or Unverified: line per requirement using
`- Check: REQ: saved-position | actual result` or
`- Unverified: REQ: saved-position | specific reason`.
Link a test run when available.

For work without an affected feature, replace every field line with one line:
Exception: <specific reason>

Example
- REQ: saved-position
- AC: reopen-saved-chapter
- Change: Reopen a saved chapter at its recorded position after relaunch.
- Preserve: Keep chapter navigation and bookmarks intact.
- Reuse/Gallery: Reuses current reader views. No interface change needs a gallery sample.
- Check: REQ: saved-position | Reader restoration test passed after relaunch.
-->

- REQ:
- AC:
- Change:
- Preserve:
- Reuse/Gallery:
- Check:

## Things done

<!--
Check what applies. These items inform reviewers and are not hard requirements.
Remove an entry that cannot apply to this change.
Add entries that matter to this change, such as migration steps.
Keep the section headings, even when nothing is checked.
-->

- [ ] Follows the contribution guide and the other READMEs.
- [ ] Linters and git hooks pass.
- Tested, as applicable:
  - [ ] Unit tests.
  - [ ] Manual run of the changed behavior.
- Documentation:
  - [ ] Docs or README updated.
  - [ ] Breaking change marked with `!` in the PR title.
