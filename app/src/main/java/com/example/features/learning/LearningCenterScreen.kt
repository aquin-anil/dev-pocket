package com.example.features.learning

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.prefs.AppPreferencesState
import com.example.data.local.LearningProgressEntity
import com.example.domain.CourseDefinition
import com.example.domain.LearningCatalog
import com.example.ui.components.StatusPill
import com.example.ui.components.SyntaxHighlightedCodeCard
import com.example.ui.theme.SuccessGreen

@Composable
fun LearningCenterScreen(
    prefs: AppPreferencesState,
    progressList: List<LearningProgressEntity>,
    onOpenCourse: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var difficultyFilter by remember { mutableStateOf("All") }

    val progressByCourse = remember(progressList) {
        progressList.associateBy { it.courseId }
    }

    val filteredCourses = remember(search, difficultyFilter) {
        LearningCatalog.courses.filter { c ->
            val diffMatch = difficultyFilter == "All" || c.difficulty.equals(difficultyFilter, true)
            val queryMatch = search.isBlank() ||
                c.title.contains(search, true) ||
                c.subtitle.contains(search, true)
            diffMatch && queryMatch
        }
    }

    val lastCourse = LearningCatalog.courses.firstOrNull { it.id == prefs.lastCourseId } ?: LearningCatalog.courses.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Learning Center", style = MaterialTheme.typography.headlineSmall)
            Text(
                "14 programming courses with simple explanations, code examples, exercises, and quizzes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Continue Last Lesson Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCourse(lastCourse.id) }
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.large),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Continue Learning", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("${lastCourse.title}: ${lastCourse.subtitle}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search courses (Kotlin, Python, Rust, SQL...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Beginner", "Intermediate").forEach { diff ->
                    FilterChip(
                        selected = difficultyFilter == diff,
                        onClick = { difficultyFilter = diff },
                        label = { Text(diff) }
                    )
                }
            }
        }

        items(filteredCourses, key = { it.id }) { course ->
            val p = progressByCourse[course.id]
            val completedIds = p?.completedLessonsCsv?.split(",")?.filter { it.isNotBlank() }.orEmpty()
            val fraction = if (course.lessons.isEmpty()) 0f else (completedIds.size.toFloat() / course.lessons.size).coerceIn(0f, 1f)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCourse(course.id) }
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                    .testTag("course_card_${course.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(course.title, style = MaterialTheme.typography.titleLarge)
                        }
                        StatusPill(text = course.difficulty, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(course.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${completedIds.size}/${course.lessons.size} lessons • ~${course.estimatedMinutes} min", style = MaterialTheme.typography.labelMedium)
                        if ((p?.quizScore ?: 0) > 0) {
                            Text("Best Quiz: ${p?.quizScore}%", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun CourseDetailScreen(
    courseId: String,
    progress: LearningProgressEntity?,
    onMarkLessonComplete: (courseId: String, lessonId: String) -> Unit,
    onToggleBookmark: (courseId: String, lessonId: String) -> Unit,
    onSaveQuizScore: (courseId: String, scorePercent: Int) -> Unit,
    onOpenCodeInEditor: (language: String, code: String, name: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val course: CourseDefinition = remember(courseId) {
        LearningCatalog.courses.firstOrNull { it.id == courseId } ?: LearningCatalog.courses.first()
    }

    val completedSet = remember(progress?.completedLessonsCsv) {
        progress?.completedLessonsCsv?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()
    }
    val bookmarkSet = remember(progress?.bookmarkedLessonsCsv) {
        progress?.bookmarkedLessonsCsv?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Lessons, 1 = Quiz
    var showHintId by remember { mutableStateOf<String?>(null) }

    // Quiz state
    val answers = remember(course.id) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by remember(course.id) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(course.title, style = MaterialTheme.typography.titleLarge)
                Text("${completedSet.size}/${course.lessons.size} lessons done", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if ((progress?.quizScore ?: 0) > 0) {
                StatusPill(text = "Quiz ${progress?.quizScore}%", color = SuccessGreen)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("Lessons (${course.lessons.size})") }
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Quiz (${course.quiz.size})") }
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(course.lessons, key = { it.id }) { lesson ->
                    val isDone = lesson.id in completedSet
                    val isBookmarked = lesson.id in bookmarkSet
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(lesson.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onToggleBookmark(course.id, lesson.id) }) {
                                    Icon(
                                        if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "Bookmark lesson",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(lesson.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text(lesson.explanation, style = MaterialTheme.typography.bodyMedium)

                            SyntaxHighlightedCodeCard(
                                code = lesson.codeExample,
                                language = lesson.codeLanguage,
                                onOpenInEditor = {
                                    onOpenCodeInEditor(lesson.codeLanguage, lesson.codeExample, "${lesson.id}.txt")
                                }
                            )

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Practice Exercise", style = MaterialTheme.typography.labelLarge)
                                    Text(lesson.practiceExercise, style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = {
                                        showHintId = if (showHintId == lesson.id) null else lesson.id
                                    }) {
                                        Text(if (showHintId == lesson.id) "Hide Hint" else "Show Hint")
                                    }
                                    if (showHintId == lesson.id) {
                                        Text("Hint: ${lesson.practiceHint}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }

                            Button(
                                onClick = { onMarkLessonComplete(course.id, lesson.id) },
                                modifier = Modifier.fillMaxWidth().testTag("complete_lesson_${lesson.id}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isDone) "Lesson Completed" else "Mark Lesson Complete")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(course.quiz.indices.toList()) { idx ->
                    val q = course.quiz[idx]
                    val chosen = answers[idx]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Q${idx + 1}. ${q.question}", style = MaterialTheme.typography.titleSmall)
                            q.options.forEachIndexed { optIdx, optText ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !quizSubmitted) { answers[idx] = optIdx }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = chosen == optIdx,
                                        onClick = { if (!quizSubmitted) answers[idx] = optIdx }
                                    )
                                    Text(optText, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            if (quizSubmitted) {
                                val correct = chosen == q.correctIndex
                                Text(
                                    text = if (correct) "Correct! ${q.explanation}" else "Answer: ${q.options[q.correctIndex]}. ${q.explanation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (correct) SuccessGreen else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                item {
                    if (!quizSubmitted) {
                        Button(
                            onClick = {
                                val correctCount = course.quiz.indices.count { i -> answers[i] == course.quiz[i].correctIndex }
                                val pct = if (course.quiz.isEmpty()) 100 else (correctCount * 100) / course.quiz.size
                                quizSubmitted = true
                                onSaveQuizScore(course.id, pct)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Submit Quiz")
                        }
                    } else {
                        val correctCount = course.quiz.indices.count { i -> answers[i] == course.quiz[i].correctIndex }
                        val pct = if (course.quiz.isEmpty()) 100 else (correctCount * 100) / course.quiz.size
                        OutlinedButton(
                            onClick = {
                                answers.clear()
                                quizSubmitted = false
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Score: $correctCount/${course.quiz.size} ($pct%) — Retake Quiz")
                        }
                    }
                }
            }
        }
    }
}
