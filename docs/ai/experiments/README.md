# AI experiment catalog

Every A/B and benchmark run of the AI gets a folder under `runs/` and a row in [INDEX.md](INDEX.md). The aim is
to see, over months, whether the AI is getting stronger or weaker, and which changes did it.

## What each kind of run can tell us

| Kind | How it runs | What it measures | What it cannot measure |
| --- | --- | --- | --- |
| **A/B** (`-Dai.selfplay.ab=X,...`) | Half the seats play with experiment X off, half with everything on. The paired game swaps the halves on the same seed. | The marginal value of X, at that commit, against the rest of the AI at that commit. | Growth over time: the control seats are "today's AI minus X", not an older AI. |
| **Snapshot continuation** (`ContinuationAbExperimentTest`, kind `snapshot-continuation`) | Games are snapshotted at chosen rounds. From each snapshot, two arms play a short horizon on the same seed, each treating a different half of the seats. | The same marginal value of X as an A/B, but on VP gained over the horizon. It is cheaper, and pairs the experiments never touched score exactly 0. | Whole-game effects past the horizon. Its rows are not comparable with whole-game A/B rows. |
| **A/A** (`-Dai.selfplay.ab=none`) | Same pairing, no difference between the halves. | Whether the pairing holds: both games of a pair must be the same game, and the batch fails if they are not. | Anything about strength, or the noise of a real A/B. |
| **Benchmark** (`-Dai.selfplay.record=true`, no A/B) | All seats run the same code on a fixed protocol. | Health over time: games that finish, stalls, final round, table points, speed. | Strength. When every seat plays the same AI, a better AI does not score more; it only changes the tempo of the table. |
| **Ladder** (not built yet) | Some seats run the current build, some a frozen older build. | Real growth or decline: the current AI head to head against an anchor. | — |

So:

- A/B rows tell us **which changes help**. Read them per row and never add them up: experiments interact, flags are
  removed once a change is settled, and a lot of work lands without a flag.
- Benchmark rows tell us **whether the AI still plays whole games well and fast**. Compare a row only with rows on
  the same protocol (the same harness, seed, game count and factions).
