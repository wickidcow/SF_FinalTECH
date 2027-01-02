# Check ticker setup on a disposable server

The Basic Logic Factory includes a valid Bug in its guide recipe. Older builds
rendered the guide for every ticking machine during startup. Each match could
rewrite the validation seed in config.yml. This probe checks that the original
ingredient still verifies, the guide still displays a valid Bug, the seed stays
the same and the normal storage unit gets its default ticker adjustment.
It also checks the list and array recipe helpers before and after startup.
Two ordinary stacks must fill one slot and leave the correct remainder.
An unbreakable variant must keep its own slot, and changes to the results
must leave all source stacks intact. A read-only Legacy ingredient with a
persistent tag must fill the matching tagged stack, leaving plain stock
untouched. Both merge helpers must retain the tag on the overflow stack.

Require two `CARD_VARIANTS_PASS` messages. A recipe without substitutions
must still register two independently mutable entries in the same order.
The probe checks split counts and integer versus long item metadata. It also
checks the water bucket return, the water card substitution and a single
bucket recipe that needs no alternate entry. A sparse grid with a single
read-only ingredient must retain its exact count and metadata in both
entries, even when one entry is edited.

Advanced recipes must keep typed stock separate, combine exact amounts and
retain their metadata after the source changes. Both crafting directions must
reject the wrong stock and accept the complete recipe. Weighted recipes must
preserve a Slimefun definition, a Bukkit copy and a read-only view with their
original components, combined amount and unchanged output weight.

Check both access orders on prepared recipe ingredients. Adding metadata to
an exposed plain stack must leave the original metadata empty. Reading metadata
before editing a tagged stack must preserve the captured value. Replacing the
exposed stack must also preserve that value until the wrapper is refreshed.
The single-output case must retain both recipe indices even after the first
entry is edited.

1. Use an empty, whitelisted Paper test server bound to `127.0.0.1`. Use default
   FinalTECH settings, including delayed ticker registration. Use a disposable
   world and no production data.
2. Build FinalTECH with the matching Legacy API. Include those two plugin JARs
   and the server libraries on an absolute Java classpath. With JDK 21 or newer
   run `bash scripts/ticker-recipes/build.sh "$OUT" "$CLASSPATH"` using a new
   output directory.
3. Install the probe JAR alongside both plugins. Start the server with
   `-Dfinaltech.disposable=true`. Require `RECIPE_MERGE_PASS` and `ADVANCED_INPUTS_PASS`
   at enable and after 100 ticks. Also require `TICKER_RECIPES_PASS` at 100 ticks,
   then stop cleanly and repeat with the same configuration. A missing marker
   or `TICKER_RECIPES_FAIL` requires investigation. Check that the saved seed
   also stays unchanged between restarts. Keep its value private.
4. For performance measurements leave the probe out. Use the same addons,
   settings, CPU limits and load timing for both builds. Compare the longest
   tick during registration, watchdog traces and ordered ticker changes.
   Check saved items and Doctor diagnostics separately.
