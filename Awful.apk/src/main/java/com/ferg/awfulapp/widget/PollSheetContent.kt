package com.ferg.awfulapp.widget

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.RadioButton
import androidx.compose.material.RadioButtonDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.android.volley.VolleyError
import com.android.volley.toolbox.ImageLoader
import com.ferg.awfulapp.R
import com.ferg.awfulapp.network.NetworkUtils
import com.ferg.awfulapp.provider.AwfulTheme
import com.ferg.awfulapp.provider.ColorProvider
import com.ferg.awfulapp.thread.AwfulPoll

private val FORUM_VOTE_BUTTON_THEMES = setOf(
    AwfulTheme.GREENPOS,
    AwfulTheme.OLED,
    AwfulTheme.AMBERPOS
)

private val MULTICOLORED_POLL_THEMES = setOf(
    AwfulTheme.DEFAULT,
    AwfulTheme.CLASSIC,
    AwfulTheme.BYOB,
    AwfulTheme.FYAD,
    AwfulTheme.DARK
)

/**
 * Displays a thread's poll in the bottom sheet, showing its voting form or current results.
 * After a successful vote, fresh results are fetched and saved with the thread's poll data.
 */
@Composable
fun PollSheetContent(
    poll: AwfulPoll,
    forumId: Int,
    isSubmitting: Boolean,
    onVote: (List<String>) -> Unit,
    isLoadingResults: Boolean,
    onViewResults: () -> Unit,
    onBackToPollOptions: (() -> Unit)? = null
) {
    val theme = AwfulTheme.forForum(forumId)
    val primaryTextColor = Color(ColorProvider.PRIMARY_TEXT.getColor(forumId))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 32.dp)
    ) {
        if (poll is AwfulPoll.Results && onBackToPollOptions != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackToPollOptions,
                    modifier = Modifier.offset(x = (-12).dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.poll_back_to_options),
                        tint = primaryTextColor
                    )
                }
                PollRichText(
                    text = poll.question,
                    modifier = Modifier.weight(1f),
                    color = primaryTextColor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.body1
                )
            }
        } else {
            PollRichText(
                text = poll.question,
                color = primaryTextColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.body1
            )
        }
        Spacer(Modifier.height(16.dp))
        when (poll) {
            is AwfulPoll.Votable -> {
                val selected = remember(poll) { mutableStateOf(emptySet<String>()) }
                val useThemedVoteButton = theme in FORUM_VOTE_BUTTON_THEMES
                val voteButtonFill = Color(ColorProvider.PRIMARY.getColor(forumId))
                val voteButtonDisabled = Color(ColorProvider.ALT_TEXT.getColor(forumId))
                val voteEnabled = selected.value.isNotEmpty() && !isSubmitting
                val voteButtonColors = if (useThemedVoteButton) {
                    ButtonDefaults.buttonColors(
                        backgroundColor = voteButtonFill,
                        contentColor = primaryTextColor,
                        disabledBackgroundColor = voteButtonFill,
                        disabledContentColor = voteButtonDisabled
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        backgroundColor = Color(ColorProvider.JUST_POST_BUTTON.getColor(forumId)),
                        contentColor = Color(ColorProvider.JUST_POST_BUTTON_FONT.getColor(forumId)),
                        disabledBackgroundColor = Color(ColorProvider.DARK_ICON.getColor(forumId)),
                        disabledContentColor = Color(ColorProvider.JUST_POST_BUTTON_FONT.getColor(forumId))
                    )
                }
                poll.options.forEach { option ->
                    val checked = option.number in selected.value
                    val selectionModifier = if (poll.multipleChoice) {
                        Modifier.toggleable(
                            value = checked,
                            enabled = !isSubmitting,
                            role = Role.Checkbox
                        ) { isChecked ->
                            selected.value = if (isChecked) {
                                selected.value + option.number
                            } else {
                                selected.value - option.number
                            }
                        }
                    } else {
                        Modifier.selectable(
                            selected = checked,
                            enabled = !isSubmitting,
                            role = Role.RadioButton
                        ) {
                            selected.value = setOf(option.number)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(selectionModifier)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (poll.multipleChoice) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = primaryTextColor,
                                    uncheckedColor = primaryTextColor,
                                    checkmarkColor = Color(ColorProvider.BACKGROUND.getColor(forumId))
                                )
                            )
                        } else {
                            RadioButton(
                                selected = checked,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = primaryTextColor,
                                    unselectedColor = primaryTextColor
                                )
                            )
                        }
                        PollRichText(
                            text = option.label,
                            color = primaryTextColor,
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.body1
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onVote(selected.value.toList()) },
                    enabled = voteEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    colors = voteButtonColors,
                    border = if (useThemedVoteButton) {
                        BorderStroke(1.dp, if (voteEnabled) { primaryTextColor } else { voteButtonDisabled })
                    } else {
                        null
                    }
                ) {
                    Text(
                        stringResource(
                            if (isSubmitting) {
                                R.string.poll_submitting
                            } else {
                                R.string.poll_vote_submit
                            }
                        )
                    )
                }
                TextButton(
                    onClick = onViewResults,
                    enabled = !isSubmitting && !isLoadingResults,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(
                            if (isLoadingResults) {
                                R.string.poll_loading_results
                            } else {
                                R.string.poll_view_results
                            }
                        ),
                        color = Color(ColorProvider.ACCENT.getColor(forumId))
                    )
                }
            }

            is AwfulPoll.Results -> {
                val barColors = if (theme in MULTICOLORED_POLL_THEMES) {
                    ColorProvider.POLL_RESULT_BAR_COLORS.map { colorResource(it) }
                } else {
                    listOf(Color(ColorProvider.PRIMARY.getColor(forumId)))
                }
                poll.rows.forEachIndexed { index, row ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PollRichText(
                                text = row.label,
                                color = primaryTextColor,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.body1
                            )
                            Text(
                                text = "${row.votes} · ${row.percentage}",
                                color = primaryTextColor,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = row.fraction.coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth(),
                            color = barColors[index % barColors.size]
                        )
                    }
                }
                if (poll.totalVotes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.poll_total_votes, poll.totalVotes),
                        color = primaryTextColor,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
