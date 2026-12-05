package com.genesisbjj.timer

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(initial: Config, onStart: (Config) -> Unit, modifier: Modifier = Modifier) {
    var fightMin by rememberSaveable { mutableStateOf((initial.fightSeconds / 60).toString()) }
    var fightSec by rememberSaveable { mutableStateOf((initial.fightSeconds % 60).toString()) }
    var restMin by rememberSaveable { mutableStateOf((initial.restSeconds / 60).toString()) }
    var restSec by rememberSaveable { mutableStateOf((initial.restSeconds % 60).toString()) }
    var rounds by rememberSaveable { mutableStateOf(initial.rounds.toString()) }

    fun seconds(min: String, sec: String) = (min.toIntOrNull() ?: 0) * 60 + (sec.toIntOrNull() ?: 0)
    var warning by rememberSaveable { mutableStateOf(initial.warning) }
    val fight = seconds(fightMin, fightSec)
    val roundCount = rounds.toIntOrNull() ?: 0
    val valid = fight > 0 && roundCount in 1..MAX_ROUNDS

    val header: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.logo), "GNS Academy", Modifier.size(150.dp))
            Text("Genesis BJJ Timer", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
    val form: @Composable () -> Unit = {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Text("Tempo do round")
            TimeRow(fightMin, { fightMin = it }, fightSec, { fightSec = it })
            Text("Descanso entre rounds")
            TimeRow(restMin, { restMin = it }, restSec, { restSec = it })
            NumberField(
                rounds,
                { rounds = it.toIntOrNull()?.coerceAtMost(MAX_ROUNDS)?.toString() ?: "" },
                "Rounds (1 a $MAX_ROUNDS)",
                Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth().toggleable(warning, role = Role.Switch) { warning = it },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Aviso nos 10 segundos finais", Modifier.weight(1f))
                Switch(checked = warning, onCheckedChange = null)
            }
            Button(
                onClick = { onStart(Config(fight, seconds(restMin, restSec), roundCount, warning)) },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().height(64.dp),
            ) { Text("INICIAR", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        }
    }

    BoxWithConstraints(modifier.fillMaxSize().imePadding()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { header() }
                Box(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) { form() }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                header()
                form()
            }
        }
    }
}

@Composable
private fun TimeRow(min: String, onMin: (String) -> Unit, sec: String, onSec: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        NumberField(
            min,
            { onMin(it.toIntOrNull()?.coerceAtMost(MAX_MINUTES)?.toString() ?: "") },
            "Minutos",
            Modifier.weight(1f),
        )
        NumberField(
            sec,
            { onSec(it.toIntOrNull()?.coerceAtMost(59)?.toString() ?: "") },
            "Segundos",
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onChange(text.filter(Char::isDigit).take(4)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
