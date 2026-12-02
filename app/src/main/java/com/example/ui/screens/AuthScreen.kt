package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.BuildSkillsIllustration
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FutureCareerIllustration
import com.example.ui.components.GoogleGLogoBadge
import com.example.ui.components.ThinkLikeBAIllustration
import com.example.ui.components.VirtualWorkplaceIllustration
import com.example.ui.components.ZeroToHeroIllustration
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

data class OnboardingSlideSpec(
    val pageIndex: Int,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    @StringRes val descriptionRes: Int,
    @StringRes val illustrationDescRes: Int,
    @StringRes val primaryButtonRes: Int?,
    val showSkip: Boolean,
    val showAuthControls: Boolean
)

/**
 * Pure Kotlin specification & navigation helpers for the 5-page BA Quest onboarding flow.
 */
object OnboardingSlideCatalog {
    const val TOTAL_PAGES = 5
    const val FINAL_PAGE_INDEX = TOTAL_PAGES - 1

    val slides: List<OnboardingSlideSpec> = listOf(
        OnboardingSlideSpec(
            pageIndex = 0,
            titleRes = R.string.onboarding_slide1_title,
            subtitleRes = R.string.onboarding_slide1_subtitle,
            descriptionRes = R.string.onboarding_slide1_desc,
            illustrationDescRes = R.string.onboarding_slide1_illustration_desc,
            primaryButtonRes = R.string.onboarding_action_get_started,
            showSkip = true,
            showAuthControls = false
        ),
        OnboardingSlideSpec(
            pageIndex = 1,
            titleRes = R.string.onboarding_slide2_title,
            subtitleRes = R.string.onboarding_slide2_subtitle,
            descriptionRes = R.string.onboarding_slide2_desc,
            illustrationDescRes = R.string.onboarding_slide2_illustration_desc,
            primaryButtonRes = R.string.onboarding_action_next,
            showSkip = true,
            showAuthControls = false
        ),
        OnboardingSlideSpec(
            pageIndex = 2,
            titleRes = R.string.onboarding_slide3_title,
            subtitleRes = R.string.onboarding_slide3_subtitle,
            descriptionRes = R.string.onboarding_slide3_desc,
            illustrationDescRes = R.string.onboarding_slide3_illustration_desc,
            primaryButtonRes = R.string.onboarding_action_next,
            showSkip = true,
            showAuthControls = false
        ),
        OnboardingSlideSpec(
            pageIndex = 3,
            titleRes = R.string.onboarding_slide4_title,
            subtitleRes = R.string.onboarding_slide4_subtitle,
            descriptionRes = R.string.onboarding_slide4_desc,
            illustrationDescRes = R.string.onboarding_slide4_illustration_desc,
            primaryButtonRes = R.string.onboarding_action_next,
            showSkip = true,
            showAuthControls = false
        ),
        OnboardingSlideSpec(
            pageIndex = 4,
            titleRes = R.string.onboarding_slide5_title,
            subtitleRes = R.string.onboarding_slide5_subtitle,
            descriptionRes = R.string.onboarding_slide5_desc,
            illustrationDescRes = R.string.onboarding_slide5_illustration_desc,
            primaryButtonRes = null,
            showSkip = false,
            showAuthControls = true
        )
    )

    fun isReturningSignedOutUser(onboardingCompleted: Boolean, hasLocalProgress: Boolean): Boolean =
        onboardingCompleted || hasLocalProgress

    fun initialPageFor(onboardingCompleted: Boolean, isReplayMode: Boolean): Int =
        if (onboardingCompleted && !isReplayMode) FINAL_PAGE_INDEX else 0

    fun nextPageFor(currentPage: Int): Int =
        (currentPage + 1).coerceAtMost(FINAL_PAGE_INDEX)

    fun previousPageFor(currentPage: Int): Int =
        (currentPage - 1).coerceAtLeast(0)

    fun skipTargetPage(): Int = FINAL_PAGE_INDEX
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {},
    initialOnboardingCompleted: Boolean = false,
    onOnboardingCompleted: () -> Unit = {},
    isReplayMode: Boolean = false,
    onCloseReplay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reduceMotion = rememberReduceMotionEnabled()

