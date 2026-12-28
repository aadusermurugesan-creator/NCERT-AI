package com.ncertpathshala.ai.domain.pyq

import com.ncertpathshala.ai.domain.exam.Exam
import java.net.URI

/*
 * A catalogue of links to official pages and files (docs/pyq). It holds no question text:
 * reproducing papers needs the publisher's permission.
 */

/** How far a link was checked. None of the files was verified question by question. */
enum class LinkCheck { CONTENT_READ, LINK_ON_OFFICIAL_PAGE, SEARCH_RESULT_ONLY }

enum class AnswerKey { FINAL, PROVISIONAL, TIME_LIMITED, ACCESS_UNVERIFIED, NOT_CONFIRMED }

data class PyqLink(
    val id: String,
    val body: String,
    val exam: String,
    val year: String,
    val paper: String,
    val docType: String,
    val url: String,
    val answerKey: AnswerKey,
    val check: LinkCheck,
    val checkedOn: String,
) {
    val category: Exam?
        get() = when (body) {
            "UPSC" -> Exam.UPSC
            "TNPSC" -> Exam.TNPSC
            "SSC" -> Exam.SSC
            "RRB" -> Exam.RAILWAY
            "TNUSRB" -> Exam.POLICE
            "CBSE (CTET)", "TN TRB" -> Exam.TEACHING
            else -> null
        }

    /** Some official pages publish their files on a file-sharing host. */
    val onSharedDrive get() = hostOf(url) == "drive.google.com"
}

private fun hostOf(url: String): String? = runCatching { URI(url).host }.getOrNull()

/** Only government and examination body hosts, plus the drive that CTET itself links to. */
fun isOfficialLink(url: String, body: String): Boolean {
    if (!url.startsWith("https://")) return false
    val host = hostOf(url) ?: return false
    return host.endsWith(".gov.in") || host.endsWith(".nic.in") || host == "ibps.in" || host.endsWith(".ibps.in") ||
        (body == "CBSE (CTET)" && host == "drive.google.com")
}

/** Splits CSV text into rows. Fields may be quoted and contain commas or doubled quotes. */
fun parseCsv(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var i = 0
    fun endField() {
        row.add(field.toString())
        field.clear()
    }
    fun endRow() {
        endField()
        if (row.any { it.isNotEmpty() }) rows.add(row)
        row = mutableListOf()
    }
    while (i < text.length) {
        val c = text[i]
        when {
            quoted && c == '"' && text.getOrNull(i + 1) == '"' -> {
                field.append('"')
                i++
            }

            c == '"' -> quoted = !quoted
            !quoted && c == ',' -> endField()
            !quoted && c == '\n' -> endRow()
            !quoted && c == '\r' -> Unit
            else -> field.append(c)
        }
        i++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) endRow()
    return rows
}

/** Rows with an unofficial address or an unknown check are left out. */
fun parsePyqCatalogue(csv: String): List<PyqLink> {
    val rows = parseCsv(csv.removePrefix("\uFEFF"))
    val header = rows.firstOrNull() ?: return emptyList()
    return rows.drop(1).mapNotNull { row ->
        val values = header.zip(row).toMap()
        fun value(name: String) = values[name].orEmpty()
        val check = LinkCheck.entries.firstOrNull { it.name == value("verification") } ?: return@mapNotNull null
        if (!isOfficialLink(value("url"), value("body"))) return@mapNotNull null
        PyqLink(
            id = value("id"),
            body = value("body"),
            exam = value("exam"),
            year = value("year"),
            paper = value("paper_stage"),
            docType = value("doc_type"),
            url = value("url"),
            answerKey = when (value("official_answer_key")) {
                "final" -> AnswerKey.FINAL
                "provisional" -> AnswerKey.PROVISIONAL
                "candidate_login_time_limited" -> AnswerKey.TIME_LIMITED
                "candidate_access_unverified" -> AnswerKey.ACCESS_UNVERIFIED
                else -> AnswerKey.NOT_CONFIRMED
            },
            check = check,
            checkedOn = value("date_checked"),
        )
    }
}
