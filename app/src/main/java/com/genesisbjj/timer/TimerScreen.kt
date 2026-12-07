package com.genesisbjj.timer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun TimerScreen(
    state: TimerState,
    totalRounds: Int,
    warningSeconds: Int,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onSkip: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmEnd by rememberSaveable { mutableStateOf(false) }
    val finished = state.phase == Phase.FINISHED
    // A confirmacao vale so para o periodo em que foi pedida: se ele acabar, o dialogo some.
    val period = "${state.phase}-${state.round}"
    var confirmRestart by rememberSaveable { mutableStateOf("") }
    var confirmSkip by rememberSaveable { mutableStateOf("") }

    // Mantem a tela ligada enquanto o timer estiver aberto.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { if (finished) onEnd() else confirmEnd = true }

    val color = when {
        finished -> Color(0xFF14375E)
        !state.running -> Color(0xFF333333)
        state.phase == Phase.REST -> Color(0xFF1B6E3A)
        state.phase == Phase.FIGHT && state.remainingSeconds <= warningSeconds -> Color(0xFFA32020)
        else -> Color(0xFF14375E)
    }
    val title = when {
        finished -> "TREINO ENCERRADO"
        state.phase == Phase.REST -> "DESCANSO"
        state.phase == Phase.PREPARE -> "PREPARAR"
        else -> "ROUND"
    } + if (!state.running && !finished) " (PARADO)" else ""

    val seconds = state.remainingSeconds
    val time = if (state.phase == Phase.PREPARE) {
        seconds.toString()
    } else {
        String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(color).then(modifier).padding(16.dp)) {
        val landscape = maxWidth > maxHeight
        // Tamanho em dp (ignora a escala de fonte) para o relogio sempre caber.
        val digitSize = minOf(maxWidth / (maxOf(time.length, 5) * 0.62f), maxHeight * if (landscape) 0.5f else 0.35f)
        val digitSp = with(LocalDensity.current) { digitSize.toSp() }

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo), "GNS Academy", Modifier.size(if (landscape) 48.dp else 96.dp))
                Spacer(Modifier.width(12.dp))
                Text(title, fontSize = if (landscape) 28.sp else 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    time,
                    style = TextStyle(fontSize = digitSp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                )
                Text("Round ${state.round} de $totalRounds", fontSize = 28.sp, color = Color.White)
            }
            val pause: @Composable RowScope.() -> Unit = {
                ControlButton(if (state.running) "PARAR" else "CONTINUAR", onTogglePause)
                ControlButton("REINICIAR") { confirmRestart = period }
            }
            val others: @Composable RowScope.() -> Unit = {
                // So pede confirmacao para pular um round; descanso e contagem pulam direto.
                ControlButton("PULAR") { if (state.phase == Phase.FIGHT) confirmSkip = period else onSkip() }
                ControlButton("ENCERRAR") { confirmEnd = true }
            }
            when {
                finished -> ButtonRow { ControlButton("ENCERRAR", onEnd) }
                landscape -> ButtonRow { pause(); others() }
                // Em retrato os quatro botoes nao cabem lado a lado.
                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ButtonRow(pause)
                    ButtonRow(others)
                }
            }
        }
    }

    if (confirmRestart == period) {
        ConfirmDialog(
            title = "Reiniciar o tempo?",
            text = "O tempo volta ao início. O round ${state.round} é mantido.",
            action = "Reiniciar",
            onConfirm = onRestart,
            onDismiss = { confirmRestart = "" },
        )
    }

    if (confirmSkip == period) {
        ConfirmDialog(
            title = "Pular o round ${state.round}?",
            text = "O round termina agora.",
            action = "Pular",
            onConfirm = onSkip,
            onDismiss = { confirmSkip = "" },
        )
    }

    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text("Encerrar o treino?") },
            text = { Text("A contagem de tempo e de rounds será zerada.") },
            confirmButton = {
                TextButton(onClick = { confirmEnd = false; onEnd() }) { Text("Encerrar") }
            },
            dismissButton = { TextButton(onClick = { confirmEnd = false }) { Text("Voltar") } },
        )
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    action: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm() }) { Text(action) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Voltar") } },
    )
}

@Composable
private fun ButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun RowScope.ControlButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
        contentPadding = PaddingValues(horizontal = 4.dp),
        modifier = Modifier.weight(1f).height(64.dp),
    ) { Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}
