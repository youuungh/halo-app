package com.ninezero.halo.feature.profile.presentation.user_profile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.modifiers.shimmer
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme

private val SkeletonLineShape = RoundedCornerShape(4.dp)

@Composable
fun UserProfileHeaderSkeleton(
    modifier: Modifier = Modifier
) {
    val nameTop = profileNameTop(LocalConfiguration.current.screenWidthDp.dp)

    Column(modifier = modifier.fillMaxWidth()) {
        ProfileCoverSkeleton(height = nameTop)

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // 이름·아이디와 숫자
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                ) {
                    SkeletonLine(modifier = Modifier.width(110.dp), height = 22.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    SkeletonLine(modifier = Modifier.width(72.dp), height = 14.dp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(4) {
                        Column(
                            modifier = Modifier.width(52.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SkeletonLine(modifier = Modifier.width(26.dp), height = 18.dp)
                            Spacer(modifier = Modifier.height(4.dp))
                            SkeletonLine(modifier = Modifier.width(32.dp), height = 12.dp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            // 소개
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                SkeletonLine(modifier = Modifier.fillMaxWidth(0.85f), height = 14.dp)
                Spacer(modifier = Modifier.height(8.dp))
                SkeletonLine(modifier = Modifier.width(80.dp), height = 12.dp)
            }
            Spacer(modifier = Modifier.height(16.dp))

            // 팔로우·구독·메시지 버튼
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .shimmer()
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 탭
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(40.dp)
                .clip(CircleShape)
                .shimmer()
        )
    }
}

/** 커버 사진을 불러오는 동안에도 사용 */
@Composable
internal fun ProfileCoverSkeleton(height: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(bottom = 16.dp)
            .shimmer()
    )
}

@Composable
private fun SkeletonLine(modifier: Modifier, height: Dp) {
    Box(
        modifier = modifier
            .height(height)
            .clip(SkeletonLineShape)
            .shimmer()
    )
}

@HaloLightDarkPreview
@Composable
private fun UserProfileHeaderSkeletonPreview() {
    HaloTheme {
        Surface {
            UserProfileHeaderSkeleton()
        }
    }
}
