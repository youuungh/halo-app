package com.ninezero.halo.core.ui.components.chip

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.glass.GlassFill
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.NoGrowth
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloSurfacePreview
import com.ninezero.halo.core.ui.theme.GlassAccentBlue
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

private val ChipHeight = 32.dp

@Composable
fun HaloFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val fillAmount by animateFloatAsState(if (selected) 1f else 0f, spring(1f, 260f), label = "chipFill")
    val textColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
        spring(1f, 260f),
        label = "chipText"
    )
    val source = remember { MutableInteractionSource() }
    val press = remember { GlassPress() }
    press.Follow(source)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(ChipHeight)
            .pressGlass(
                state = hazeState,
                press = press,
                fill = GlassFill(GlassAccentBlue),
                fillAmount = { fillAmount },
                growth = NoGrowth
            )
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            modifier = Modifier.meltInGlow(press, isDarkGlass = selected || LocalIsDarkTheme.current)
        )
    }
}

@Composable
fun HaloFilterChipsRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { index, label ->
            HaloFilterChip(
                selected = selectedIndex == index,
                label = label,
                onClick = { onSelect(index) },
                hazeState = hazeState
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun HaloFilterChipPreview() {
    val hazeState = remember { HazeState() }
    HaloSurfacePreview {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HaloFilterChipsRow(labels = listOf("전체", "사용 가능", "사용 완료"), selectedIndex = 0, onSelect = {}, hazeState = hazeState)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HaloFilterChip(selected = true, label = "고름", onClick = {}, hazeState = hazeState)
                HaloFilterChip(selected = false, label = "안 고름", onClick = {}, hazeState = hazeState)
            }
        }
    }
}
