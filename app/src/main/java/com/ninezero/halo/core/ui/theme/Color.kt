package com.ninezero.halo.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// 주 색
val Primary = Color(0xFF007AFF)
val PrimaryVariant = Color(0xFF0A84FF)
val OnPrimary = Color.White

// 보조
val Secondary = Color(0xFFFF2D55)
val SecondaryVariant = Color(0xFFFF375F)
val OnSecondary = Color.White

// 배경·표면
val Background = Color.White
val Surface = Color.White
val SurfaceVariant = Color(0xFFF5F5F5)
val SurfaceContainer = Color(0xFFFAFAFA)
val OnBackground = Color(0xFF1C1C1E)
val OnSurface = Color(0xFF1C1C1E)
val OnSurfaceVariant = Color(0xFF767676)

// 오류
val Error = Color(0xFFFF3B30)
val OnError = Color.White

// 다크 배경·표면
val DarkBackground = Color(0xFF121212)
val DarkSurface = Color(0xFF1E1E1E)
val DarkSurfaceVariant = Color(0xFF2D2D2D)
val DarkSurfaceContainer = Color(0xFF252525)
val DarkOnBackground = Color(0xFFE1E1E1)
val DarkOnSurface = Color(0xFFE1E1E1)
val DarkOnSurfaceVariant = Color(0xFF8A8A8A)

// 외곽선·구분선
val Outline = Color(0xFFE0E0E0)
val OutlineVariant = Color(0xFFBDBDBD)
val DarkOutline = Color(0xFF3D3D3D)
val DarkOutlineVariant = Color(0xFF4D4D4D)

// 반전 표면
val InverseSurface = Color(0xFF1C1C1E)
val OnInverseSurface = Color.White
val DarkInverseSurface = Color(0xFFE1E1E1)
val DarkOnInverseSurface = Color(0xFF1E1E1E)

// 성공·경고
val Success = Color(0xFF34C759)
val Warning = Color(0xFFFF9500)

// 채팅 하이라이트
val SearchMatchYellow = Color(0xFFFFEB3B)

// 정보
val Info = Color(0xFF5AC8FA)

// 좋아요
val Like = Color(0xFFFF6B6B)

// 미디어 뷰어
val ViewerSeekBubble = Color(0xD9FFFFFF)

// 로그인 브랜드
val KakaoYellow = Color(0xFFFEE500)
val NaverGreen = Color(0xFF03C75A)
val SocialIconDark = Color(0xFF191919)

// 별점
val StarYellow = Color(0xFFFFC107)

// 품절 뱃지
val SoldOutBgLight = Color(0xFFFEF2F2)
val SoldOutTextLight = Color(0xFFDC2626)
val SoldOutBgDark = Color(0xFF3D1515)
val SoldOutTextDark = Color(0xFFFF6B6B)

// 멤버십
val MembershipLabelLight = Color(0xFF4F6BE0)
val MembershipLabelDark = Color(0xFF9BB4FF)
val MembershipBorderLight = Color(0xFF6B7CE6)
val MembershipTextStart = Color(0xFF5B5FE0)
val MembershipTextEnd = Color(0xFF2F8FE8)

// 스낵바·안내 유리, 다크는 배경과 구분되게 조금 밝게
private val SnackbarLight = Color(0xFF050506)
private val SnackbarDark = Color(0xFF2C2C2F)
val SnackbarColor: Color
    @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) SnackbarDark else SnackbarLight

// 강조 유리 버튼
val GlassAccentBlue = Color(0xFF0088FF)

val DarkExpandText = Color(0xFF4DA3FF)

// 내 프로필 크리에이터 메뉴
val DarkCreatorMenu = Color(0xFF58A9FF)

// 사진 위에서도 읽히는 프로필 회색 글자
private val ProfileSubTextLight = Color(0xFF45444A)
private val ProfileSubTextDark = Color(0xFFB8B8BE)
val ProfileSubText: Color
    @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) ProfileSubTextDark else ProfileSubTextLight

// 사진이 없는 프로필 배경, 아래로 갈수록 옅어짐
val NoPhotoTopLight = Color(0xFF96969C)
val NoPhotoBottomLight = Color(0xFFE2E2E6)
val NoPhotoTopDark = Color(0xFF58585E)
val NoPhotoBottomDark = Color(0xFF222226)

// 잠금 글 배경과 사진 위 어둠
val LockedCoverColor = Color(0xFF242427)
val LockedCoverShade = Color(0xFF0E0E10).copy(alpha = 0.64f)

// 다크 확인창 배경
val DarkDialogColor = Color(0xFF2A2A2D)

// 블러 입력칸 배경, 확인창 취소 버튼과 같은 회색
private val BlurFieldLight = Color(0xFFF0F0F0).copy(alpha = 0.7f)
private val BlurFieldDark = Color(0xFF3E3E41).copy(alpha = 0.7f)
val BlurFieldTint: Color
    @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) BlurFieldDark else BlurFieldLight

private val FloatingCardLight = Color.White.copy(alpha = 0.6f)
private val FloatingCardDark = Color(0xFF2C2C2F).copy(alpha = 0.7f)
val FloatingCardTint: Color
    @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) FloatingCardDark else FloatingCardLight

// Halo 시그니처 그라데이션
val HaloGradientStart = Color(0xFF9B9FFF)
val HaloGradientMid1 = Color(0xFF6BB6FF)
val HaloGradientMid2 = Color(0xFF7DD9FF)
val HaloGradientEnd = Color(0xFFA5E5FF)

val HaloGradient: Brush = Brush.horizontalGradient(
    colorStops = arrayOf(
        0.0f to HaloGradientStart,
        0.4f to HaloGradientMid1,
        0.75f to HaloGradientMid2,
        1.0f to HaloGradientEnd
    )
)
