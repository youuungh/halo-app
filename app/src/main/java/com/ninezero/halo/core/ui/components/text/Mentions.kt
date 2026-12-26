package com.ninezero.halo.core.ui.components.text

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.ninezero.halo.feature.feed.domain.model.Mention

// Hub와 같은 규칙, 이메일과 뒤 조사는 제외
private val MENTION_REGEX = Regex("(?<![A-Za-z0-9_])@([A-Za-z0-9_]+)")
private val TYPING_MENTION_REGEX = Regex("""(?<![A-Za-z0-9_])@([A-Za-z0-9_]*|(?![A-Za-z0-9_])[\p{L}\p{N}_]+)\z""")

/** 언급을 파랗게 표시하고 누르면 프로필로 이동 */
@Composable
fun MentionText(
    text: String,
    mentions: List<Mention>,
    onMentionClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnMentionClick by rememberUpdatedState(onMentionClick)
    val mentionColor = MaterialTheme.colorScheme.primary
    val annotatedText = remember(text, mentions, mentionColor) {
        val userIds = mentions.associate { it.username to it.userId }
        buildAnnotatedString {
            append(text)
            if (userIds.isEmpty()) return@buildAnnotatedString
            for (match in MENTION_REGEX.findAll(text)) {
                val username = match.groupValues[1].lowercase()
                val userId = userIds[username] ?: continue
                addLink(
                    LinkAnnotation.Clickable(
                        tag = username,
                        styles = TextLinkStyles(SpanStyle(color = mentionColor)),
                        linkInteractionListener = { currentOnMentionClick(userId) }
                    ),
                    match.range.first,
                    match.range.last + 1
                )
            }
        }
    }

    Text(
        text = annotatedText,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

fun mentionVisualTransformation(color: Color) = VisualTransformation { text ->
    TransformedText(
        buildAnnotatedString {
            append(text)
            for (match in MENTION_REGEX.findAll(text)) {
                addStyle(SpanStyle(color = color), match.range.first, match.range.last + 1)
            }
        },
        OffsetMapping.Identity
    )
}

/** 커서 앞에서 입력 중인 언급, @ 제외 */
fun TextFieldValue.typingMention(): String? =
    if (selection.collapsed) TYPING_MENTION_REGEX.find(text.take(selection.end))?.groupValues?.get(1) else null

/** 입력 중인 언급을 고른 사용자로 교체 */
fun TextFieldValue.completeMention(username: String): TextFieldValue {
    val typed = typingMention() ?: return this
    val before = text.take(selection.end - typed.length) + username + " "
    return TextFieldValue(before + text.drop(selection.end).removePrefix(" "), TextRange(before.length))
}
