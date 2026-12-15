package kr.yeoreogae.ui.common

import androidx.compose.foundation.layout.heightIn

import androidx.compose.material3.minimumInteractiveComponentSize

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kr.yeoreogae.R
import kr.yeoreogae.data.Space
import kr.yeoreogae.ui.theme.SpaceColors
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt
import kr.yeoreogae.data.Icons as IconStore

// ───────── 버튼 ─────────

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            // 글자가 커서 두 줄이 되어도 잘리지 않게 높이는 최소만 정한다
            .heightIn(min = 56.dp)
            .clip(Ys.Button)
            .background(if (enabled) Yc.Brand else Yc.Brand.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Yc.OnBrand, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = Yt.Button, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(Ys.Button)
            .background(Yc.BrandSoft)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = Yt.Button.copy(color = Yc.Brand), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
}

/** 오른쪽 아래에 떠 있는 둥근 버튼 */
@Composable
fun FloatingPill(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(58.dp)
            .shadow(14.dp, Ys.Pill, ambientColor = Yc.Brand, spotColor = Yc.Brand)
            .clip(Ys.Pill)
            .background(Yc.Brand)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Yc.OnBrand, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = Yt.Button)
    }
}

@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 44.dp,
    tint: Color = Yc.Ink,
    background: Color = Color.Transparent,
) {
    Box(
        // 보이는 크기는 그대로, 누르는 자리는 최소 48dp (C9)
        Modifier.minimumInteractiveComponentSize().size(size).clip(CircleShape).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.52f)) }
}

/** 작은 알약 모양 텍스트 버튼 */
@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, filled: Boolean = false, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .clip(Ys.Pill)
            .background(if (filled) Yc.Brand else Yc.BrandSoft)
            .clickable(onClick = onClick)
            // 글자가 커서 두 줄이 되어도 위아래가 잘리지 않게
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (filled) Yc.OnBrand else Yc.Brand, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (filled) Yc.OnBrand else Yc.Brand, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

// ───────── 상단 ─────────

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 4.dp).height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back), onBack)
        else Spacer(Modifier.width(12.dp))
        Text(title, style = Yt.Title, modifier = Modifier.weight(1f).padding(start = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
fun BackTopBar(title: String, onBack: () -> Unit) = TopBar(title, onBack)

@Composable
fun Logo(modifier: Modifier = Modifier, size: Dp = 32.dp, withText: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.ic_logo), null, Modifier.size(size * 0.9f))
        if (withText) {
            Text(
                stringResource(R.string.app_name),
                fontSize = (size * (0.78f)).fixedSp(), lineHeight = (size * (0.78f)).fixedSp(),
                fontWeight = FontWeight.ExtraBold,
                color = Yc.Ink,
                letterSpacing = (-0.8).sp,
                modifier = Modifier.padding(start = size * 0.28f),
            )
        }
    }
}

// ───────── 설정 목록 ─────────

/** 제목이 있는 묶음 카드 */
@Composable
fun Section(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        if (title != null) Text(title, style = Yt.Label, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp, top = 18.dp))
        Column(Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card), content = content)
    }
}

