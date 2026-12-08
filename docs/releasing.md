# Releasing

How a Cabin version reaches Maven Central and GitHub. Policy (SemVer, one
version for every artifact, support window, stability labels) is in
[ADR 0010](adr/0010-release-and-support-policy.md).

**Status:** publishing is set up and checked locally. No version has been
tagged or uploaded yet.

## Coordinates

All seven library modules publish under `dev.decoupled.cabin` at the single
`VERSION_NAME` in `gradle.properties`:

| Artifact | Contents |
| --- | --- |
| `cabin-tokens` | Generated tokens and looks; no UI framework |
| `cabin-compliance` | Restriction Engine and `Signal`; no UI framework |
| `cabin-foundation` | Size classes, shared state and actions; no UI framework |
| `cabin-views` | Theme Kit, bars, Views components |
| `cabin-compose` | Compose theme, looks and `compose.kit` |
| `cabin-screens` | Opt-in reference screens |
| `cabin-gauges` | Opt-in cluster gauges |

Each ships a release AAR, a Gradle module file, a POM, a sources jar and an
empty javadoc jar. `catalog` and `samples/` never publish. Soong module names
(`CabinTokens`, `CabinViews`, …) are unaffected.

## Check locally

```bash
./gradlew publishAllPublicationsToLocalBuildRepository   # writes build/repo
python3 tools/check_publication.py                        # seven artifacts, POMs, rule 2
```

## Cut a release

1. Move the `Unreleased` items in `CHANGELOG.md` under `## [X.Y.Z] - date`
   and set `VERSION_NAME=X.Y.Z` in `gradle.properties`.
2. Run `tools/quality.sh` and the local check above.
3. Commit, then tag `vX.Y.Z` and push the tag. The
   [release workflow](https://github.com/decoupled-dev/cabin/blob/main/.github/workflows/release.yml)
   then:
   - fails unless the tag matches `VERSION_NAME` and the changelog has the
     section;
   - runs the full quality pipeline;
   - signs and publishes to a local repository and checks it with
     `tools/check_publication.py --signed`;
   - uploads that repository to the Central Portal as a bundle that waits for
     a manual **Publish** (skipped when the Central secrets are not set);
   - creates a GitHub release with the catalog APK, a CycloneDX software bill
     of materials, `NOTICE` and the changelog section. `0.x` releases are
     marked pre-release.
4. Review the bundle in the Central Portal and publish it.

## One-time setup

- A Central Portal account with the `dev.decoupled` namespace verified (DNS
  TXT record on `decoupled.dev`).
- A signing key published to a key server.
- Repository secrets: `SIGNING_KEY` (ASCII-armored private key),
  `SIGNING_PASSWORD`, `CENTRAL_USERNAME`, `CENTRAL_TOKEN` (portal user token).
