package com.ncertpathshala.ai.feature.learning

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.ChapterDetail
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.ContentBlock
import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.LastRead
import com.ncertpathshala.ai.domain.model.LessonProgress
import com.ncertpathshala.ai.domain.model.SearchFilter
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.TopicDetail
import com.ncertpathshala.ai.domain.model.Visual
import com.ncertpathshala.ai.domain.repository.ContentRepository
import com.ncertpathshala.ai.domain.repository.StudyRepository
import com.ncertpathshala.ai.domain.usecase.ReadingKeys
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** Retry counter and save failure flag shared by the learning screens. */
abstract class LearningViewModel : ViewModel() {
    protected val retries = MutableStateFlow(0)
    protected val failed = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = failed.asStateFlow()

    fun retry() {
        retries.value++
    }
}

data class ChapterListUi(val chapters: List<ChapterItem>, val samples: List<ChapterItem>)

@HiltViewModel
class ChapterListViewModel @Inject constructor(
    savedState: SavedStateHandle,
    content: ContentRepository,
) : LearningViewModel() {
    private val classLevel: Int = savedState.get<Int>("classLevel") ?: 0
    private val subject: Subject? = Subject.entries.firstOrNull { it.name == savedState.get<String>("subject") }

    val state: StateFlow<LoadState<ChapterListUi>> = loadState(retries) {
        val chapters = content.observeChapters(classLevel, subject ?: Subject.entries.first())
        combine(chapters, content.observeSampleChapters(), ::ChapterListUi)
    }
}

data class ChapterUi(
    val chapter: ChapterDetail?,
    val completedIds: Set<String>,
    val bookmarkedIds: Set<String>,
    val note: String,
    val lastRead: LastRead?,
)

@HiltViewModel
class ChapterViewModel @Inject constructor(
    savedState: SavedStateHandle,
    content: ContentRepository,
    private val study: StudyRepository,
) : LearningViewModel() {
    private val chapterId = savedState.get<String>("chapterId").orEmpty()

    val state: StateFlow<LoadState<ChapterUi>> = loadState(retries) {
        combine(
            content.observeChapter(chapterId),
            study.observeCompletedTopicIds(),
            study.observeBookmarkedIds(),
            study.observeNote(chapterId),
            study.observeLastRead(),
            ::ChapterUi,
        )
    }

    fun setBookmarked(bookmarked: Boolean) =
        write(failed) { study.setBookmarked(chapterId, ItemKind.CHAPTER, bookmarked) }

    fun saveNote(text: String) = write(failed) { study.saveNote(chapterId, chapterId, text) }
}

data class TopicUi(
    val topic: TopicDetail?,
    val completed: Boolean,
    val bookmarked: Boolean,
    val note: String,
    val startIndex: Int,
)

@HiltViewModel
class TopicViewModel @Inject constructor(
    savedState: SavedStateHandle,
    content: ContentRepository,
    private val study: StudyRepository,
) : LearningViewModel() {
    private val topicId = savedState.get<String>("topicId").orEmpty()
    private val key = ReadingKeys.topic(topicId)

    val state: StateFlow<LoadState<TopicUi>> = loadState(retries) {
        combine(
            content.observeTopic(topicId),
            study.observeCompletedTopicIds(),
            study.observeBookmarkedIds(),
            study.observeNote(topicId),
            flow { emit(study.readingPosition(key)) },
        ) { topic, completed, bookmarked, note, start ->
            TopicUi(topic, topicId in completed, topicId in bookmarked, note, start)
        }
    }

    fun setCompleted(chapterId: String, completed: Boolean) =
        write(failed) { study.setCompleted(topicId, chapterId, completed) }

    fun setBookmarked(bookmarked: Boolean) =
        write(failed) { study.setBookmarked(topicId, ItemKind.TOPIC, bookmarked) }

    fun saveNote(chapterId: String, text: String) =
        write(failed) { study.saveNote(topicId, chapterId, text) }

    fun savePosition(chapterId: String, index: Int) =
        write(failed) { study.saveReadingPosition(key, chapterId, index) }
}

