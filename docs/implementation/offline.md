# Offline JVM installation

Use JDK 25. From a source checkout, prepare a dedicated dependency cache once with `./mvnw -Dmaven.repo.local="$CUPPING_M2" clean verify`. This step can access the configured Maven repositories and downloads the wrapper distribution on first use. Repeat offline with `./mvnw -o -Dmaven.repo.local="$CUPPING_M2" clean verify`. Set `CUPPING_M2` to the directory selected for the cache.

Run `python3 scripts/package.py --repository "$CUPPING_M2"` to assemble the local ZIP in `target/`. Verify its adjacent SHA-256, unpack into a dedicated directory and run `shasum -a 256 -c SHA256SUMS` there. The archive contains the library, CLI, three Jackson runtime JARs with their notices, and a POSIX launcher. The installed scanner requires Java 25 and reads one local input. Python and Maven are build or test tools.

```sh
bin/cupping version
bin/cupping scan examples/sample.gguf
bin/cupping scan examples/upload-42.part --reference examples/reviewed.json --json
```

Generate the small inert examples from a checkout with `python3 scripts/fixtures.py "$FIXTURES"`. The last example reports an unreviewed template and exits 2. For other launchers use `java -cp "lib/*" org.dynamisengine.cupping.cli.Main` with the same arguments. Direct scans run with the operator's privileges. Service admission requires its own qualified isolation and storage controls.
