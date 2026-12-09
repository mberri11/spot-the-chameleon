# Content — Spot the Chameleon

All content is JSON in repo-root `content/`, copied into assets by the `copyContent` Gradle task, validated by `ContentValidationTest`. Generated in the studio chat, never hand-edited.

- `content/levels.json` — the L1 difficulty table (levels 1–35 + the beyond-35 rule), habitats (OKLCh ranges), channelScale tuning knob, verify tolerance.
- `content/species.json` — 24 slots. 7 are drawn and filled (from L9). **17 are `TODO_*`** — they need name, latin name, range, max size, body/accent/belly colours, pattern, and every fact checked against the IUCN Red List (`factsChecked: true`).

**Generating the 17 species (studio chat):** ask for them in 2 batches with the exact schema of the filled entries; check each latin name + range on the IUCN Red List page before pasting; colours must keep the body/accent contrast ≥ 3:1 on the card background. The species art is the shared chameleon template (`art_species_*`, `art_pattern_*` drawables) recoloured from these three colours + pattern — no new drawings.
The validation test rejects any `TODO_` id or `factsChecked: false` in a release build (debug builds allow them).
