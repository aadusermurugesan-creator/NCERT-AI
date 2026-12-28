package com.ncertpathshala.ai.domain.exam

import com.ncertpathshala.ai.domain.model.Subject

/*
 * Marking patterns copied from docs/pyq/exam_patterns.json, which was read from official
 * notices through summaries on PATTERNS_CHECKED_ON. Only patterns marked verified there
 * appear here; ExamPapersTest fails if the two differ. Patterns change between cycles.
 */

const val PATTERNS_CHECKED_ON = "2026-12-28"

/** Used where the source states no number of questions. These are app choices. */
const val DEFAULT_MARKS_PER_QUESTION = 1
const val DEFAULT_SECONDS_PER_QUESTION = 60

private val MATHS = setOf(Subject.ARITHMETIC, Subject.ALGEBRA, Subject.GEOMETRY, Subject.STATISTICS)
private val SCIENCE = setOf(Subject.PHYSICS, Subject.CHEMISTRY, Subject.BIOLOGY)
private val SOCIAL = setOf(Subject.HISTORY, Subject.GEOGRAPHY, Subject.CIVICS, Subject.ECONOMICS)

/**
 * One paper of an examination. [questions] is null where the notice does not state it.
 * A wrong answer costs [penaltyNumerator] / [penaltyDenominator] of the question's marks.
 * [subjects] are the app subjects that the paper covers.
 */
data class ExamPaper(
    val id: String,
    /** exam_id in exam_patterns.json. */
    val examId: String,
    val exam: Exam,
    /** Official English name. */
    val name: String,
    val cycle: Int,
    val questions: Int?,
    val marks: Int,
    val durationMinutes: Int,
    val penaltyNumerator: Int,
    val penaltyDenominator: Int,
    val subjects: Set<Subject>,
    val sourceUrl: String,
) {
    /** A practice test of [count] app questions with this paper's marking. */
    fun practiceConfig(count: Int): TestConfig {
        val total = questions
        return TestConfig(
            kind = TestKind.MOCK,
            paperId = id,
            label = label(name),
            durationSeconds = if (total == null) {
                count * DEFAULT_SECONDS_PER_QUESTION
            } else {
                // The same time per question as the real paper.
                (durationMinutes * 60L * count / total).toInt().coerceAtLeast(1)
            },
            marking = MarkingScheme(
                marksNumerator = if (total == null) DEFAULT_MARKS_PER_QUESTION else marks,
                marksDenominator = total ?: 1,
                penaltyNumerator = penaltyNumerator,
                penaltyDenominator = penaltyDenominator,
            ),
        )
    }
}

private const val UPSC_CSE =
    "https://www.upsc.gov.in/uploads/2026/05/Civil-Services-Preliminary-Examination-2026-Notice-E.pdf"
private const val UPSC_NDA =
    "https://www.upsc.gov.in/uploads/2026/05/National-Defence-Academy-and-Naval-Academy-Examination-II-2025-Notice-E.pdf"
private const val UPSC_CDS = "https://upsc.gov.in/uploads/2026/06/Notif-CDS-II-2026-Engl-200526.pdf"
private const val UPSC_CAPF =
    "https://www.upsc.gov.in/uploads/2026/07/ExamNotifi_CAPF_AC_Exam_2026_Eng_20022026.pdf"
private const val CTET =
    "https://cdnbbsr.s3waas.gov.in/s3443dec3062d0286986e21dc0631734c9/uploads/2026/05/202605111250310617.pdf"
private const val RRB_NTPC =
    "https://www.rrbcdg.gov.in/uploads/2024/06-NTPCUG/Detailed%20CEN%2006-2024%20NTPC.pdf"
private const val IBPS_PO =
    "https://www.ibps.in/wp-content/uploads/Detailed-Notification_CRP-PO-XVI_Final_V1_30.06.2026.pdf"

/** Descriptive papers are left out: the app only has multiple-choice practice. */
val EXAM_PAPERS: List<ExamPaper> = listOf(
    ExamPaper(
        "upsc_cse_gs1", "upsc_cse_prelims", Exam.UPSC, "UPSC CSE Prelims: General Studies I",
        2026, null, 200, 120, 1, 3, SCIENCE + SOCIAL, UPSC_CSE,
    ),
    ExamPaper(
        "upsc_cse_csat", "upsc_cse_prelims", Exam.UPSC, "UPSC CSE Prelims: General Studies II (CSAT)",
        2026, null, 200, 120, 1, 3, MATHS, UPSC_CSE,
    ),
    ExamPaper(
        "upsc_nda_maths", "upsc_nda", Exam.DEFENCE, "UPSC NDA and NA: Mathematics",
        2025, null, 300, 150, 1, 3, MATHS, UPSC_NDA,
    ),
    ExamPaper(
        "upsc_nda_gat", "upsc_nda", Exam.DEFENCE, "UPSC NDA and NA: General Ability Test",
        2025, null, 600, 150, 1, 3, SCIENCE + SOCIAL, UPSC_NDA,
    ),
    ExamPaper(
        "upsc_cds_gk", "upsc_cds", Exam.DEFENCE, "UPSC CDS: General Knowledge",
        2026, null, 100, 120, 1, 3, SCIENCE + Subject.HISTORY + Subject.GEOGRAPHY, UPSC_CDS,
    ),
    ExamPaper(
        "upsc_cds_maths", "upsc_cds", Exam.DEFENCE, "UPSC CDS: Elementary Mathematics",
        2026, null, 100, 120, 1, 3, MATHS, UPSC_CDS,
    ),
    ExamPaper(
        "upsc_capf_paper1", "upsc_capf_ac", Exam.POLICE, "UPSC CAPF (AC): Paper I",
        2026, null, 250, 120, 1, 3, MATHS + SCIENCE + SOCIAL, UPSC_CAPF,
    ),
    ExamPaper(
        "ctet_paper1", "ctet", Exam.TEACHING, "CTET: Paper I (Classes I-V)",
        2026, 150, 150, 150, 0, 1, MATHS, CTET,
    ),
    ExamPaper(
        "ctet_paper2", "ctet", Exam.TEACHING, "CTET: Paper II (Classes VI-VIII)",
        2026, 150, 150, 150, 0, 1,
        MATHS + SCIENCE + Subject.HISTORY + Subject.GEOGRAPHY + Subject.CIVICS, CTET,
    ),
    ExamPaper(
        "rrb_ntpc_cbt1", "rrb_ntpc_ug", Exam.RAILWAY, "RRB NTPC: CBT-1",
        2024, 100, 100, 90, 1, 3, MATHS + SCIENCE + SOCIAL, RRB_NTPC,
    ),
    ExamPaper(
        "rrb_ntpc_cbt2", "rrb_ntpc_ug", Exam.RAILWAY, "RRB NTPC: CBT-2",
        2024, 120, 120, 90, 1, 3, MATHS + SCIENCE + SOCIAL, RRB_NTPC,
    ),
    ExamPaper(
        "ibps_po_prelim", "ibps_po", Exam.BANKING, "IBPS PO/MT: Preliminary",
        2026, 100, 100, 60, 1, 4, MATHS, IBPS_PO,
    ),
    ExamPaper(
        "ibps_po_main", "ibps_po", Exam.BANKING, "IBPS PO/MT: Main (objective)",
        2026, 170, 200, 160, 1, 4, MATHS + Subject.ECONOMICS, IBPS_PO,
    ),
)
