# Content pack format

A content pack is a UTF-8 JSON file in `app/src/main/assets/content/`, listed in `BUNDLED_PACKS` (`data/content/ContentInitializer.kt`). `sample_pack.json` is a complete example. The parser (`data/content/ContentPack.kt`) rejects the whole pack if anything is wrong; `ContentPackTest` checks the bundled file.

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
| `chapters[]` | `id`, `number`, `title`, `sourceRef` (chapter or pages of the source), `topics[]`, `notes[]`, `questions[]` |
| `topics[]` | `id`, `title`, `body`, `concepts[]` (`id`, `title`, `body`) |
| `notes[]` | `id`, `kind`, `title`, `body` |
| `questions[]` | `id`, `type`, `text`, optional `explanation` (read out in the audio quiz), `answers[]` (`id`, `text`, `correct`) |

- `title`, `body`, `text` and `explanation` are always `{"en": "...", "ta": "..."}`. Both are required.
- `kind`: `SUMMARY`, `FACT`, `DEFINITION`, `FORMULA`, `DATE_EVENT`, `EXAM_POINT`, `REVISION`.
- `type`: `ONE_LINE`, `SHORT`, `DETAILED` (exactly one answer) or `MCQ` (exactly four answers, one correct).

## Stable IDs
IDs use `a-z`, `0-9`, `_` and `-` (up to 64 characters) and must be unique across **all** packs. Bookmarks, progress and notes point to them: never reuse or rename an ID after release.
