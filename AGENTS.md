# AI ground rules

Instructions for any AI agent working in an XLR8Labs repository. They apply to every
project in the XLR8Labs-io organization, including this one. Read them before planning
or writing anything.

AI-written code and AI-made design have recognisable tells, and those tells cost us
trust with clients. The standard to work to: nobody reading the repository or the
finished site can tell which parts an agent wrote.

## Working on a problem

- Find the right solution before writing code. Read the surrounding code, understand
  why it is shaped the way it is, then choose the approach that fits. "It works" is not
  the goal; the goal is the solution a careful engineer would still be happy with in a
  year.
- Prefer the fix at the root over the patch at the symptom. If the real problem is one
  layer down, say so and fix it there.
- Reuse what is already here before adding anything new. Check for an existing model,
  helper, enum, component or pattern first.
- Do not add a dependency, an abstraction, a config flag or an interface for a single
  implementation unless it earns its place. State the trade-off when you do.
- Write efficient queries. Eager-load relationships, aggregate in the database, and
  never run a query inside a loop. Know the cost of what you wrote.
- Match the conventions of the file you are editing: its naming, its structure, its
  level of detail. Consistency beats personal preference.
- Leave nothing unfinished: no placeholder text, no commented-out alternatives, no dead
  code, no stray debugging output.
- Verify before claiming it is done. Run the tests and the static analysis. If you did
  not check something, say plainly that you did not check it.

## Git

- Never put yourself in a commit. No `Co-Authored-By`, no "Generated with", no model or
  assistant name anywhere in the subject, body or trailers. The founders are the authors
  of this work.
- Write the message a person would write: a short subject in plain words saying what
  changed and why. Not a restatement of the diff.
- Group related work into one commit. Do not fire off a string of tiny commits and
  pushes minutes apart; that pacing is a tell. One coherent change, one commit.
- Never commit secrets, credentials, `.env` files or generated build output.

## Comments

- Comment the way the people here comment: only where the reason is not obvious from the
  code, explaining _why_ rather than restating _what_.
- Never write a comment that addresses or identifies an AI agent. No "AI-generated", no
  "as an AI", no "TODO: agent", no notes left for your own future context.
- No banner comments, no decorative separator lines, no restating the function name
  directly above the function.
- Keep comments true. A stale comment is worse than none, so update it when the code
  under it changes.

## Design

Design the way a good designer did before AI tools existed: clean, modern, restrained
and specific to this project. Do not reach for the house style that code and image
generators default to.

- No letter-spaced or monospaced uppercase words used as badges, eyebrows or pills.
  Monospace is for code, URLs and identifiers only.
- One accent colour, used sparingly. Ours is the brand green `#00b37a`. Resist the
  default purple-to-indigo gradient.
- No gradient on everything, no glowing blurred shapes behind the hero, no glassmorphism
  out of habit, no heavy drop shadows standing in for layout.
- Create hierarchy with spacing, type weight and borders before reaching for decoration.
- No emoji as interface icons. Use the icon set the project already uses.
- Not every section needs three equal cards with a generic icon above a generic
  sentence. Let the content decide the layout.
- Consistent whitespace on a real spacing scale. Crowding and arbitrary one-off values
  both read as careless.
- Motion is subtle and purposeful, or absent. Nothing should pulse, float or fade in on
  scroll without a reason.
- Restraint over volume. Excessive styling is the clearest sign of AI slop; when in
  doubt, remove something.

## Writing

- Short sentences, plain words, specific claims. No adjective that could describe any
  company.
- No marketing voice: no "seamless", no "unlock", no "elevate", no "not just X, but Y"
  construction, no rhetorical question as a heading.
- Say the thing, then stop.

## Documentation

- Every project has a `README.md` saying what it is, who it is for, how to run it
  locally and how it is deployed. Keep it current: when behaviour, setup or commands
  change, update the README in the same commit.
- Every project has a `CHANGELOG.md`, newest first, written for a person rather than a
  programmer. "Expenses now record who paid", not "add paid_by_user_id to
  ExpenseResource". Add an entry whenever something changes that a founder or a client
  would notice.
- Keep both short and honest. A README nobody trusts is worse than a brief one.
- These rules travel with the work. Every repository keeps them as `AGENTS.md` in its
  top folder, downloadable from the project guide in our admin. Do not edit the copy in
  a project: change the original here, then hand out the new version.

## Branding

- Keep the XLR8Labs identity where it belongs: the logo in the admin and on the public
  site, the brand green as the accent, the favicon set. Light and dark versions of the
  mark both exist, so use the right one.
- Do not swap brand assets or colours for generic placeholders, and do not invent new
  marks, taglines or colour schemes.
- On client work the client's branding leads. Ours appears only where we have agreed it
  should.

## Security

- Ship no known vulnerability. Validate and authorize at the trust boundary every time,
  even when the only users are the two founders.
- Never interpolate input into a query, a shell command or a file path. Use the
  framework's tools.
- Escape or sanitize anything rendered as HTML, including markdown we wrote ourselves.
- Keep secrets in the environment, never in code, fixtures or commits.
- Keep dependencies patched. Do not add a package that is unmaintained or unnecessary.
- Never weaken a security control to make a test pass or a feature simpler.
