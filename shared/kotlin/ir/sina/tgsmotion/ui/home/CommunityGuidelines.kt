package ir.sina.tgsmotion.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import ir.sina.tgsmotion.R
import ir.sina.tgsmotion.i18n.currentLanguage
import ir.sina.tgsmotion.platform.Context
import ir.sina.tgsmotion.platform.LocalContext

internal fun communityGuidelines(context: Context, tag: String): WhatsNew {
    val names = listOf("guidelines-$tag", "guidelines-${tag.substringBefore('-')}", "guidelines").distinct()
    val text = names.firstNotNullOf { name ->
        runCatching { context.assets.open("community/$name.md").bufferedReader().use { it.readText() } }.getOrNull()
    }
    return WhatsNew.parse(text)
}

@Composable
internal fun CommunityGuidelines(onClose: () -> Unit) {
    val context = LocalContext.current
    val tag = currentLanguage(context).tag
    val notes = remember(context, tag) { communityGuidelines(context, tag) }
    ToolSheet(stringResource(R.string.community_guidelines), onClose, closeButton = true) {
        MarkdownBody(notes)
    }
}