    var isCheckingAutoSignIn by remember { mutableStateOf(!isReplayMode) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val startedOnFinalPage = rememberSaveable(isReplayMode) {
        initialOnboardingCompleted && !isReplayMode
    }
    var completionNotified by rememberSaveable {
        mutableStateOf(initialOnboardingCompleted || isReplayMode)
    }

    val pagerState = rememberPagerState(
        initialPage = OnboardingSlideCatalog.initialPageFor(initialOnboardingCompleted, isReplayMode),
        pageCount = { OnboardingSlideCatalog.TOTAL_PAGES }
    )

    // Silent Credential Manager auto-sign-in preserved from existing authentication flow
    LaunchedEffect(isReplayMode) {
        if (!isReplayMode) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingAutoSignIn = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    isCheckingAutoSignIn = false
                },
                scope = scope
            )
        } else {
            isCheckingAutoSignIn = false
        }
    }

    // Persist onboarding completion when the user reaches the final page
    LaunchedEffect(pagerState.currentPage, isReplayMode) {
        if (!isReplayMode &&
            !completionNotified &&
            pagerState.currentPage == OnboardingSlideCatalog.FINAL_PAGE_INDEX
        ) {
            completionNotified = true
            onOnboardingCompleted()
        }
    }

    fun navigateToPage(targetPage: Int) {
        val clamped = targetPage.coerceIn(0, OnboardingSlideCatalog.FINAL_PAGE_INDEX)
        scope.launch {
            if (reduceMotion) {
                pagerState.scrollToPage(clamped)
            } else {
                pagerState.animateScrollToPage(clamped)
            }
        }
    }

    fun markCompletedAndRun(action: () -> Unit) {
        if (!isReplayMode && !completionNotified) {
            completionNotified = true
            onOnboardingCompleted()
        }
        action()
    }

    // Android Back button support: step backward through onboarding slides, or close replay
    val shouldHandleBack = isReplayMode ||
        (pagerState.currentPage > 0 && (!startedOnFinalPage || pagerState.currentPage < OnboardingSlideCatalog.FINAL_PAGE_INDEX))
    BackHandler(enabled = shouldHandleBack) {
        if (pagerState.currentPage > 0) {
            navigateToPage(OnboardingSlideCatalog.previousPageFor(pagerState.currentPage))
        } else if (isReplayMode) {
            onCloseReplay()
        }
    }

    val currentSlide = OnboardingSlideCatalog.slides[pagerState.currentPage]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = BAQuestSpacing.screenHorizontalWide, vertical = BAQuestSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Compact BA Quest branding + Skip (Pages 1-4) or Close (Replay)
            OnboardingTopBar(
                isFinalSlide = pagerState.currentPage == OnboardingSlideCatalog.FINAL_PAGE_INDEX,
                showSkip = currentSlide.showSkip,
                isReplayMode = isReplayMode,
                onSkip = {
                    if (!isReplayMode && !completionNotified) {
                        completionNotified = true
                        onOnboardingCompleted()
                    }
                    navigateToPage(OnboardingSlideCatalog.skipTargetPage())
                },
                onCloseReplay = onCloseReplay
            )

            // Five horizontally swipeable onboarding pages
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("onboarding_pager")
            ) { pageIndex ->
                val slide = OnboardingSlideCatalog.slides[pageIndex]
                val isPageActive = pagerState.currentPage == pageIndex
                val pageOffset = pagerState.calculatePageOffset(pageIndex)

                OnboardingPageContent(
                    slide = slide,
                    isPageActive = isPageActive,
                    reduceMotion = reduceMotion,
                    pageOffset = pageOffset,
                    isReplayMode = isReplayMode,
                    isCheckingAutoSignIn = isCheckingAutoSignIn,
                    isSigningIn = isSigningIn,
                    errorMessage = errorMessage,
                    onDismissError = { errorMessage = null },
                    onGoogleSignIn = {
                        markCompletedAndRun {
                            errorMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                }
                            )
                        }
                    },
                    onContinueAsGuest = {
                        markCompletedAndRun(onContinueAsGuest)
                    },
                    onCloseReplay = onCloseReplay
                )
            }

            // Bottom Pagination + Back / Next controls
            OnboardingBottomControls(
                currentPage = pagerState.currentPage,
                totalPages = OnboardingSlideCatalog.TOTAL_PAGES,
                primaryButtonRes = currentSlide.primaryButtonRes,
                reduceMotion = reduceMotion,
                onBack = {
                    navigateToPage(OnboardingSlideCatalog.previousPageFor(pagerState.currentPage))
                },
                onNext = {
                    navigateToPage(OnboardingSlideCatalog.nextPageFor(pagerState.currentPage))
                }
            )
        }
    }
}

