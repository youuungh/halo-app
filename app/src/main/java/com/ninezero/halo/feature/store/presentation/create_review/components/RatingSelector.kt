package com.ninezero.halo.feature.store.presentation.create_review.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.StarYellow

@Composable
fun RatingSelector(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (i in 1..5) {
            val isFilled = i <= rating
            Icon(
                painter = painterResource(
                    if (isFilled) R.drawable.ic_star_filled else R.drawable.ic_star_empty
                ),
                contentDescription = "$i 점",
                modifier = Modifier
                    .size(32.dp)
                    .clickable(
                        interactionSource = null,
                        indication = null
                    ) { onRatingChange(i) },
                tint = if (isFilled) StarYellow else MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun RatingSelectorEmptyPreview() {
    HaloTheme {
        RatingSelector(rating = 0, onRatingChange = {})
    }
}

@HaloLightDarkPreview
@Composable
private fun RatingSelectorFilledPreview() {
    HaloTheme {
        RatingSelector(rating = 4, onRatingChange = {})
    }
}
