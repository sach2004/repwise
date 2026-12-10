package com.repwise.app.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.repwise.app.content.learn.Articles
import com.repwise.app.core.designsystem.*

@Composable
fun LearnScreen(onBack: () -> Unit, onArticle: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(R.colors.bg)) {
        ScreenHeader("Learn", onBack = onBack)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter)) {
            item {
                Text("Short, evidence-backed answers to common questions. Each article lists its sources.", style = R.type.body, color = R.colors.textSecondary)
                Spacer(Modifier.height(Spacing.m))
            }
            items(Articles.all, key = { it.id }) { a ->
                ListRow(a.title, subtitle = "${a.summary} · ${a.minutes} min", onClick = { onArticle(a.id) })
                Divider()
            }
        }
    }
}

@Composable
fun ArticleScreen(id: String, onBack: () -> Unit) {
    val a = Articles.get(id)
    Column(Modifier.fillMaxSize().background(R.colors.bg)) {
        ScreenHeader(a?.title ?: "Article", onBack = onBack)
        if (a == null) { EmptyState("Not found", "This article isn't available."); return@Column }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            Text(a.summary, style = R.type.headline, color = R.colors.textSecondary)
            a.sections.forEach { (h, body) ->
                SectionLabel(h)
                Text(body, style = R.type.body, color = R.colors.textPrimary)
            }
            SectionLabel("Sources")
            a.references.forEach { Text(it, style = R.type.caption, color = R.colors.textSecondary, modifier = Modifier.padding(vertical = 2.dp)) }
            Spacer(Modifier.height(Spacing.l))
            Text("General information, not medical advice.", style = R.type.caption, color = R.colors.textTertiary)
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

private val Int.dp get() = androidx.compose.ui.unit.Dp(this.toFloat())
