# Previous-year question sources: NCERT Pathshala AI

Date checked: 2026-12-28. Files: `pyq_catalogue.csv` (129 rows), `exam_patterns.json`.

## 1. Read this first
- This is a catalogue of links and patterns. **It contains no question text and no verified question bank.** Nothing here is ready to show in the app as a PYQ.
- No PDF was downloaded. The session's network settings block direct access to the official hosts, so reading was done with a web fetch tool that returns summaries. Check every figure against the source before release.
- **UPSC, TNPSC and SSC, the priority bodies, are the weakest.** Five-year paper coverage was not achieved for any of them.

| `verification` value | Meaning | Rows |
|---|---|---|
| CONTENT_READ | Document content read through the fetch tool | 3 |
| LINK_ON_OFFICIAL_PAGE | Link or item seen on a fetched official page; file not opened | 96 |
| SEARCH_RESULT_ONLY | URL from a search limited to the official domain; not opened | 30 |

`official_answer_key`: `final` / `provisional` = published; `candidate_login_time_limited` = shown only to candidates for a few days; `candidate_access_unverified` = notice exists, access not checked; `not_confirmed` = unknown (not "none").

## 2. Coverage and gaps
| Body | What is catalogued | Gaps |
|---|---|---|
| UPSC | CSE Prelims 2023 GS-I paper (read); 2026 provisional-key announcement; exam and index pages | Paper file links for 2022, 2024, 2025, 2026 and CSE Main; GS-II 2023; NDA, CDS, CAPF papers. Listing pages hide file links from the fetch tool; several exam pages failed |
| TNPSC | 4 index pages, 5 PDFs whose exam/stage is unidentified | Effectively all papers and patterns. `tnpsc.gov.in` refused fetching (robots.txt unreadable); this was not bypassed |
| SSC | 8 answer-key notices | No question papers, no verified pattern. `ssc.gov.in` refused fetching. No public paper archive was found; this does not prove none exists |
| CTET | 78 paper links (sessions Dec 2022 to Feb 2026) and 15 final keys | Language not stated; files unopened; paper number not stated for Dec 2022 |
| RRB | 6 objection-tracker notices; NTPC CEN 06/2024 pattern | Papers are shown to candidates by login for a limited window (checked for CEN 06/2024 CBT-1). No public archive found |
| IBPS | PO/MT XVI pattern | No published papers found. The notification prohibits candidates from disclosing or reproducing test content, so memory-based "papers" must not be used |
| SBI | Nothing in the catalogue | Advertisement fetch failed; no published papers found |
| TNUSRB | Archive page, 3 SI 2025 answer keys | Archive not opened; constable exams |
| TN TRB | Answer-key page, one TNTET notification page | No papers |
| Other state PSCs, non-UPSC defence | Nothing | Not researched |

Patterns verified: UPSC CSE Prelims 2026, NDA II 2025, CDS II 2026, CAPF 2026, CTET Sept 2026, RRB NTPC 2024, IBPS PO 2026. Patterns change between cycles; store the cycle year with each one. Not verified: TNPSC, SSC, SBI, TNUSRB, TN TRB. Long UPSC and IBPS notices were read only in their first part.

## 3. Reuse and copyright (not legal advice; get counsel before release)
| Site | Stated terms | Source |
|---|---|---|
| UPSC | Reproduction free **after taking proper permission**; accurate, not misleading, source acknowledged; third-party material excluded. Linking needs no permission; no framing | https://upsc.gov.in/website-policy and https://www.upsc.gov.in/website-policies/ |
| CTET | Same structure: permission first, accuracy, acknowledgement, third-party exclusion | https://ctet.nic.in/copyright-policy/ |
| TNUSRB | Same; permission requested by email | https://www.tnusrb.tn.gov.in/websitepolicies-tnusrb.php |
| SSC | Not read (fetch refused) | https://ssc.gov.in/home/copyright-policies |
| TNPSC | Not read (fetch refused) | https://www.tnpsc.gov.in/english/privacy_policy.html (titled "Web Policy") |
| IBPS | Website terms not read; candidate non-disclosure clause in the PO notification | notification URL in `exam_patterns.json` |
| SBI, RRB, TN TRB | Not found or not read | |

Copyright Act, 1957 (read from an OCR copy at https://copyright.gov.in/Documents/Notification/Copyright_Act_1957.pdf; may not include later amendments): government works are first owned by the Government (s.17(d)) for 50 years (s.28). The s.52 exception for examination questions and instruction by a teacher or pupil should not be assumed to cover a commercial app.

**Recommendation:** until written permission is obtained, have the app **link out** to official papers. Do not bundle, rehost, translate or convert them to audio. Translation and audio are adaptations that need to be covered in the permission request.

## 4. Adding verified questions later
One JSON object per question. Reject a record if any required field is missing.

| Field | Required | Rule |
|---|---|---|
| `question_id` | yes | stable, e.g. `upsc_cse_prelims-2023-gs1-A-001` |
| `origin` | yes | `OFFICIAL_PYQ` only here; AI questions use a separate store and are never labelled PYQ |
| `exam_id`, `year`, `session_date`, `shift` | exam_id, year | exam_id as in `exam_patterns.json` |
| `paper`, `booklet_series`, `question_number` | yes | as printed |
| `language` | yes | `en`, `ta`, `hi` |
| `text_origin` | yes | `official` or `app_translation` |
| `question_text`, `options[]` | yes | verbatim from the official file |
| `correct_option` | no | from an official key only; otherwise null |
| `key_status` | yes | `final`, `provisional`, `not_published`, `dropped` |
| `key_url` | if key set | official URL |
| `subject`, `class`, `chapter_id` | subject | one of the 8 app subjects or `other` |
| `source_url`, `source_sha256`, `retrieved_on` | yes | hash of the file transcribed |
| `licence_status`, `permission_ref` | yes | `pending`, `granted`, `link_only` |
| `transcribed_by`, `verified_by`, `verified_on` | yes | two different people |

Publish only when `licence_status = granted` and `verified_by` is set. Match the key to the booklet series. Keep dropped questions flagged and exclude them from scoring.

## 5. Next steps (need a person)
1. In a browser, open the UPSC index and archive pages, the TNPSC question-paper pages and SSC notices, and add the file links to the CSV.
2. Alternatively, allow `upsc.gov.in`, `tnpsc.gov.in` and `ssc.gov.in` in the session's network settings. This does not override a site's own refusal.
3. Request reproduction permission from UPSC, TNPSC, SSC, CTET and TNUSRB.
