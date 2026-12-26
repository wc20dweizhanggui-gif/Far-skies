# Contributing to Far Skies

Use this repository’s Issues for bugs and ideas specific to the fork. Search existing reports first. A useful reproduction starts with the world preset, seed, signal and face, then gives the shortest steps to see the problem.

## Testing changes

1. Follow the [build instructions](MANUAL.md#build). Keep downloaded dependencies and the original Cubism JAR outside version control.
2. Run the archive audit and relevant [regression tests](TESTS.md). Use a copy of a save when testing upgrades.
3. For generator changes, check a new seed and a previously charted destination. For flight changes, check supply counts before and after a completed jump and a cancelled jump.
4. In a pull request, describe what players will notice, the versions tested and any effect on existing saves. Include before and after screenshots for visual changes.

Keep private server addresses, personal paths, login tokens and full world saves out of public reports. Credit all third-party work and describe significant AI contributions.
