package com.genesisbjj.timer

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(
    initial: Config,
    workouts: List<Workout?>,
    onSave: (Int, Workout) -> Unit,
    onDelete: (Int) -> Unit,
    onStart: (Config) -> Unit,
    modifier: Modifier = Modifier,
) {
    var fightMin by rememberSaveable { mutableStateOf((initial.fightSeconds / 60).toString()) }
    var fightSec by rememberSaveable { mutableStateOf((initial.fightSeconds % 60).toString()) }
    var restMin by rememberSaveable { mutableStateOf((initial.restSeconds / 60).toString()) }
    var restSec by rememberSaveable { mutableStateOf((initial.restSeconds % 60).toString()) }
    var rounds by rememberSaveable { mutableStateOf(initial.rounds.toString()) }

    fun seconds(min: String, sec: String) = (min.toIntOrNull() ?: 0) * 60 + (sec.toIntOrNull() ?: 0)
    var warning by rememberSaveable { mutableStateOf(initial.warningSeconds > 0) }
    var warningSec by rememberSaveable {
        mutableStateOf((if (initial.warningSeconds > 0) initial.warningSeconds else 10).toString())
    }
    val fight = seconds(fightMin, fightSec)
    val roundCount = rounds.toIntOrNull() ?: 0
    val warningValue = warningSec.toIntOrNull() ?: 0
    // O aviso precisa caber dentro do round, senao nunca tocaria.
    val warningValid = !warning || warningValue in 1 until fight
    val valid = fight > 0 && roundCount in 1..MAX_ROUNDS && warningValid
    val current = Config(fight, seconds(restMin, restSec), roundCount, if (warning) warningValue else 0)

    // Vaga selecionada (para alterar ou excluir) e dialogos abertos; -1 = nenhum.
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var saving by rememberSaveable { mutableIntStateOf(-1) }
    var deleting by rememberSaveable { mutableIntStateOf(-1) }

    fun fill(config: Config) {
        fightMin = (config.fightSeconds / 60).toString()
        fightSec = (config.fightSeconds % 60).toString()
        restMin = (config.restSeconds / 60).toString()
        restSec = (config.restSeconds % 60).toString()
        rounds = config.rounds.toString()
        warning = config.warningSeconds > 0
        if (warning) warningSec = config.warningSeconds.toString()
    }

    val library: @Composable () -> Unit = {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            val saved = workouts.indices.filter { workouts[it] != null }
            Text("Meus treinos (${saved.size} de $CUSTOM_SLOTS)")
            saved.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { slot ->
                        val workout = workouts[slot]!!
                        WorkoutButton(workout.name, selected = selected == slot, Modifier.weight(1f)) {
                            selected = slot
                            fill(workout.config)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (selected >= 0 && workouts[selected] != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = { saving = selected }, enabled = valid) { Text("Salvar alterações") }
                    TextButton(onClick = { deleting = selected }) { Text("Excluir") }
                }
            }
            val free = workouts.indexOfFirst { it == null }
            if (free >= 0) {
                WorkoutButton("+ Salvar treino atual", selected = false, Modifier.fillMaxWidth(), valid) {
                    saving = free
                }
            }
        }
    }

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
                1..MAX_ROUNDS,
                Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth().toggleable(warning, role = Role.Switch) { warning = it },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Avisar tempo final", Modifier.weight(1f))
                Switch(checked = warning, onCheckedChange = null)
            }
            if (warning) {
                NumberField(
                    warningSec,
                    { warningSec = it },
                    "Avisar quantos segundos antes do fim",
                    1..MAX_WARNING_SECONDS,
                    Modifier.fillMaxWidth(),
                )
                if (!warningValid) {
                    Text(
                        "Use um valor maior que 0 e menor que o tempo do round.",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Button(
                onClick = { onStart(current) },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().height(64.dp),
            ) { Text("INICIAR", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        }
    }

    BoxWithConstraints(modifier.fillMaxSize().imePadding()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    header()
                    library()
                }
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
                library()
                form()
            }
        }
    }

    if (saving >= 0) {
        var name by rememberSaveable { mutableStateOf(workouts[saving]?.name.orEmpty()) }
        AlertDialog(
            onDismissRequest = { saving = -1 },
            title = { Text("Salvar treino") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(current.summary)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(MAX_NAME) },
                        label = { Text("Nome do treino") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSave(saving, Workout(name.trim(), current))
                        selected = saving
                        saving = -1
                    },
                    enabled = name.isNotBlank() && valid,
                ) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { saving = -1 }) { Text("Voltar") } },
        )
    }

    if (deleting >= 0) {
        AlertDialog(
            onDismissRequest = { deleting = -1 },
            title = { Text("Excluir treino?") },
            text = { Text(workouts[deleting]?.name.orEmpty()) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(deleting)
                    selected = -1
                    deleting = -1
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { deleting = -1 }) { Text("Voltar") } },
        )
    }
}

@Composable
private fun WorkoutButton(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val sized = modifier.height(52.dp)
    val padding = PaddingValues(horizontal = 8.dp)
    val text: @Composable RowScope.() -> Unit = {
        Text(label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (selected) {
        Button(onClick, sized, contentPadding = padding, content = text)
    } else {
        OutlinedButton(onClick, sized, enabled = enabled, contentPadding = padding, content = text)
    }
}

@Composable
private fun TimeRow(min: String, onMin: (String) -> Unit, sec: String, onSec: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        NumberField(
            min,
            { onMin(it.toIntOrNull()?.coerceAtMost(MAX_MINUTES)?.toString() ?: "") },
            "Minutos",
            0..MAX_MINUTES,
            Modifier.weight(1f),
        )
        NumberField(
            sec,
            { onSec(it.toIntOrNull()?.coerceAtMost(59)?.toString() ?: "") },
            "Segundos",
            0..59,
            Modifier.weight(1f),
        )
    }
}

/** Campo numerico: ao tocar, abre a roleta em vez do teclado. */
@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    range: IntRange,
    modifier: Modifier,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        // Camada por cima do campo para o toque abrir a roleta.
        Box(Modifier.matchParentSize().clickable(onClickLabel = label) { picking = true })
    }
    if (picking) {
        NumberPickerDialog(
            title = label,
            initial = value.toIntOrNull() ?: range.first,
            range = range,
            onDismiss = { picking = false },
        ) {
            picking = false
            onChange(it.toString())
        }
    }
}