- Neither one is a strength curve. That needs the ladder: the current AI against a frozen anchor build in the same
  game. It is the planned next step; see [Open work](#open-work).

## How A/B sides are assigned

A whole-game A/B runs in pairs: slots `2k` and `2k+1` share seed `base + k`, the same factions in the same seats and
the same objectives. One game of the pair plays a half of the table as control, the other game swaps the halves. That
swap is the only difference inside a pair, so a pair's difference is a clean paired comparison.

Which half is control changes from pair to pair (`AbSides`, since commit `603cccfaae`). Pair `k` looks at every way to split
its table in halves (10 for six seats) and takes the one whose same-side and opposite-side faction pairs the earlier
pairs of the batch used least; ties are broken by a shuffle seeded from the batch seed and `k`. The earlier pairs are
recomputed from pair 0 out of the batch's seating, so parallel games and a game replayed alone from
`-Dai.selfplay.firstslot` get the same split, and the same seed always gives the same splits. Over a batch each
faction is treated alongside, and against, varying factions: with the 8-faction capacity pool, the 8 pairs of one
16-game run already put every two factions on the same side and on opposite sides, and with six fixed factions 6
pairs do (`AbSidesTest`). Over a long batch each faction pair shares a side about 2/5 of the time, as a random split
would.

Before that, the split was fixed: seats 0, 2, 4 were control in the even game and 1, 3, 5 in the odd one. With an even
faction pool moving an odd step per game, seat parity followed pool parity and the same factions always shared a
side: the capacity runs of 2026-12-02..04 seated Sol, Naalu, Nekro and Sardakk against L1Z1X, Letnev, Hacan and
Jol-Nar in all 48 games. Per-faction lines of runs whose code lacks `603cccfaae` are confounded that way (one
faction's gain is its usual opponent's loss); only the table-wide estimate is sound. Go by the commit in `run.json`, not
by the date: the fix reached the AI PR branch on 2026-12-14, and side branches have it only once they merge that
branch. To check a run, use `git merge-base --is-ancestor 603cccfaae <commit>`. `-Dai.selfplay.ab.sides=alternate`
restores the old split, to replay such a batch from its seed.

## What the two games of a pair share

Both games have the same seed, name, clock start, seats and seat ids, and one thread plays them one after the other.
Until an experiment changes a decision they are the same game, so a pair it never touches scores exactly 0. The batch
prints how many pairs differ ("A/B pairs whose two games differ"), which shows how often the experiment mattered. Once
one decision differs, the two games drift apart and the pair is as noisy as before.

Runs recorded before 2026-12-22 named the two games `…a` and `…b`. The AI seeds seat ids, agenda forecasts and combat
delays from the name, so those pairs could differ even where the experiment did nothing: SCORING_WINDOWS changed no forecast in
the 8 games checked, and its run still read -0.19 ± 0.13 VP.

## What a run folder holds

`AbRecord` (`src/test/java/ti4/ai/runtime/AbRecord.java`) writes it at the end of every A/B batch of
`AiSelfPlayTest#sixAiSeatsPlayFullGames` or `RoundTwoSelfPlayTest#playTwoRounds`, of every snapshot continuation
run of `ContinuationAbExperimentTest`, and of every batch run with `-Dai.selfplay.record=true`. In INDEX.md a snapshot
continuation shows as "snapshot continuation: …". Its points column is the VP gain difference with the error over
games, and its last column is where the continuations stopped.

| File | Contents |
| --- | --- |
| `run.json` | Code state: commit, branch, worktree, uncommitted files. Setup: harness, games, threads, base seed, experiments under test, experiments known and off by default, every `ai.*` property, machine and JVM. Batch: endings, average final round, leader and table points, wall time and ms per tick. A/B estimate: point difference and win share with standard error, t and n, plus unfinished games. Also the question and verdict. |
| `pairs.csv` | Snapshot continuations only, one row per pair: seed, snapshot round, continuation, each arm's difference, the pair value, whether the pair was untouched, the seats arm A treated, and each arm's VP gains. |
| `games.csv` | Whole-game runs only, one row per seat per game: slot, seed, pair, ending, whether it counts, round, ticks, wall seconds, faction, role (control, treatment or none), points and won, then per game whether Styx was on the map (`styx_in_game`), the faction holding it at the end (`styx_holder`, empty for none or neutral) and whether that holder won (`styx_holder_won`). New columns are appended at the end. |
| `uncommitted.patch` | Only when the tree was dirty: the diff against the commit, so the exact code can be rebuilt. The catalog itself is left out. |
| `console.log.gz` | Everything the batch printed, including the agenda A/B lines and every tracker summary. Above 2 MB it is saved as `console-full.log.gz`, which git ignores, so it stays only on the machine that ran it. |
| `README.md` | Question, code, setup and results. The question and verdict are filled in by hand. |

Switches:
- `-Dai.selfplay.record.label=...` names the folder. The default is the experiments under test, or `benchmark`.
- `-Dai.selfplay.record.question="..."` writes the question for you.
- `-Dai.selfplay.record=false` skips recording.
- `-Dai.selfplay.record.dir=...` moves the catalog.

## The run queue

Several sessions want A/B runs at once. Run side by side, they slow each other down, so wall times mean nothing and
games hit their time limits. So every A/B, A/A, snapshot continuation and benchmark goes through one queue for the
machine, [scripts/ai-ab-queue.mjs](../../../scripts/ai-ab-queue.mjs), and never straight through `mvn`.

```
node scripts/ai-ab-queue.mjs submit --label win-break --hours 2.5 --by <session> --question "Keep if points >= 0" -- -Dtest=AiSelfPlayTest#sixAiSeatsPlayFullGames -Dai.selfplay.full=true -Dai.selfplay.games=24 -Dai.selfplay.threads=10 -Dai.selfplay.seed=9000 -Dai.selfplay.ab=WIN_BREAK_DENIAL
node scripts/ai-ab-queue.mjs approve <id>
node scripts/ai-ab-queue.mjs list
node scripts/ai-ab-queue.mjs wait <id>
```

- **One queue, one runner.**
  - The queue lives in the repository's common git folder (`.git/ai-ab-queue`), so every worktree sees the same one.
  - A single runner plays the jobs one at a time, in the order they were approved.
- **Frozen code.**
  - `submit` refuses uncommitted changes under `src` or `pom.xml`.
  - The runner plays the job's commit from its own detached checkout, `.claude/worktrees/ab-run-<id>`, and removes it
    afterwards. The submitting session can keep editing and building its worktree while the job waits or runs.
- **The user's yes stays in the loop.**
  - A job waits as `awaiting-approval` until `approve`, which starts the runner if none is up.
  - Use `submit --approved` only when the user has already said yes to that run.
- **Status.**
  - `list` shows what runs, what waits, and when each should start and finish.
  - A job without `--hours` borrows the median time of past runs of the same command.
  - `wait <id>` blocks until the job ends and prints its record folder. A session runs it in the background to be told
    when its job is done.
  - `cancel <id>` drops a waiting job, or stops a running one with its whole process tree.
- **The record.**
  - The run is written to the submitting worktree's catalog, labelled with `--label` and `--question` unless the Maven
    arguments set their own.
  - The runner adds a `queue` section to its `run.json` and README.md: wait after approval, run time including the
    build, estimate, exit code and the machine's load.
  - Load is sampled every 5 minutes: CPU, and the other Maven builds running beside the job. Test suites stay outside
    the queue, so a run that shared the machine with a suite says so here.
- **Logs.** Each job's Maven output is in `.git/ai-ab-queue/logs/<id>.log`, and the runner's own log is in
  `.git/ai-ab-queue/runner.log`.

The script's tests run with `node --test scripts/ai-ab-queue.test.mjs`.

## Running an A/B so the record means something

1. **Freeze the code.**
   - Commit first, then submit the run to the queue, which plays that commit from a checkout nothing else builds in.
   - A run outside the queue must use a worktree nothing else builds in, and must never recompile under a running
     batch. A `+dirty` commit in the index means the patch is the only way to rebuild that code.
2. **Ask first.** Get the user's yes for the run, as for every long self-play run, then `approve` it.
3. **Decide the bar in advance.** Write it in the question, e.g. "keep if points ≥ 0 and no harm in win share".
   - Pairs an experiment touches have a spread of about 0.8 VP, or ±0.23 VP at 12 pairs, so 12 pairs only see big effects. About 35 pairs are needed for 0.3 VP.
4. **Fix the seed.** Pass `-Dai.selfplay.seed`, so a later run can repeat the same games. Confirm a surprising result
   on a second seed.
5. **After the run:**
   - Fill in the question and verdict in the run's README.md and its INDEX.md row.
   - Commit the folder with the code it measured.
   - Name the run in the commit that keeps, changes or removes the experiment.

## Benchmark protocol

Run it after each milestone, with the same command every time, so the rows line up:

```
node scripts/ai-ab-queue.mjs submit --label benchmark-full-24 -- -Dtest=AiSelfPlayTest#sixAiSeatsPlayFullGames -Dai.selfplay.full=true -Dai.selfplay.games=24 -Dai.selfplay.threads=10 -Dai.selfplay.seed=9000 -Dai.selfplay.record=true -Dai.selfplay.record.label=benchmark-full-24
```

Watch:
- unfinished games (stalls, loops, limits), which should be 0;
- the average final round, leader points and table points, which should be stable;
- ms per tick, where lower is better.

A jump in these is a regression to explain, not a strength result.

## Open work

- **Ladder.** Run the current AI against a frozen anchor build in the same games.
  - Each anchor is an archived build of `ti4.ai`, loaded through its own class loader for its seats.
  - Paired seeds work as in A/B, and each new anchor is rated against the previous one.
  - This is the only design here that gives a strength curve.
- **Games against humans.** Record AI results in human games as the outside check on the curve.
- **Trend view.** Plot the benchmark rows and the A/B rows by date, read from each `run.json`, once there are enough
  rows.
