# Content pack format

A content pack is a UTF-8 JSON file in `app/src/main/assets/content/`, listed in `BUNDLED_PACKS` (`data/content/ContentInitializer.kt`). `sample_pack.json` is a complete example; `history11_pack.json` also uses `visuals`. The parser (`data/content/ContentPack.kt`) rejects the whole pack if anything is wrong; `ContentPackTest` checks the bundled file.

## Before adding real material
Add only material you have the right to distribute. NCERT textbooks are copyrighted: get written permission or a licence first. Record it in `source.license`, and have a teacher and a Tamil reader review the text. Set `isSample` to `false` only for approved material: it removes the "sample" notice.

## Fields
| Path | Value |
|---|---|
| `formatVersion` | `1` |
| `packId` | ID of the pack; never change it |
| `version` | Whole number. **Raise it whenever the content changes**, or devices keep the old copy |
| `source` | `id` (never change it), `title`, `publisher`, `edition`, `license`, `isSample` |
| `books[]` | `id`, `classLevel` (6 to 12), `subject` (a name from `Subject` in `Curriculum.kt`), `chapters[]` |
| `chapters[]` | `id`, `number`, `title`, `sourceRef` (chapter or pages of the source), `topics[]`, `notes[]`, `questions[]`, `visuals[]` |
| `topics[]` | `id`, `title`, `body`, `concepts[]` (`id`, `title`, `body`) |
| `notes[]` | `id`, `kind`, `title`, `body` |
| `questions[]` | `id`, `type`, `text`, optional `explanation` (read out in the audio quiz), `answers[]` (`id`, `text`, `correct`) |
| `visuals[]` | optional; `id`, `type`, `title`, `items[]` (`id`, `title`, optional `label` and `detail`), and for comparisons `columns[]` (`id`, `title`) and `items[].cells[]` (`id`, `title`) |

- `title`, `body`, `text`, `explanation`, `label` and `detail` are always `{"en": "...", "ta": "..."}`. Both are required.
- `kind`: `SUMMARY`, `FACT`, `DEFINITION`, `FORMULA`, `DATE_EVENT`, `EXAM_POINT`, `REVISION`.
- `type`: `ONE_LINE`, `SHORT`, `DETAILED` (exactly one answer) or `MCQ` (exactly four answers, one correct).

## Visual types
| `type` | Drawn as | Rules |
|---|---|---|
| `TIMELINE` | Dates down a line | Every item needs a `label` (the date) |
| `FLOW` | Numbered steps with arrows | |
| `CONCEPT_MAP` | The title with branches below it | |
| `COMPARISON` | One card per row | At least two `columns`; every item has one cell per column, in column order |

A visual needs at least one item. They are shown on the chapter's "Timelines and diagrams" screen.

## Stable IDs
IDs use `a-z`, `0-9`, `_` and `-` (up to 64 characters) and must be unique across **all** packs. Bookmarks, progress and notes point to them: never reuse or rename an ID after release.
