package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RestaurantCatalog
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.SaffronBright
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BrandSplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.72f) }
    val alpha = remember { Animatable(0f) }
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_madghout_logo) else null

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing)) }
        launch { alpha.animateTo(1f, animationSpec = tween(650)) }
        delay(1700L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E090B), CrimsonDeep, Color(0xFF3E081C))
                )
            )
            .clickable(onClick = onFinished),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .scale(scale.value)
                .alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF0E0B0B),
                border = BorderStroke(2.dp, SaffronBright),
                shadowElevation = 20.dp,
                modifier = Modifier.size(width = 210.dp, height = 160.dp),
            ) {
                AsyncImage(
                    model = R.drawable.img_madghout_logo,
                    contentDescription = RestaurantCatalog.BRAND_NAME_AR,
                    placeholder = previewLogo,
                    error = previewLogo,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(22.dp)),
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = RestaurantCatalog.BRAND_NAME_AR,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = CrimsonPrimary,
            ) {
                Text(
                    text = RestaurantCatalog.BRAND_SLOGAN_AR,
                    style = MaterialTheme.typography.titleSmall,
                    color = SaffronBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = RestaurantCatalog.BRAND_TAGLINE_AR,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private data class OnboardingSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val imageRes: Int,
    val icon: ImageVector,
)

@Composable
fun OnboardingCarouselScreen(onFinish: () -> Unit) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                badge = "أصالة المذاق السعودي",
                title = "مضغوط ألف 1000.. يوصلك ساخن لباب بيتك",
                subtitle = "من قدور الضغط الفاخرة إلى سفرتك مباشرة بنكهة اللومي والهيل والخلطة السرية التي لا تُقاوم.",
                imageRes = R.drawable.img_storefront,
                icon = Icons.Rounded.LocalFireDepartment,
            ),
            OnboardingSlide(
                badge = "جديدنا في المنيو",
                title = "مضغوط العقبة وأشهى أطباق الحاشي والحمام",
                subtitle = "اكتشف جديدنا من مضغوط العقبة بالحاشي والدجاج، مع عروض حصرية وتوصيل مجاني للطلبات فوق 120 ر.س.",
                imageRes = R.drawable.img_promo_aqaba,
                icon = Icons.Rounded.Verified,
            ),
            OnboardingSlide(
                badge = "توصيل ذكي وسريع",
                title = "تتبع مباشر للمندوب وفاتورة ضريبية فورية",
                subtitle = "حدد موقعك في ظهرة لبن بضغطة زر، تابع تحرك مندوبك لحظة بلحظة، واستلم فاتورتك الإلكترونية فوراً.",
                imageRes = R.drawable.img_hashi_madghout,
                icon = Icons.Rounded.DeliveryDining,
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == slides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF140D10)),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val slide = slides[page]
            val preview = if (LocalInspectionMode.current) painterResource(slide.imageRes) else null

            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = slide.imageRes,
                    contentDescription = slide.title,
                    placeholder = preview,
                    error = preview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 3.8f)
                        .align(Alignment.TopCenter),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.4f),
                                0.42f to Color(0xFF1B0B11).copy(alpha = 0.6f),
                                0.62f to Color(0xFF140D10),
                                1.0f to Color(0xFF0E090B),
                            )
                        ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 148.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CrimsonPrimary.copy(alpha = 0.92f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(slide.icon, null, tint = SaffronBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = slide.badge,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Skip button at top
        TextButton(
            onClick = onFinish,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("onboarding_skip_button"),
        ) {
            Text(
                text = "تخطي",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.9f),
            )
        }

        // Bottom indicators & CTA button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(slides.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (active) 28.dp else 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (active) SaffronBright else Color.White.copy(alpha = 0.35f)),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (isLast) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonPrimary,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("onboarding_next_button"),
            ) {
                Text(
                    text = if (isLast) "ابدأ الطلب الآن" else "التالي",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(20.dp))
            }
        }
    }
}