private fun PagerState.calculatePageOffset(page: Int): Float =
    ((currentPage - page) + currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)

@Composable
private fun OnboardingTopBar(
    isFinalSlide: Boolean,
    showSkip: Boolean,
    isReplayMode: Boolean,
    onSkip: () -> Unit,
    onCloseReplay: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BAQuestTouchTargets.MinTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = if (isFinalSlide) {
                    stringResource(R.string.drawer_brand_tagline)
                } else {
                    stringResource(R.string.onboarding_brand_short)
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        when {
            showSkip -> {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = BAQuestTouchTargets.MinTarget)
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_action_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            isReplayMode -> {
                TextButton(
                    onClick = onCloseReplay,
                    modifier = Modifier
                        .heightIn(min = BAQuestTouchTargets.MinTarget)
                        .testTag("onboarding_close_replay_button")
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_action_close_tour),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                Spacer(modifier = Modifier.size(BAQuestTouchTargets.MinTarget))
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(
    slide: OnboardingSlideSpec,
    isPageActive: Boolean,
    reduceMotion: Boolean,
    pageOffset: Float,
    isReplayMode: Boolean,
    isCheckingAutoSignIn: Boolean,
    isSigningIn: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onCloseReplay: () -> Unit
) {
    var copyVisible by remember(slide.pageIndex) { mutableStateOf(reduceMotion || slide.pageIndex == 4) }
    LaunchedEffect(isPageActive, reduceMotion) {
        if (reduceMotion || isPageActive) {
            copyVisible = true
        }
    }

    val motionModifier = if (reduceMotion) {
        Modifier
    } else {
        val scale = 1f - (pageOffset * 0.05f)
        val alpha = 1f - (pageOffset * 0.35f)
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = BAQuestSpacing.sm)
            .then(motionModifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (slide.showAuthControls) {
            Arrangement.spacedBy(BAQuestSpacing.elementGap, Alignment.CenterVertically)
        } else {
            Arrangement.Center
        }
    ) {
        val illustrationDesc = stringResource(slide.illustrationDescRes)
        when (slide.pageIndex) {
            0 -> ZeroToHeroIllustration(
                isPageActive = isPageActive,
                reduceMotion = reduceMotion,
                contentDescriptionText = illustrationDesc
            )
            1 -> VirtualWorkplaceIllustration(
                isPageActive = isPageActive,
                reduceMotion = reduceMotion,
                contentDescriptionText = illustrationDesc
            )
            2 -> ThinkLikeBAIllustration(
                isPageActive = isPageActive,
                reduceMotion = reduceMotion,
                contentDescriptionText = illustrationDesc
            )
            3 -> BuildSkillsIllustration(
                isPageActive = isPageActive,
                reduceMotion = reduceMotion,
                contentDescriptionText = illustrationDesc
            )
            else -> FutureCareerIllustration(
                isPageActive = isPageActive,
                reduceMotion = reduceMotion,
                contentDescriptionText = illustrationDesc
            )
        }

        Spacer(modifier = Modifier.height(if (slide.showAuthControls) BAQuestSpacing.xs else BAQuestSpacing.md))

        // Animated Title, Subtitle, and Concise Description (no heavy enclosing card)
        AnimatedVisibility(
            visible = copyVisible,
            enter = if (reduceMotion) {
                fadeIn(tween(0))
            } else {
                fadeIn(tween(320)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 6 }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BAQuestSpacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.sm)
            ) {
                Text(
                    text = stringResource(slide.subtitleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(slide.titleRes),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(slide.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 420.dp)
                )
            }
        }

        // Slide 5 ONLY: Authentication Controls (immediately interactive, never blocked by animation)
        if (slide.showAuthControls) {
            Spacer(modifier = Modifier.height(BAQuestSpacing.xs))

            if (isReplayMode) {
                Button(
                    onClick = onCloseReplay,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("onboarding_finish_tour_button")
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_action_finish_tour),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                SlideFiveAuthControls(
                    isCheckingAutoSignIn = isCheckingAutoSignIn,
                    isSigningIn = isSigningIn,
                    errorMessage = errorMessage,
                    onDismissError = onDismissError,
                    onGoogleSignIn = onGoogleSignIn,
                    onContinueAsGuest = onContinueAsGuest
                )
            }
        }
    }
}

@Composable
private fun SlideFiveAuthControls(
    isCheckingAutoSignIn: Boolean,
    isSigningIn: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
    ) {
        if (errorMessage != null) {
            ErrorBanner(
                message = errorMessage,
                onDismiss = onDismissError
            )
        }

        // Primary Authentication Button: Continue with Google (official G logo badge)
        Button(
            onClick = onGoogleSignIn,
            enabled = !isSigningIn && !isCheckingAutoSignIn,
            shape = RoundedCornerShape(BAQuestRadii.button),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("google_sign_in_button")
        ) {
            if (isSigningIn || isCheckingAutoSignIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isCheckingAutoSignIn) {
                        stringResource(R.string.auth_checking_session)
                    } else {
                        stringResource(R.string.auth_signing_in)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleGLogoBadge(size = 16.dp)
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.action_sign_in_google),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Secondary Authentication Button: Continue as Guest
        OutlinedButton(
            onClick = onContinueAsGuest,
            enabled = !isSigningIn,
            shape = RoundedCornerShape(BAQuestRadii.button),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("guest_sign_in_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonOutline,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.action_continue_guest),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Text(
            text = stringResource(R.string.onboarding_auth_supporting_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp)
        )
    }
}

@Composable
private fun OnboardingBottomControls(
    currentPage: Int,
    totalPages: Int,
    @StringRes primaryButtonRes: Int?,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val pageAnnouncement = stringResource(
        R.string.onboarding_page_indicator_desc,
        currentPage + 1,
        totalPages
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = BAQuestSpacing.sm, bottom = BAQuestSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BAQuestSpacing.md)
    ) {
        // Five animated pagination indicators
        Row(
            modifier = Modifier
                .semantics(mergeDescendants = true) {
                    contentDescription = pageAnnouncement
                }
                .testTag("onboarding_pagination_indicators"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalPages) { index ->
                val isSelected = index == currentPage
                val pillWidth by animateDpAsState(
                    targetValue = if (isSelected) 26.dp else 8.dp,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 250),
                    label = "indicator_width_$index"
                )
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 250),
                    label = "indicator_color_$index"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(pillWidth)
                        .clip(CircleShape)
                        .background(pillColor)
                )
            }
        }

        // Back + Primary Navigation Button Row
        if (primaryButtonRes != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BAQuestSpacing.elementGap)
            ) {
                if (currentPage > 0) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(BAQuestRadii.button),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.onboarding_action_back),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(BAQuestRadii.button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("onboarding_next_button")
                ) {
                    Text(
                        text = stringResource(primaryButtonRes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else if (currentPage > 0) {
            // Subtle accessible Back button on Slide 5 so users don't rely exclusively on swipe
            TextButton(
                onClick = onBack,
                modifier = Modifier
                    .heightIn(min = BAQuestTouchTargets.MinTarget)
                    .testTag("onboarding_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.onboarding_action_back),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