data class SectionUi(
    val chapter: ChapterDetail?,
    val blocks: List<ContentBlock>,
    val bookmarkedIds: Set<String>,
    val startIndex: Int,
)

@HiltViewModel
class SectionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    content: ContentRepository,
    private val study: StudyRepository,
) : LearningViewModel() {
    private val chapterId = savedState.get<String>("chapterId").orEmpty()
    val section: ContentSection = ContentSection.entries
        .firstOrNull { it.name == savedState.get<String>("section") } ?: ContentSection.SUMMARY
    private val key = ReadingKeys.section(chapterId, section)

    val state: StateFlow<LoadState<SectionUi>> = loadState(retries) {
        combine(
            content.observeChapter(chapterId),
            content.observeSection(chapterId, section),
            study.observeBookmarkedIds(),
            flow { emit(study.readingPosition(key)) },
            ::SectionUi,
        )
    }

    fun setBookmarked(id: String, bookmarked: Boolean) = write(failed) {
        val kind = if (section.isQuestion) ItemKind.QUESTION else ItemKind.NOTE
        study.setBookmarked(id, kind, bookmarked)
    }

    fun savePosition(index: Int) = write(failed) { study.saveReadingPosition(key, chapterId, index) }
}

data class VisualsUi(val chapter: ChapterDetail?, val visuals: List<Visual>)

@HiltViewModel
class VisualsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    content: ContentRepository,
) : LearningViewModel() {
    private val chapterId = savedState.get<String>("chapterId").orEmpty()

    val state: StateFlow<LoadState<VisualsUi>> = loadState(retries) {
        combine(content.observeChapter(chapterId), content.observeVisuals(chapterId), ::VisualsUi)
    }
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    content: ContentRepository,
) : LearningViewModel() {
    val query: StateFlow<String> = savedState.getStateFlow(QUERY, "")
    private val classLevel = savedState.getStateFlow(CLASS, 0)
    private val subject = savedState.getStateFlow(SUBJECT, "")

    val filter: StateFlow<SearchFilter> = combine(classLevel, subject) { level, name ->
        SearchFilter(level.takeIf { it > 0 }, Subject.entries.firstOrNull { it.name == name })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SearchFilter())

    @OptIn(ExperimentalCoroutinesApi::class)
    val results: StateFlow<LoadState<List<ContentLink>>> = loadState(retries) {
        combine(query, filter, ::Pair).flatMapLatest { (text, chosen) -> content.search(text, chosen) }
    }

    fun setQuery(text: String) {
        savedState[QUERY] = text.take(MAX_QUERY_LENGTH)
    }

    fun setFilter(filter: SearchFilter) {
        savedState[CLASS] = filter.classLevel ?: 0
        savedState[SUBJECT] = filter.subject?.name.orEmpty()
    }

    private companion object {
        const val QUERY = "query"
        const val CLASS = "class_filter"
        const val SUBJECT = "subject_filter"
        const val MAX_QUERY_LENGTH = 100
    }
}

@HiltViewModel
class BookmarksViewModel @Inject constructor(private val study: StudyRepository) : LearningViewModel() {
    val state: StateFlow<LoadState<List<ContentLink>>> = loadState(retries) { study.observeBookmarks() }

    fun remove(link: ContentLink) = write(failed) { study.setBookmarked(link.id, link.kind, false) }
}

data class StudyOverview(val lastRead: LastRead?, val progress: LessonProgress)

@HiltViewModel
class StudyOverviewViewModel @Inject constructor(study: StudyRepository) : LearningViewModel() {
    val state: StateFlow<LoadState<StudyOverview>> = loadState(retries) {
        combine(study.observeLastRead(), study.observeProgress(), ::StudyOverview)
    }
}

@HiltViewModel
class PracticeQuestionsViewModel @Inject constructor(content: ContentRepository) : LearningViewModel() {
    val state = loadState(retries) { content.observePracticeQuestions() }
}
