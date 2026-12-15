package kr.yeoreogae.ui.home

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import kr.yeoreogae.R
import kr.yeoreogae.data.Space
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 요일 비트: 일=1, 월=2, … 토=64 (엔진 SpaceMeta.inHours 와 같음) */
object Hours {
    const val WEEKDAYS = 0b0111110
    const val WEEKEND = 0b1000001
    const val EVERYDAY = 0b1111111

    fun time(context: Context, min: Int): String {
        val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, min / 60); set(Calendar.MINUTE, min % 60) }
        return android.text.format.DateFormat.getTimeFormat(context).format(c.time)
    }

    fun days(context: Context, days: Int): String = when (days) {
        WEEKDAYS -> context.getString(R.string.hours_weekdays)
        WEEKEND -> context.getString(R.string.hours_weekend)
        EVERYDAY -> context.getString(R.string.hours_everyday)
        else -> {
            val names = DateFormatSymbols(Locale.getDefault()).shortWeekdays // [1]=일 … [7]=토
            // 월요일부터 보여 준다
            listOf(1, 2, 3, 4, 5, 6, 0).filter { days and (1 shl it) != 0 }.joinToString(", ") { names[it + 1] }
        }
    }

    /** 공간 메뉴에 보이는 한 줄: '항상 받아요' 또는 '평일 오전 9:00–오후 6:00' */
    fun summary(context: Context, s: Space): String =
        if (s.hoursDays == 0) context.getString(R.string.hours_always)
        else "${days(context, s.hoursDays)} ${time(context, s.hoursStart)}–${time(context, s.hoursEnd)}"
}

/** 알림 받는 시간 고르기 (D5). 30분 단위 */
@Composable
fun HoursDialog(space: Space, onSave: (days: Int, start: Int, end: Int) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(space.hoursDays != 0) }
    var days by remember { mutableIntStateOf(if (space.hoursDays != 0) space.hoursDays else Hours.WEEKDAYS) }
    var start by remember { mutableIntStateOf(space.hoursStart) }
    var end by remember { mutableIntStateOf(space.hoursEnd) }
    BaseDialog(
        stringResource(R.string.hours_title), onDismiss, stringResource(R.string.home_save),
        onConfirm = { onSave(if (on && days != 0) days else 0, start, end) },
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.hours_enable), style = Yt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                Switch(on, { on = it }, colors = SwitchDefaults.colors(checkedTrackColor = Yc.Brand))
            }
            VSpace(4.dp)
            Text(stringResource(R.string.hours_note), style = Yt.Caption)
            if (on) {
                VSpace(16.dp)
                // 화면에는 짧은 이름. 앞 두 글자만 자르면 베트남어(Th 2…Th 7)·포르투갈어(seg/sex)·인도네시아어(Sen/Sel)에서 요일이 같아 보였다
                val names = remember { DateFormatSymbols(Locale.getDefault()).weekdays }
                val short = remember {
                    runCatching {
                        android.icu.text.DateFormatSymbols(Locale.getDefault())
                            .getWeekdays(android.icu.text.DateFormatSymbols.STANDALONE, android.icu.text.DateFormatSymbols.SHORT)
                    }.getOrNull() ?: DateFormatSymbols(Locale.getDefault()).shortWeekdays
                }
                // 일곱 요일이 대화상자 폭에 맞게 나눠 갖는다 (한 칸 약 40dp)
                Row(Modifier.fillMaxWidth()) {
                    listOf(1, 2, 3, 4, 5, 6, 0).forEach { d ->
                        val sel = days and (1 shl d) != 0
                        Box(
                            Modifier.weight(1f).padding(2.dp).aspectRatio(1f).clip(CircleShape)
                                .background(if (sel) Yc.Brand else Yc.BrandSoft)
                                .clickable(role = Role.Checkbox) { days = days xor (1 shl d) }
                                .semantics { contentDescription = names[d + 1] },
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.foundation.text.BasicText(
                                short[d + 1].trimEnd('.'),
                                style = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (sel) Yc.OnBrand else Yc.Brand, textAlign = TextAlign.Center),
                                maxLines = 1,
                                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
                            )
                        }
                    }
                }
                VSpace(14.dp)
                TimeRow(stringResource(R.string.hours_from), start) { start = it }
                VSpace(8.dp)
                TimeRow(stringResource(R.string.hours_to), end) { end = it }
                if (end <= start) {
                    VSpace(6.dp)
                    Text(stringResource(R.string.hours_overnight), style = Yt.Caption)
                }
            }
        }
    }
}

@Composable
private fun TimeRow(label: String, value: Int, onChange: (Int) -> Unit) {
    val ctx = LocalContext.current
    val step = 30
    Row(
        Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Bg).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = Yt.Body, modifier = Modifier.weight(1f))
        Step(Icons.Rounded.Remove, stringResource(R.string.hours_earlier, label)) { onChange((value - step).mod(24 * 60)) }
        Text(Hours.time(ctx, value), style = Yt.Body.copy(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), modifier = Modifier.width(96.dp))
        Step(Icons.Rounded.Add, stringResource(R.string.hours_later, label)) { onChange((value + step).mod(24 * 60)) }
    }
}

@Composable
private fun Step(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.minimumInteractiveComponentSize().size(36.dp).clip(CircleShape).background(Yc.BrandSoft).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = Yc.Brand, modifier = Modifier.size(18.dp)) }
}
