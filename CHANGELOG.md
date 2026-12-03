# Changelog

**Languages:** **English** · [Русский](docs/ru/CHANGELOG.ru.md) · [简体中文](docs/zh/CHANGELOG.zh.md)

All notable changes to the Java binding are tracked here. Format based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions follow
[Semantic Versioning](https://semver.org/) with the pre-1.0 convention
that a MINOR bump is breaking.

This changelog tracks **binding releases**, not changes to the Ktav format
itself — for the latter see
[`ktav-lang/spec`](https://github.com/ktav-lang/spec/blob/main/CHANGELOG.md).

## Unreleased — 0.9.0 preparation

- Add native and standalone pure editing by textual path or literal segments: source splicing, preserved container forms, minimal readability transitions, comment protection, byte-identical no-op and semantic verification.
- Apply 0.9 source diagnostics and the pinned 412-case conformance corpus, including 72 diagnostic fixtures with raw UTF-8 byte locations and EOF opener spans.
- Native uses the immutable 0.9.0-candidate core pinned to its exact git revision, with C ABI 2; pure remains independent of native binaries. Package versions move to 0.9.0 in this candidate; nothing is published yet.

### Documentation

- Expand README examples for dotted and literal-key paths, mixed arrays, String/Integer identity, multiline unfolding, byte-identical no-op and BOM/CRLF/EOF preservation. Clarify 0.9 byte diagnostics, safe refusal, ABI 2 and standalone pure usage; these additions are part of the 0.9.0 candidate and are not published yet.

## Unreleased — 0.9.0 preparation

- Add pure-backend `insertValue` / `insertValueSegments`, `removeValue` / `removeValueSegments`, and `renameKey` / `renameKeySegments`, matching the native source-edit APIs. Insert requires an existing Object parent; remove retains empty ancestors; rename preserves value and order. Successful splices verify the intended tree, and unsafe source shapes fail with `EditUnsupported`. Insert/rename collisions report `EditAlreadyExists`. These APIs are part of the 0.9.0 candidate; package versions move to 0.9.0 and nothing is published yet.

## 0.8.1 — 2026-10-22

### Added

- **Pure-Java backend.** The new package `lang.ktav.pure`, behind the
  `PureKtav` facade, implements a full bidirectional backend in plain
  Java: `loads` / `loadsStrict` (over `byte[]` or `String`), `dumps`,
  `toStringForceStrings`, `emitCanonical`, `canonicalFromSource`, and
  the comment-preserving `format` — the same operation set as the
  native `Ktav`, producing the same `Value` tree and the same
  `KtavException` envelopes. Canonical output is pinned by
  `CrossBackendTest` in CI — that byte-for-byte contract holds for the
  reference writer; other writers follow the reference writer's
  documented layout. Pure mode never loads or downloads a
  native library; there is no global backend switch — the backend is
  chosen explicitly by the class you call. Limits mirror the core:
  nesting depth bounded by 256, i64 / binary64 scalar domains.
  Canonical floats follow § 5.9.8 (shortest round-trip); the writers
  are iterative (no emission depth limit) and `format` is LF-only.

### Changed

- **Rust core 0.8.1 upgrade.** The Rust workspace builds against the
  published `ktav = "0.8.1"` crate from crates.io (no path overrides),
  and the Java artifact version moves to **0.8.1** in step. The spec
  submodule pin moves to the spec 0.8.1 errata.

### Fixed

- **Spec 0.8.1 errata implemented in the pure backend.** An explicitly
  opened root compound that is never closed is diagnosed as
  `UnclosedCompound`; UTF-8 validation (§ 6.15) runs before the grammar
  and reports line numbers and a nonempty byte span over the raw
  bytes, so invalid input is never misdiagnosed as a grammar error;
  base prefixes on integer literals are lowercase-only (§ 5.2) —
  uppercase `0X`/`0O`/`0B` spellings such as `0X1A` are Strings, and
  the errata confirms this reading.
- Test suite and CI: a dual-backend corpus harness runs the spec
  conformance corpus through both backends; `CrossBackendTest` asserts
  roundtrips across them; a `test-pure` CI job runs the full pure
  suite with **no cargo build step at all**, proving the pure backend
  never touches the native library.

## 0.8.0 — 2026-09-27

### Added

- **`Ktav.format(String src)`** — a comment-preserving formatter over
  Ktav *source text*, not a `Value` renderer. It normalises the
  document's structural spelling to canonical form (§ 5.9) while
  keeping the trivia the canonical writer drops. Every comment survives
  verbatim; Ktav has no trailing comments (§ 3.4: a comment owns a
  whole line), so attachment is unambiguous. Blank lines survive as a
  grouping hint, but a run of two or more collapses to exactly one and
  blank padding immediately inside a bracket is dropped — which is what
  makes the transform a fixed point. Key order is never changed
  (canonical form has no sorting rule). For a document with no comments
  *and no blank lines* the result equals
  `Ktav.emitCanonical(Ktav.loads(src))`; the stronger condition is
  deliberate, since blank lines are no more part of the `Value` model
  than comments are.

  ```java
  Ktav.format("## the server\nserver: {host: a, port: 80}\n");
  // ## the server
  // server: {
  //     host: a
  //     port: 80
  // }
  ```

- **`KtavException` now carries the nine structured error fields** from
  the Rust core's error envelope: `getError()`, `getReason()`,
  `getLine()`, `getLineText()`, `getSpanStart()`, `getSpanEnd()`,
  `getPath()`, `getBody()`, `getCanonical()`, `getSpecSection()`.
  Absent information is `null` — which is why the numeric accessors
  return boxed `Long` rather than `long` — never a missing accessor.

  `getPath()` returns a `List<String>` of **exact decoded key segments,
  never a joined string**: a key literally named `a.b` is one segment
  and cannot be confused with a two-segment path.

  ```java
  try {
      Ktav.loadsStrict("version: 1.10\n");
  } catch (KtavException e) {
      e.getError();        // "LossyScalar"
      e.getBody();         // "1.10"
      e.getCanonical();    // "1.1"
      e.getSpecSection();  // "§3.6/§5.2"
  }
  ```

  The envelope names the two writer rejections apart:
  `"UnrepresentableAt"` when the writer can say where the offending
  node is (it also fills `getPath()`), `"Unrepresentable"` when it
  cannot. The `reason` code is identical in both, so a caller that only
  needs "the write was refused" matches on `getReason()`.

  The envelope is parsed by a streaming reader that never throws: an
  unrecognised payload degrades to a `Message`-class error rather than
  turning a diagnostic into a second failure.

- **`Ktav.canonicalFromSource(String src)`** — parses Ktav source and
  re-emits it in canonical form in a single native call:
  `emitCanonical(loads(src))` without the intermediate `Value` tree and
  its JSON-wire encode/decode round-trip. The two entry points agree
  byte for byte — verified over bigint integers, huge exponents, `-0.0`
  and long-mantissa floats, where the stored text form leaves nothing
  to diverge. Comments and blank lines do not survive, like
  `emitCanonical` itself.

### Changed

- **Error messages are now the core's own rendering.** `getMessage()`
  returns the envelope's `message` field verbatim — the same text the
  Rust crate and every other binding print for the same error — never
  a locally reassembled sentence and never raw JSON. Against a native
  library older than 0.8.0, which wrote no `message` field, the binding
  falls back to its own reconstruction. Callers matching on message
  strings should match `getError()` / `getReason()` instead — which is
  the point of the change.

- **The intermediate 0.7 cycle never shipped.** 0.7.0/0.7.1 existed only
  as internal milestones (ktav 0.7 tracking, `format_str`,
  `ErrorEnvelope`) and were superseded by this release; the dependency
  floor and the spec pin moved straight from 0.6.4 to **0.8.0**. There
  is no supported 0.7.x binding version and no v0.7.0 spec pin.

- Migrated `crates/cabi` to a single `ktav::declare_cabi!()` invocation
  (ktav's `cabi` feature) instead of a hand-rolled C ABI shim; the
  exported symbol surface is unchanged, so the Java API is unaffected.
  The 0.8.0 dependency floor and `v0.8.0` spec pin add § 5.2: a decimal
  with a redundant leading zero parses
  as a String, not an Integer.
- The artifact version moves to **0.8.0**, in step with the core and the
  specification; the prebuilt-library download fallback now targets the
  `v0.8.0` release asset.
- The conformance runner reads `spec/versions/0.8/tests` (it silently
  kept reading the stale `0.7` corpus after the submodule was re-pinned
  to `0.8.0` — the path was hardcoded, not derived from the pin) and
  executes every fixture category the corpus ships, including the new
  `strict-lossy/` (`loads()` must equal the lax value, `loadsStrict()`
  must throw with the matching reason, body and canonical form). A
  guard test fails the build if an unrecognized category directory
  appears under the corpus, so a future addition can't repeat this
  silently.
- Carried over from the unreleased 0.7 cycle (history — superseded by
  the 0.8.0 pin in the same window): `rust-version` raised to `1.71`
  (the ktav 0.7 MSRV); the runner began executing the `unrepresentable/`
  and `parseable-unrepresentable/` categories; `emitCanonical` output
  is compared byte-for-byte against every valid fixture's
  `.canonical.ktav` companion (spec § 5.9.10, § 5.9.8); the
  corpus-population guard came to cover every fixture category.

- Documentation: the README intro and quick start no longer describe
  Maven Central publication as "planned" — `io.github.ktav-lang:ktav`
  is published there by the release workflow on every tag. The
  key-escaping examples no longer use trailing `//` comments, which are
  not Ktav syntax (a comment is a `##` line, § 3.4). `examples/basic`
  was rewritten without the removed `:i` / `:f` typed markers, and the
  `Value` Javadoc describes lexical numeric inference instead of the
  marker syntax.

### Fixed

- **`ScalarRoot` and `NonFiniteFloat` now surface their normative
  § 5.9.0 reason codes.** These two unrepresentable Values could never
  reach the native writers — the JSON-wire boundary refused them first
  as opaque `Message`-class errors — so `getReason()` came back `null`
  and the conformance runner exempted both reasons from its assertions.
  The binding now rejects them itself with the envelope the core's
  writers produce: `error` `UnrepresentableAt`, the spec reason, the
  decoded key `path` to the offending node (empty for `ScalarRoot`),
  `spec_section` `§ 5.9.0`, and the core's own message text.
  `toStringForceStrings` still coerces non-finite floats to Strings
  rather than rejecting them.
- The conformance runner implements the § 8.5 runner contract: it loads
  `manifest.json`, rejects any schema version it does not implement, enforces
  the closed category set and exact fixture counts, and honours the
  `raw_bytes` flag — the invalid-UTF-8 fixture is checked against its
  oracle's `InvalidUtf8` expectation at the strict byte-to-String
  boundary. Invalid fixtures now compare `expected_error` from their
  JSON oracle instead of only asserting that some exception is thrown.
  A missing `ktav_cabi` or spec submodule fails the corpus tests
  instead of emitting passing skip tests.

## 0.6.4 — 2026-08-23

### Added

- **`Ktav.loadsStrict(String)`** — exposes strict numeric parsing through
  the Java API and the `ktav_loads_strict` JNA/C ABI symbol.

### Changed

- Tracks `ktav 0.6.4` and spec 0.6.4, including the normative float
  canonicalisation boundary and the `notation_boundaries` fixture.
- Native-library resolution now targets the exact `v0.6.4` release asset.

## [0.6.1] — 2026-06-05

- Docs: rewrite all README examples to spec 0.6 syntax (bare numbers instead of removed `:i`/`:f` markers; `##` comments instead of `#`).

## 0.6.0 — 2026-06-01

Sync to Ktav 0.6.0 — keys now support escaping.

### Added

- Keys process the full §3.7 escape set, with two new escapes:
  - `\.` → `.` (literal dot — does **not** split a dotted path)
  - `\:` → `:` (literal colon — does **not** act as the key/value separator)
- Examples: `a\.b: v` → `{"a.b": "v"}`, `a\:b: v` → `{"a:b": "v"}`,
  `x.y\.z: v` → `{"x": {"y.z": "v"}}`.

### Breaking

- A literal backslash inside a key now requires `\\` (previously `\` in
  a key was a plain byte). Rare in practice; per pre-1.0 SemVer this is
  a MINOR bump.

### Changed

- Tracks ktav-rust 0.6.0 / Ktav spec 0.6.0. Binding source unchanged —
  the escape change is internal to the Rust core and transparent across
  the JNA boundary.

---

## 0.5.0 — 2026-05-27

Implements Ktav spec 0.5.0. Tracks ktav-rust 0.5.0.

### Breaking

- Typed markers `:i` / `:f` removed. Numbers, booleans, and `null` are
  inferred from the lexical form (spec §§ 3.6, 5.2). Write `key: 42` for
  Integer, `key: 3.14` for Float, `key:: 42` to keep a String.
- Comments now use `##` (own line). A single `#` byte is content, not a
  comment.
- Bare integers and floats no longer parse as String — `port: 8080` yields
  `Value.Int("8080")`, not `Value.Str("8080")`.
- Lone `{` / `[` on the first content line opens a multi-line root Object /
  Array; the 0.1.1 JSONL-style semantic is removed.
- Key segments are trimmed of leading/trailing whitespace.

### Added

- **Inline compounds** `{k: v, …}` / `[i, …]` (spec § 5.8) with trailing
  comma, mid-value brace literal (§ 5.8.5), and nesting depth limit of 128.
- **Eight escape sequences** in inline scalars: `\\`, `\,`, `\}`, `\]`,
  `\{`, `\[`, `\n`, `\r` (spec § 3.7).
- **`Ktav.emitCanonical(Value)`** — render a Value as the deterministic
  canonical Ktav form (spec § 7), via the new `ktav_emit_canonical` C ABI
  export.

### Changed

- License: MIT → MIT OR Apache-2.0 (`LICENSE-MIT` + `LICENSE-APACHE`).
- Spec submodule: v0.5.0.
- ktav-rust dependency: 0.5.0.
- Conformance tests now run against `spec/versions/0.5/tests/`.

## 0.3.1 — 2026-05-10

### Added

- **Top-level Array support** (spec § 5.0.1, ktav 0.3.1) — first
  content line decides Object vs Array. `Ktav.loads` now returns
  `Value.Arr` when the document begins with array-item shapes (bare
  scalars, typed/raw markers, lone openers, multi-line openers); all
  prior 0.3.0-valid documents still parse to the same `Value`.
  `Ktav.dumps` accepts a `Value.Arr` at the top level as well.
- **`Ktav.toStringForceStrings(Value)`** — render any Value with every
  leaf scalar (typed integers `:i`, typed floats `:f`, booleans, and
  `null`) coerced to a String via the raw marker (`::`). Compounds
  preserve their structure. Useful for "everything is a string"
  dumps. Round-trips back through `loads` as the same set of String
  scalars.

### Changed

- **Picked up `ktav 0.3.1`** — tracks ktav 0.3.1 (additive). Spec
  submodule synced to `7256816` (spec 0.1.1).

### Native binary cache

- `NativeLoader.LIB_VERSION` bumped to `0.3.1`. Fresh download from the
  matching GitHub Release on first call after upgrade.

## 0.3.0 — 2026-05-08

### Changed

- **Picked up `ktav 0.3.0`** — tracks ktav 0.3.0. Spec submodule synced
  to `46d94a7` (tightened paren-string fixture handling).

## 0.2.0 — 2026-05-07

### Changed (breaking)

- **Picked up `ktav 0.2.0`** — multi-line strings now serialize in the
  indented stripped `( ... )` form by default. `:f 42` accepts integer
  literals (parsed as `42.0`). See the
  [`ktav` crate CHANGELOG](https://github.com/ktav-lang/rust/blob/main/CHANGELOG.md#020--2026-05-07).

  Code comparing serialized output byte-for-byte to a baked-in
  `((...))` literal must be updated. Round-trip is unchanged.

### Spec

- spec submodule synced (typed_float_integer_body fixture; oracle 42.0).

## 0.1.3 — 2026-05-03

### Changed

- **Picked up `ktav 0.1.5`** — the upstream Rust crate now exposes
  `Error::Structured(ErrorKind)` with byte-offset spans, retroactive
  `#[non_exhaustive]` on the error enums, and a public `ktav::thin`
  event-based parser. The Java binding's user-visible behaviour is
  unchanged: `KtavException` carries the same human-readable message
  (Display strings for the seven canonical categories are byte-
  identical to ktav 0.1.4 — verified by ktav's own pinning tests).
  Mapping `ktav::ErrorKind` to a structured Java exception hierarchy
  (`KtavMissingSeparatorSpaceException`, `KtavDuplicateKeyException`,
  etc.) is separate follow-up work tracked in the workspace's
  [`STRUCTURED_ERRORS.md`](https://github.com/ktav-lang/.github/blob/main/STRUCTURED_ERRORS.md).

Maven Central: `io.github.ktav-lang:ktav:0.1.3`.

## 0.1.2 — 2026-04-26

### Changed

- **Picked up `ktav 0.1.4`** — the upstream Rust crate's untyped
  `parse() → Value` path (which `cabi` uses) is now ~30% faster on
  small documents and ~13% faster on large ones, just from a one-
  line `Frame::Object` capacity tweak (4 → 8). Every `Ktav.loads`
  call benefits transparently.

Maven coordinates: `io.github.ktav-lang:ktav:0.1.2`. Pull via:

```kotlin
implementation("io.github.ktav-lang:ktav:0.1.2")
```

## 0.1.1 — Maven Central + review fixes

First publication to Maven Central as
`io.github.ktav-lang:ktav:0.1.1`. Pull via:

```kotlin
implementation("io.github.ktav-lang:ktav:0.1.1")
```

### Fixed

- `Ktav.callNative` wraps the JNA `Memory` in try-with-resources so
  the native buffer is released even if the FFI call throws (was
  leaking until the next GC finalizer pass).
- `Value.Obj` / `Value.Arr` defensive-copy in their compact
  constructor and expose unmodifiable views — the records were
  advertised as immutable but callers could mutate the entries map
  / items list through the accessor.
- `NativeLoader.download` now `fsync`s the body bytes through a
  `WRITE`-opened `FileChannel` before the rename, eliminating a
  cache-corruption window after crash.
- `NativeLoader.testOverride` is `volatile` for safe publication
  under JUnit parallel execution.
- `ConformanceTest` closes the `Files.walk` stream via
  try-with-resources before returning to `@TestFactory`, fixing a
  directory-iterator handle leak (manifested as `FileSystemException`
  on Windows).
- `SmokeTest.roundTripSimpleDocument` now asserts every key it
  inserts (`ratio`, `nested.inner` were silently unverified).

## 0.1.0 — first public release

First release. Targets **Ktav format 0.1**.

### Coordinates

Artifact group/name: `io.github.ktav-lang:ktav`. Maven Central
publication is planned; for now JARs ship as GitHub Release assets.

### Public API

- `Ktav.loads(String) -> Value` — parse a Ktav document.
- `Ktav.dumps(Value) -> String` — render a `Value` as Ktav text.
- `Ktav.nativeVersion() -> String` — version of the loaded `ktav_cabi`.
- `KtavException` — parse / render error with the native-side message.
- `Value` — sealed interface with seven variants (`Null`, `Bool`, `Int`,
  `Flt`, `Str`, `Arr`, `Obj`), mirroring the Rust crate's `Value` enum.

### Architecture

- **Native core** — the reference Rust `ktav` crate, wrapped with a tiny
  `extern "C"` C ABI (`crates/cabi`) and distributed as a prebuilt
  `.so` / `.dylib` / `.dll`.
- **Java loader** — JNA (no JNI compilation on the consumer side):
  the library is resolved at first call from `$KTAV_LIB_PATH` or
  downloaded once into the user cache from the matching GitHub Release
  asset.
- **Wire format** — JSON between Rust and Java, with `{"$i":"..."}` /
  `{"$f":"..."}` tagged wrappers for lossless typed-integer / typed-float
  round-trips and arbitrary-precision integers (`BigInteger`).

### Type mapping

| Ktav             | `Value` variant                                         |
| ---------------- | ------------------------------------------------------- |
| `null`           | `Value.Null.NULL`                                       |
| `true` / `false` | `Value.Bool`                                            |
| `:i <digits>`    | `Value.Int` (text form — arbitrary precision)           |
| `:f <number>`    | `Value.Flt` (text form — exact round-trip)              |
| bare scalar      | `Value.Str`                                             |
| `[ ... ]`        | `Value.Arr` (`List<Value>`)                             |
| `{ ... }`        | `Value.Obj` (`LinkedHashMap<String, Value>`)            |

### Platforms

Prebuilt native binaries ship for:

- `linux/amd64`, `linux/arm64` (glibc)
- `darwin/amd64`, `darwin/arm64`
- `windows/amd64`, `windows/arm64`

Alpine (musl) is planned for a follow-up.

### Test coverage

Runs the full Ktav 0.1 conformance suite (all `valid/` and `invalid/`
fixtures) on JDK 17 / 21 across Linux / macOS / Windows.

### Credits

Built on top of the reference `ktav` Rust crate. Dynamic loading via
[JNA](https://github.com/java-native-access/jna). JSON streaming via
[Jackson](https://github.com/FasterXML/jackson-core).