@Composable
fun SectionItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: String? = null,
    danger: Boolean = false,
    showChevron: Boolean = true,
    onClick: (() -> Unit)?,
) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp))
                    .background(if (danger) Yc.Danger.copy(alpha = 0.12f) else Yc.BrandSoft),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = if (danger) Yc.Danger else Yc.Brand, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(14.dp))
        }
        // 설명이 있는 항목에 긴 값('30초 후' 등)을 오른쪽에 두면 설명이 4줄로 눌린다 (F6) → 그럴 땐 설명 아래에 따로.
        // 설명이 없어도 값이 길거나 글자를 크게 쓰면 제목이 한 글자씩 세로로 깨지므로 아래로
        val big = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
        val below = trailing != null && trailing.length > 3 && (subtitle != null || big || trailing.length > 12)
        Column(Modifier.weight(1f)) {
            Text(title, style = Yt.Body.copy(fontWeight = FontWeight.SemiBold, color = if (danger) Yc.Danger else Yc.Ink))
            if (subtitle != null) Text(subtitle, style = Yt.Caption)
            if (below) Text(trailing!!, style = Yt.Caption.copy(color = Yc.Brand, fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(top = 4.dp))
        }
        if (!below) trailing?.let { Text(it, style = Yt.BodySub.copy(fontSize = 14.sp), modifier = Modifier.padding(start = 8.dp)) }
        if (showChevron && onClick != null) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Yc.Hint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun SectionDivider() = Box(Modifier.fillMaxWidth().padding(start = 18.dp).height(1.dp).background(Yc.Line))

/** 예전 화면 호환용 한 줄 항목 */
@Composable
fun SettingRow(title: String, trailing: String? = null, showChevron: Boolean = true, onClick: (() -> Unit)?) =
    Section(null, Modifier.padding(vertical = 4.dp)) { SectionItem(title, trailing = trailing, showChevron = showChevron, onClick = onClick) }

// ───────── 아이콘 ─────────

@Composable
private fun rememberBitmap(key: Any?, load: () -> Bitmap?): Bitmap? {
    val bmp by produceState<Bitmap?>(initialValue = null, key) {
        value = withContext(Dispatchers.IO) { load() }
    }
    return bmp
}

@Composable
fun PackageIcon(packageName: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp = rememberBitmap(packageName) { IconStore.appIcon(ctx, packageName) }
    IconBox(bmp, size, modifier)
}

@Composable
private fun IconBox(bmp: Bitmap?, size: Dp, modifier: Modifier) {
    if (bmp != null) Image(bmp.asImageBitmap(), null, modifier.size(size))
    else Box(modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(Yc.Chip))
}

/** 공간 아바타: 사용자 지정 아이콘이 있으면 그것, 없으면 색 라벨 원 + 번호 */
@Composable
fun SpaceAvatar(space: Space, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val color = SpaceColors.of(space.colorTag, space.number)
    if (space.customIconPath != null) {
        val bmp = rememberBitmap(space.customIconPath) { IconStore.spaceIcon(ctx, space) }
        Box(modifier.size(size)) {
            if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(size).clip(CircleShape))
            Box(
                Modifier.align(Alignment.BottomEnd).size(size * 0.38f).clip(CircleShape).background(Yc.Card)
                    .padding(2.dp).clip(CircleShape).background(color),
                contentAlignment = Alignment.Center,
            ) { Text("${space.number}", color = Color.White, fontSize = (size * (0.2f)).fixedSp(), lineHeight = (size * (0.2f)).fixedSp(), fontWeight = FontWeight.Bold) }
        }
    } else {
        // 작게 쓸 때(다른 아이콘 위 배지)는 진한 색 원 + 흰 숫자로 잘 보이게
        val small = size < 32.dp
        Box(
            modifier.size(size).clip(CircleShape).background(if (small) color else color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${space.number}",
                color = if (small) Color.White else color,
                fontSize = (size * (if (small) 0.55f else 0.42f)).fixedSp(), lineHeight = (size * (if (small) 0.55f else 0.42f)).fixedSp(),
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

/** 원본 앱 아이콘 + 오른쪽 아래 색 번호 (바로가기·링크 선택 등) */
@Composable
fun SpaceIcon(space: Space, size: Dp, modifier: Modifier = Modifier, notificationCount: Int = 0) {
    val ctx = LocalContext.current
    val bmp = rememberBitmap(space.customIconPath to space.packageName) { IconStore.spaceIcon(ctx, space) }
    Box(modifier.size(size * 1.12f)) {
        IconBox(bmp, size, Modifier.align(Alignment.TopStart))
        NumberBadge(space.number, size * 0.44f, Modifier.align(Alignment.BottomEnd), SpaceColors.of(space.colorTag, space.number))
        if (notificationCount > 0) CountBadge(notificationCount, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
fun NumberBadge(number: Int, size: Dp, modifier: Modifier = Modifier, color: Color = Yc.Brand) {
    Box(
        modifier.size(size).clip(CircleShape).background(Yc.Card).padding(size * 0.08f).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            number.toString(), color = Color.White, fontWeight = FontWeight.Bold,
            fontSize = (size * (if (number > 9) 0.4f else 0.5f)).fixedSp(), lineHeight = (size * (if (number > 9) 0.4f else 0.5f)).fixedSp(), maxLines = 1,
        )
    }
}

@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.heightIn(min = 20.dp).clip(CircleShape).background(Yc.Danger).border(2.dp, Yc.Card, CircleShape)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 99) "99+" else "$count", color = Color.White, fontSize = 11.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold)
    }
}

// ───────── 기타 ─────────

@Composable
fun SectionCaption(text: String, modifier: Modifier = Modifier) = Text(text, style = Yt.BodySub, modifier = modifier)

@Composable
fun EllipsisText(text: String, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) =
    Text(text, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier)

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))

/** "3분 전" 같은 상대 시간 */
fun relativeTime(context: Context, t: Long?, now: Long = System.currentTimeMillis()): String {
    val res = context.resources
    if (t == null) return res.getString(R.string.common_never_opened)
    val m = (now - t) / 60_000
    return when {
        m < 1 -> res.getString(R.string.common_used_just_now)
        m < 60 -> res.getQuantityString(R.plurals.common_used_minutes_ago, m.toInt(), m)
        m < 60 * 24 -> (m / 60).let { res.getQuantityString(R.plurals.common_used_hours_ago, it.toInt(), it) }
        m < 60 * 24 * 30 -> (m / 60 / 24).let { res.getQuantityString(R.plurals.common_used_days_ago, it.toInt(), it) }
        else -> res.getString(R.string.common_unused_over_month)
    }
}

@Composable
fun relativeTime(t: Long?, now: Long = System.currentTimeMillis()): String = relativeTime(LocalContext.current, t, now)

/** 정해진 크기(dp) 상자 안의 글자: 기기 글꼴 크기를 키워도 상자 밖으로 넘치지 않게 고정 (C9) */
@Composable
fun Dp.fixedSp(): androidx.compose.ui.unit.TextUnit = with(androidx.compose.ui.platform.LocalDensity.current) { this@fixedSp.toSp() }
