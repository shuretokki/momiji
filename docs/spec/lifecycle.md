# Take a feature from idea through maintenance

Start with Momiji's [feature index](features/README.md). Read each specification
that covers your change and use Momiji's [contributor guide](../../.github/CONTRIBUTING.md)
for setup and checks.

## 1. Discover privately

Write a private problem note. Describe who is affected and what they are
trying to do. Walk through current behavior, review its specification,
and save what you learned, including reproduction steps or research.
Keep unsettled ideas and research private.

## 2. Agree on scope

Discuss expected outcomes and compare alternatives, including keeping
current behavior. Record your decision and why, what you exclude, and
which questions still need answers. Decide whether to proceed, defer,
or drop this idea. A rough idea can pause here with a private note,
before design or a full specification.

## 3. Choose and approve a design

Compare designs against current behavior. Check relevant states, including
loading, empty, error and recovery. For Android, check accessibility and
Less motion. Record which design and states you chose, resolve open design
choices, and get explicit design approval before proceeding. Use Momiji's
[design rules](../android/design.md), [shared parts](../android/parts.md),
and [motion guide](../android/motion.md).

## 4. Specify behavior

Write each behavior rule as a SpecScore requirement (`REQ`). Write observable
acceptance criteria (`AC`) with a starting state, an action, and an expected
outcome. Cover relevant saved state and failure cases. See Momiji's
[specification guide](README.md) and [Reader examples](features/reader/README.md).

## 5. Plan work and agree on publication

Split work into independently reversible changes. For each change, record
how to verify and revert it, and list its dependencies. Get separate
permission before filing public issues or posting public updates. Use GitHub
Issues for approved tasks you can verify independently. Link each issue to its
specification and track its status in GitHub Projects.

## 6. Approve and implement

Get explicit implementation approval before changing code. Reuse shared parts
where they fit. If no shared part fits, add one with a gallery sample and
note, and list it in [shared parts](../android/parts.md). For Android interface
changes, compare with Momiji gallery in light and dark themes and record
what you checked, or explain why a gallery check does not apply. Update
requirements and acceptance criteria in each change that alters behavior.

## 7. Review evidence

In each pull request, identify affected `REQ` and `AC` entries and describe
changed and preserved behavior. Link to shared parts and gallery examples you
used, where relevant. Attach evidence with check scope and results, and record
any gaps or blocked checks. For a regression, show that a focused test or
repeatable walkthrough fails before your fix and passes after it.

## 8. Preview and accept

When a preview can answer a user-facing question, provide a build or a
walkthrough with steps and expected outcomes. Ask users to try affected
flows. Record which outcomes they accept and which need revision. For
changes where a preview adds no evidence, record why.

## 9. Approve merge and release separately

Get explicit approval and confirm all required checks pass before merging
your feature pull request. Get separate explicit release approval and confirm
required checks pass before merging Knope's release pull request. After its
workflow completes, verify that GitHub shows a published release for your
expected version and that both signed Android editions are available.
See [maintainer release guidance](../../.github/CONTRIBUTING.md#for-maintainers).

## 10. Maintain or retire behavior

Reproduce and triage reported regressions against documented behavior.
If you plan to retire a feature, record who and what data it affects,
what users can switch to, how saved data migrates, and how you will verify
upgrades. Update specifications and user guidance when behavior changes.

## Pause or resume work

If you defer agreed requirements, save them and their acceptance criteria in
a private draft. Record open choices, exclusions, and a trigger for revisiting
this work.
Keep this draft and unsettled research private. Get explicit publication
approval before putting any deferred material in Git or a tracker. A deferred
draft does not authorize scheduling or coding. Before resuming, refresh
assumptions about design, platform behavior, dependencies, privacy, and tests.
Confirm scope again and revisit approvals affected by changed assumptions.

## Match effort to risk

For small polish, record your choice in a short note and verify it with a
focused visual check. For a regression, use existing requirements to define
expected behavior and show before-and-after evidence. For a large feature,
compare designs, document behavior, plan reversible changes, and preview
affected flows. Keep approval decisions explicit at every size.

For example, Reader's Less motion setting keeps chapter-pull ring progress
and label and icon changes, with chapter movement and ring scaling off.
If a regression brings back scaling, reproduce it on Android with Less
motion on. After your fix, repeat that check to confirm that scaling stops
and ring progress still works. Use `PullStateTest` for threshold and release
logic. [Reader acceptance criteria](features/reader/README.md#acceptance-criteria)
