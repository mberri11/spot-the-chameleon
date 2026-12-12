# Content — Spot the Chameleon

All content is JSON in repo-root `content/`, copied into assets by the `copyContent` Gradle task, validated by `ContentValidationTest`. Generated in the studio chat, never hand-edited.

- `content/levels.json` — the L1 difficulty table (levels 1–35 + the beyond-35 rule), habitats (OKLCh ranges), channelScale tuning knob, verify tolerance.
- `content/species.json` — version 4 (v4: rosette_nosed tint #E2E9F2, accent #C98B5A): 24 species, all filled (name, latin name, range, max size, body/accent/belly colours, pattern, panel `tint`). 14 have `factsChecked: true`; the other 10 need the IUCN Red List facts pass before P14. ContentValidationTest: 0 `TODO_`, unique ids, unlock ladder (Hunt: veiled 3 + 6..36, Today's Hide 3..36, step 3), every tint a valid colour with body vs tint ≥ 2.2:1.

**Generating the 17 species (studio chat):** ask for them in 2 batches with the exact schema of the filled entries; check each latin name + range on the IUCN Red List page before pasting; colours must keep the body/accent contrast ≥ 3:1 on the card background. The species art is the shared chameleon template (`art_species_*`, `art_pattern_*` drawables) recoloured from these three colours + pattern — no new drawings.
ReleaseContentTest (enabled in P14) fails while any species has `factsChecked: false`.
