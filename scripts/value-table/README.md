# Compare item values on a disposable server

This probe loads the valuation code from FinalTECH 3.0.18 at
`cfd78995a061339a7f9160d9f6056440706737ae` under a different class name.
It compares the original against both the running candidate's startup table
and a fresh candidate table in the same JVM. It checks the complete input and
output maps, the ordered lists of IDs grouped by output value, all original
recipe stack amounts and two cases with the same template in three slots.
The plain template must group to nine items. Adding an integer persistent
key must leave the three groups separate. The probe also checks that different
IDs and extra string metadata stay separate and that a missing ID is repaired
on detached copies while the original remains unchanged.

The probe performs extra registry traversals on the server thread and reads
private tables for comparison. **Never install it on a live server.** A test
may take several seconds or trigger a watchdog warning. Keep the watchdog
enabled. Investigate the exact stack and time of any warning.

## Setup

1. Use a fresh, disposable, whitelisted Java server with `server-ip=127.0.0.1`.
   Admit no players. Install one test build of FinalTECH, its exact Slimefun
   Legacy dependency, the remaining addon fixtures and their dependencies.
   Keep backups, players, credentials and production worlds out of this fixture.
2. Use JDK 25 and a checkout containing the baseline commit. From the repository
   root run the command below with absolute paths. Supply only the candidate
   FinalTECH jar, the Legacy jar, the patched server jar and server libraries
   on the classpath. The probe builds separately from Maven and does not start
   a server.

   ```sh
   bash scripts/value-table/build.sh NEW_OUTPUT_DIRECTORY "$CLASSPATH"
   ```

3. Place only the resulting `ValueProof.jar` in the disposable plugins directory.
   Start the server with `-Dfinaltech.disposable=true` and
   `-Dfinaltech.expectedItems=10923` before `-jar` for the v86 r164 Purpur
   26.4 or 26.4.1 fixture. Determine the expected registry size independently
   for any other bundle. Use `-Dfinaltech.baselineFirst=true` on a separate
   fresh run to reverse measurement order.
4. Require the pinned server build, all expected plugins and exactly one
   `COMPARISON PASS` after the three map comparisons and the integer-key test.
   Stop cleanly and inspect the complete log. An exception, mismatch, missing
   output or watchdog warning requires investigation even if the JVM exits
   successfully. Never ship the probe or the reference class.

The timings cover a single in-process calculation per implementation. JVM
warm-up, garbage collection, configuration and registry order can affect them.
Use these comparisons for correctness. Measure server startup and sustained
tick performance independently.
