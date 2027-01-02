---
format: https://specscore.md/feature-specification
status: Draft
---

# Feature: Plugins

> [SpecScore.**Studio**](https://specscore.studio): | [Explore](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/plugins?op=explore) | [Edit](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/plugins?op=edit) | [Ask question](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/plugins?op=ask) | [Request change](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/plugins?op=request-change) |
**Status:** Draft
**Source Ideas:** —

## Summary

Install and manage source plugins, and control which sites they can contact.

## Problem

Readers choose their sources and need to understand why a plugin needs
permission or fails to return titles or chapters.

## Behavior

### Manage sources

#### REQ: plugins-install-sources

Start with zero plugins. Add a list using an HTTPS address without embedded
credentials. Fetch and parse its entries before saving it through Plugins.
Choose a listed plugin to install it, or pick a valid plugin file containing
its metadata and JavaScript. Removing a list keeps its installed plugins.

#### REQ: plugins-change-revision

Offer an update when an installed plugin's registered list reports a
different version. If its version matches, offer Check code for changes.
Keep a previous revision after a code change and verify its saved checksum
before switching back. Verify stored code against its saved checksum before
running it. Confirm uninstall and offer Undo. Uninstall clears sign-in.

#### REQ: plugins-settings-and-health

Show supported settings and sign-in controls when a plugin offers them.
Keep preferences for that plugin. Sign out clears its sign-in session. A
file replacement for a different site clears saved host permissions and
sign-in. Check one installed plugin or use Check all to run diagnostics.
Show progress and offer cancellation.

### Bound plugin access

#### REQ: plugins-host-permissions

Apply host decisions by registrable domain. A plugin's own domain is
allowed by default. Require a decision for additional domains encountered
by a source request. Enforce saved approvals and denials on requests and
redirects, and restrict network access to public addresses. Check hosts on
returned images. Keep sign-in scoped to its plugin and site, and hide
`Set-Cookie` from plugin page responses.

#### REQ: plugins-host-interface

Run JavaScript plugins in an isolate with host-provided modules for permitted
operations. Pass catalog, search, title, and chapter arguments through to
their plugin calls. Validate returned data before using it and report an
invalid result as a source failure. Return supported chapter text or ordered
picture URLs to Reader. See [site verification](../reader/README.md#req-verification-sheet)
and [backup plugin restore](../reader/README.md#library-transfer).

## Acceptance Criteria

### AC: add-and-remove-plugin-list

**Given** a fresh install and a valid plugin list fixture, **when** you add
its address and install one entry, **then** see its source in Browse. Remove
its list and verify that this source stays installed. Try adding an invalid
list address and verify that it stays out of your saved lists.

Tests: `PluginListTest`

Manual: Add a list, install an entry, and remove its list on Android. Try
an invalid address and inspect saved lists. Unit tests check URL validation
and parsing without driving Plugins or Browse.

### AC: install-local-plugin-file

**Given** a valid plugin file and an unrelated file, **when** you select
each through Plugins, **then** only your valid plugin appears in Browse.
Replace it with a valid file for another site under its ID. Verify that it
starts signed out and asks again before contacting a previously approved
additional domain.

Tests: `PluginFileTest`

Manual: Select both files and check Browse. Sign in and approve an
additional domain. Replace this plugin with one for another site under
its ID. Verify signed-out access and a fresh prompt before contacting
that domain. Tests check sign-in reset without seeding a previous domain
approval.

### AC: update-and-uninstall-plugin

**Given** an installed list plugin with another version available, **when**
you update, **then** see that version in details. Choose its previous revision
to return to verified prior code. Confirm uninstall and verify that its source
leaves Browse. Tap Undo and verify that it returns signed out.

Tests: `PluginUpdatesTest`, `PluginsStateTest`, `PluginStoreHealthTest`

Manual: Check update availability, tap Update, and check its displayed
version on Android. Restore prior code, then repeat with altered stored
code and verify that verification fails. Confirm uninstall, check Browse,
then tap Undo and verify signed-out access. Tests cover list refresh timing,
revision changes, and restoration.

### AC: configure-and-check-plugin

**Given** an installed fixture that declares settings and account support,
**when** you change a setting and reopen details, **then** see your saved
choice. Run a health check and verify that it shows progress and a Cancel
action while checking. Sign out after signing in and verify that sign-in is
required again for account access.

Tests: `SiteAccountTest`, `PluginHealthTest`

Manual: Change a setting and reopen details to check persistence. Start a
health check and verify progress and Cancel. Sign in, sign out, then request
account access again. Tests check cookie removal and probe cancellation
without operating these controls.

### AC: apply-plugin-host-decision

**Given** a catalog call that needs a new public domain, **when** you open
that catalog, **then** see a request for approval before contacting that
domain. Approve and retry to allow access. Repeat with a denial and verify
that this request stays blocked. Check redirects with a fixture.

Tests: `SourceViewModelTest`, `HostRulesTest`, `PublicNetworkTest`

Manual: Drive approval, retry, and denial for a catalog and its redirects
on Android with a fixture and observe requests. Tests cover model retry,
host decisions, and blocking an unknown redirect before contact.

### AC: validate-plugin-returns

**Given** a plugin fixture with a valid search result and a malformed catalog
result, **when** its host calls run, **then** search receives its term and
page, and catalog validation reports its first malformed field. With a valid
picture chapter response, verify that its URLs arrive in source order.

Tests: `test/unit/host/calls.test.ts`, `PluginRunnerTest`,
`test/unit/pepper-carrot.test.ts`

## Open Questions

Does existing guidance about checksum verification refer only to stored
code? `PluginLibrary.kt` hashes received bytes locally. `PluginCode.kt`
uses that saved checksum to verify stored code.

---

This document follows <https://specscore.md/feature-specification>.
