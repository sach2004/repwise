package com.repwise.app.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.repwise.app.content.learn.Articles
import com.repwise.app.core.designsystem.*

@Composable
fun LearnScreen(onBack: () -> Unit, onArticle: (String) -> Unit) {
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Learn", onBack = onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            item {
                Text("Short answers to common questions. Each one lists its sources.", style = R.type.body, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.m))
            }
            items(Articles.all, key = { it.id }) { a ->
                RCard(onClick = { onArticle(a.id) }) {
                    Text(a.title, style = R.type.headline, color = c.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(a.summary, style = R.type.body, color = c.textSecondary)
                    Spacer(Modifier.height(Spacing.s))
                    Text("${a.minutes} min read", style = R.type.caption, color = c.textTertiary)
                }
            }
        }
    }
}

@Composable
fun ArticleScreen(id: String, onBack: () -> Unit) {
    val a = Articles.get(id)
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("", onBack = onBack)
        if (a == null) { EmptyState("Not found", "This article isn't available."); return@Column }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).navigationBarsPadding().widthIn(max = 640.dp),
        ) {
            Text(a.title, style = R.type.display, color = c.textPrimary)
            Spacer(Modifier.height(Spacing.m))
            Text(a.summary, style = R.type.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = c.textSecondary)
            a.sections.forEach { (h, body) ->
                Spacer(Modifier.height(Spacing.xl))
                Text(h, style = R.type.headline, color = c.textPrimary)
                Spacer(Modifier.height(Spacing.s))
                Text(body, style = R.type.body.copy(lineHeight = R.type.body.lineHeight * 1.08f), color = c.textPrimary)
            }
            SectionLabel("Sources")
            a.references.forEach { Text(it, style = R.type.caption, color = c.textSecondary, modifier = Modifier.padding(vertical = 3.dp)) }
            Spacer(Modifier.height(Spacing.l))
            Text("General information, not medical advice.", style = R.type.caption, color = c.textTertiary)
            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}