private fun PollRichText(
    text: AwfulPoll.PollText,
    modifier: Modifier = Modifier,
    color: Color,
    fontWeight: FontWeight? = null,
    style: TextStyle
) {
    val inlineContent = mutableMapOf<String, InlineTextContent>()
    val images = mutableMapOf<Int, Bitmap?>()
    text.segments.forEachIndexed { index, segment ->
        if (segment is AwfulPoll.PollText.Segment.Emote) {
            images[index] = loadPollImage(segment.url).value
        }
    }
    val annotatedText = buildAnnotatedString {
        text.segments.forEachIndexed { index, segment ->
            when (segment) {
                is AwfulPoll.PollText.Segment.Text -> append(segment.value)
                is AwfulPoll.PollText.Segment.Emote -> {
                    val id = "poll-emote-$index"
                    val bitmap = images[index]
                    val widthInEm = bitmap?.let {
                        (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(0.5f, 2.5f)
                    } ?: 1f
                    appendInlineContent(id, segment.fallback)
                    inlineContent[id] = InlineTextContent(
                        placeholder = Placeholder(
                            width = widthInEm.em,
                            height = 1.em,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                        )
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = segment.fallback,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(text = segment.fallback, style = style, color = color)
                        }
                    }
                }
            }
        }
    }
    Text(
        text = annotatedText,
        inlineContent = inlineContent,
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        style = style
    )
}

@Composable
private fun loadPollImage(url: String): State<Bitmap?> {
    val bitmapState = remember(url) { mutableStateOf<Bitmap?>(null) }
    DisposableEffect(url) {
        val container = NetworkUtils.imageLoader?.get(url, object : ImageLoader.ImageListener {
            override fun onResponse(response: ImageLoader.ImageContainer, isImmediate: Boolean) {
                bitmapState.value = response.bitmap
            }

            override fun onErrorResponse(error: VolleyError?) {
                bitmapState.value = null
            }
        })
        onDispose { container?.cancelRequest() }
    }
    return bitmapState
}
