package com.genesisbjj.timer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val ITEM_HEIGHT = 52.dp
private const val VISIBLE_ITEMS = 5

/** Janela com a roleta de numeros; o botao "Digitar" troca para o teclado. */
@Composable
fun NumberPickerDialog(
    title: String,
    initial: Int,
    range: IntRange,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val start = initial.coerceIn(range)
    val list = rememberLazyListState(start - range.first)
    val itemPx = with(LocalDensity.current) { ITEM_HEIGHT.toPx() }
    // Numero que esta no meio da roleta.
    val centered by remember {
        derivedStateOf {
            val extra = if (list.firstVisibleItemScrollOffset > itemPx / 2) 1 else 0
            (range.first + list.firstVisibleItemIndex + extra).coerceIn(range)
        }
    }
    var typing by rememberSaveable { mutableStateOf(false) }
    var text by remember { mutableStateOf(TextFieldValue()) }
    val number = if (typing) text.text.toIntOrNull()?.coerceIn(range) else centered

    fun confirm() {
        if (number != null) onConfirm(number)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (typing) {
                    TypeField(text, range, { text = it }, ::confirm)
                } else {
                    Wheel(list, range, centered)
                    TextButton(onClick = {
                        // Comeca com o numero selecionado: e so digitar por cima.
                        val value = centered.toString()
                        text = TextFieldValue(value, TextRange(0, value.length))
                        typing = true
                    }) { Text("Digitar") }
                }
            }
        },
        confirmButton = { TextButton(onClick = ::confirm, enabled = number != null) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Voltar") } },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Wheel(list: LazyListState, range: IntRange, centered: Int) {
    val scope = rememberCoroutineScope()
    Box(Modifier.width(160.dp).height(ITEM_HEIGHT * VISIBLE_ITEMS), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().height(ITEM_HEIGHT)
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
        )
        LazyColumn(
            state = list,
            flingBehavior = rememberSnapFlingBehavior(list),
            contentPadding = PaddingValues(vertical = ITEM_HEIGHT * (VISIBLE_ITEMS / 2)),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(range.count()) { index ->
                val number = range.first + index
                val selected = number == centered
                Box(
                    Modifier.fillMaxWidth().height(ITEM_HEIGHT)
                        .clickable { scope.launch { list.animateScrollToItem(index) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        number.toString(),
                        fontSize = if (selected) 32.sp else 22.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) Color.White else Color.Gray,
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeField(
    value: TextFieldValue,
    range: IntRange,
    onChange: (TextFieldValue) -> Unit,
    onDone: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    OutlinedTextField(
        value = value,
        onValueChange = { new -> if (new.text.length <= 4 && new.text.all(Char::isDigit)) onChange(new) },
        supportingText = { Text("De ${range.first} a ${range.last}") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.focusRequester(focus),
    )
    LaunchedEffect(Unit) { focus.requestFocus() }
}
