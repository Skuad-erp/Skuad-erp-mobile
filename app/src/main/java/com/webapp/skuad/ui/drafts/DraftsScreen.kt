package com.webapp.skuad.ui.drafts

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webapp.skuad.R
import com.webapp.skuad.data.drafts.model.ArrivalDraft
import com.webapp.skuad.data.drafts.model.Draft
import com.webapp.skuad.data.drafts.model.UsageDraft
import com.webapp.skuad.ui.component.DialogType
import com.webapp.skuad.ui.component.EmptyState
import com.webapp.skuad.ui.component.LineDivider
import com.webapp.skuad.ui.component.SkuadDialog
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.scan.usage.UsageReason
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// M-DRAFTS 임시 저장 목록: 도착 확인 · 현장 사용 묶음, 왼쪽으로 밀어 삭제
@Composable
fun DraftsScreen(
    onBack: () -> Unit,
    onArrivalClick: () -> Unit,
    onUsageClick: (draft: UsageDraft) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DraftsViewModel = hiltViewModel(),
) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<Draft?>(null) }

    DraftsContent(
        drafts = drafts,
        onBack = onBack,
        onDraftClick = { draft ->
            when (draft) {
                is ArrivalDraft -> onArrivalClick()
                is UsageDraft -> onUsageClick(draft)
            }
        },
        onDeleteRequest = { deleting = it },
        modifier = modifier,
    )

    deleting?.let { draft ->
        SkuadDialog(
            title = stringResource(R.string.drafts_delete_title),
            message = stringResource(R.string.drafts_delete_message, draft.summary()),
            type = DialogType.Destructive,
            onConfirm = {
                viewModel.delete(draft.id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

private val DraftTimeFormat = DateTimeFormatter.ofPattern("MM.dd HH:mm")

private fun Long.toDraftTime(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(DraftTimeFormat)

@Composable
private fun Draft.summary(): String = when (this) {
    is ArrivalDraft -> orderNo
    is UsageDraft -> stringResource(R.string.drafts_usage_summary, name, quantity, stringResource(reason.label))
}

@Composable
fun DraftsContent(
    drafts: List<Draft>,
    onBack: () -> Unit,
    onDraftClick: (Draft) -> Unit,
    onDeleteRequest: (Draft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkuadTheme.colors
    val arrivals = drafts.filterIsInstance<ArrivalDraft>()
    val usages = drafts.filterIsInstance<UsageDraft>()

    Column(modifier = modifier
        .fillMaxSize()
        .background(colors.surface)) {
        TopBar(title = stringResource(R.string.drafts_title), onBack = onBack)

        if (drafts.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.drafts_empty_title),
                description = stringResource(R.string.drafts_empty_desc),
                modifier = Modifier.padding(top = Spacing.xl),
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md),
        ) {
            Text(
                text = stringResource(R.string.drafts_notice),
                style = SkuadTypography.Caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = Spacing.sm),
            )
            if (arrivals.isNotEmpty()) {
                DraftSection(R.drawable.ic_arrival, R.string.drafts_arrival, arrivals.size, colors.primary) {
                    arrivals.forEach { draft ->
                        key(draft.id) {
                            DraftRow(
                                title = draft.orderNo,
                                subtitle = stringResource(
                                    R.string.drafts_arrival_progress,
                                    draft.total,
                                    draft.recorded
                                ),
                                time = draft.createdAt.toDraftTime(),
                                onClick = { onDraftClick(draft) },
                                onDelete = { onDeleteRequest(draft) },
                            )
                        }
                    }
                }
            }
            if (usages.isNotEmpty()) {
                DraftSection(R.drawable.ic_use, R.string.drafts_usage, usages.size, colors.usage) {
                    usages.forEach { draft ->
                        key(draft.id) {
                            DraftRow(
                                title = draft.name,
                                subtitle = stringResource(
                                    R.string.drafts_usage_detail,
                                    draft.sku,
                                    draft.quantity,
                                    stringResource(draft.reason.label),
                                ),
                                time = draft.createdAt.toDraftTime(),
                                onClick = { onDraftClick(draft) },
                                onDelete = { onDeleteRequest(draft) },
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(R.string.drafts_swipe_hint),
                style = SkuadTypography.Caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = Spacing.md),
            )
        }
    }
}

@Composable
private fun DraftSection(
    @DrawableRes icon: Int,
    title: Int,
    count: Int,
    color: Color,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.padding(top = Spacing.sm)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Text(
                text = stringResource(title),
                style = SkuadTypography.Heading,
                color = color,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Text(stringResource(R.string.drafts_count, count), style = SkuadTypography.BodyStrong, color = color)
        }
        Box(Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(color))
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DraftRow(
    title: String,
    subtitle: String,
    time: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = SkuadTheme.colors
    val deleteLabel = stringResource(R.string.dialog_delete)
    // 밀면 삭제 확인만 띄우고 행은 제자리로 돌아옴 (확인 전에는 지우지 않음)
    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) onDelete()
            false
        },
    )

    Column {
        SwipeToDismissBox(
            state = swipeState,
            enableDismissFromStartToEnd = false,
            backgroundContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.danger)
                        .padding(horizontal = Spacing.md),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(stringResource(R.string.dialog_delete), style = SkuadTypography.BodyStrong, color = colors.onPrimary)
                }
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button, onClick = onClick)
                    // 밀기를 못 쓰는 TalkBack · 키보드 사용자용 삭제
                    .semantics { customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true }) }
                    .padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(title, style = SkuadTypography.BodyStrong)
                    Text(subtitle, style = SkuadTypography.Caption, color = colors.textSecondary)
                }
                Text(time, style = SkuadTypography.Body, color = colors.textSecondary)
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = colors.textSecondary,
                )
            }
        }
        LineDivider()
    }
}

@Preview(showBackground = true, heightDp = 800, widthDp = 360)
@Composable
private fun DraftsScreenPreview() {
    SkuadTheme {
        DraftsContent(
            drafts = listOf(
                ArrivalDraft("a1", 0L, "SO-2026-0002", 3, 2),
                ArrivalDraft("a2", 0L, "SO-2026-0003", 3, 2),
                UsageDraft("u1", 0L, "r1", "BRK-PAD-F-01", "브레이크 패드 (앞)", 2, UsageReason.Repair),
            ),
            onBack = {},
            onDraftClick = {},
            onDeleteRequest = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 400, widthDp = 360)
@Composable
private fun DraftsEmptyPreview() {
    SkuadTheme { DraftsContent(drafts = emptyList(), onBack = {}, onDraftClick = {}, onDeleteRequest = {}) }
}
