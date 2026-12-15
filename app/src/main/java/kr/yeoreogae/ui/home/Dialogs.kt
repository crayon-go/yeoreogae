package kr.yeoreogae.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kr.yeoreogae.R
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

@Composable
fun BaseDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: String? = null,
    danger: Boolean = false,
    dismissLabel: String = stringResource(R.string.home_cancel),
    onConfirm: (() -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(24.dp),
        ) {
            // 가로 화면·큰 글자에서 내용이 길면 내용만 스크롤하고 버튼 줄은 항상 보이게
            Column(Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Text(title, style = Yt.Title.copy(fontSize = 20.sp))
                VSpace(12.dp)
                content()
            }
            VSpace(24.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(dismissLabel, Yc.Chip, Yc.Ink, Modifier.weight(1f), onDismiss)
                if (confirm != null && onConfirm != null) {
                    DialogButton(confirm, if (danger) Yc.Danger else Yc.Brand, if (danger) androidx.compose.ui.graphics.Color.White else Yc.OnBrand, Modifier.weight(1f), onConfirm)
                }
            }
        }
    }
}

@Composable
private fun DialogButton(
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.heightIn(min = 52.dp).clip(Ys.Button).background(bg).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirm: String,
    danger: Boolean = false,
    dismissLabel: String = stringResource(R.string.home_cancel),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = BaseDialog(title, onDismiss, confirm, danger, dismissLabel, onConfirm = onConfirm) {
    Text(message, style = Yt.BodySub)
}

@Composable
fun RenameDialog(current: String, placeholder: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var value by remember { mutableStateOf(TextFieldValue(current, TextRange(0, current.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BaseDialog(stringResource(R.string.home_rename), onDismiss, stringResource(R.string.home_save), onConfirm = { onSave(value.text) }) {
        Box(
            Modifier.fillMaxWidth().clip(Ys.Field).background(Yc.Bg).padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            if (value.text.isEmpty()) Text(placeholder, style = Yt.Body.copy(color = Yc.Hint))
            BasicTextField(
                value = value,
                onValueChange = { if (it.text.length <= 30) value = it },
                singleLine = true,
                textStyle = Yt.Body,
                cursorBrush = SolidColor(Yc.Brand),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(value.text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        VSpace(8.dp)
        Text(stringResource(R.string.home_rename_empty_hint, placeholder), style = Yt.Caption)
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label, style = Yt.BodySub, modifier = Modifier.width(96.dp))
        Spacer(Modifier.width(8.dp))
        Text(value, style = Yt.Body.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
    }
}
