# Application documentation

## Overview
NCERT Pathshala AI is a bilingual (English and Tamil) Android study app for classes 6 to 12 and exam practice. Package `com.ncertpathshala.ai`; minSdk 24, targetSdk 37.

## Requirements (implemented in source)
1. Onboarding, language and theme settings.
2. Optional email accounts, profile and study-data sync.
3. Class, subject, chapter and topic study with search, bookmarks, notes and progress.
4. Audio lessons, playlists, sleep timer and an audio quiz.
5. MCQ practice, timed mock tests and links to official previous-year papers.
6. AI doubt assistant and reviewed AI practice questions.
7. Analytics and rule-based recommendations.

## Technical approach
### Architecture
Single Gradle module, layered MVVM: Compose screens, ViewModels, domain interfaces and rules, data implementations, Hilt wiring. Room is the local source of truth; Firebase is optional.

### Package structure (`app/src/main/java/com/ncertpathshala/ai`)
| Package | Contents |
|---|---|
| `core/` | database, navigation, theme, common UI |
| `data/` | `audio`, `content`, `remote`, `repository` |
| `di/` | Hilt modules |
| `domain/` | models, repository interfaces, exam, audio, analytics and sync rules |
| `feature/` | one package per screen group |

### Database (Room, version 5, 29 tables)
| Group | Tables (main ones) |
|---|---|
| Content | `classes`, `subjects`, `books`, `chapters`, `topics`, `concepts`, `summaries`, `questions`, `answers`, `translations`, `source_documents`, `content_packs`, `visuals`, `visual_items` |
| Study | `bookmarks`, `student_progress`, `notes`, `reading_positions`, `study_time`, `study_changes` |
| Audio | `audio_lessons`, `downloads`, `audio_positions`, `audio_bookmarks`, `playlists`, `playlist_items` |
| Exams | `exam_attempts`, `test_results`, `exam_records` (unused) |

Migrations 1 to 5 are in `PathshalaDatabase`. See `CONTENT_FORMAT.md` for content packs.

### Firestore
| Path | Access |
|---|---|
| `users/{uid}` and `study`, `results`, `studyTime` below it | Owner only, validated |
| `publishedQuestions` | Signed-in read |
| `approvedContent`, `aiQuestions`, `aiUsage` | Server only |

### Cloud Functions (`asia-south1`, Node 22)
| Callable | Access | Purpose |
|---|---|---|
| `askDoubt` | Signed in; 5/minute, 40/day | Answer from one chapter's approved material |
| `generateQuestions` | Reviewer; 3/minute, 30/day | Create pending questions |
| `listPendingQuestions` | Reviewer | List questions to review |
| `reviewQuestion` | Reviewer | Approve or reject |

App Check is enforced unless `ENFORCE_APP_CHECK=false`.

### AI integration
The app sends a chapter ID, question and short history. The function retrieves passages by shared letter groups, asks Claude (`claude-opus-5-6` by default), checks that quotes exist and the language is right, and runs a second checking pass. It reports "not in the material" otherwise. These steps reduce errors; they do not remove them.

### Audio integration
The app turns chapter text into a spoken script, rewrites formulas as words, generates WAV files with Android text-to-speech, and plays them with a Media3 `MediaSessionService`. Voice quality depends on the phone.

## Assumptions
The client supplies licensed content and owns the Firebase, Google Play and Claude accounts.

## Out of scope
Copying textbooks or examination papers without permission, iOS, a web client and an in-app reviewer screen.
