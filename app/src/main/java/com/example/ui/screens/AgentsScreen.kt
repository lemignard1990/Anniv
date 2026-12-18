package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Agent
import com.example.data.model.BirthdayConstants
import com.example.data.model.BirthdayDateUtils
import com.example.ui.components.AgentAvatar
import com.example.ui.components.CountdownBadge
import com.example.ui.components.EmptyCelebrationIllustration
import com.example.ui.theme.AgentAvatarColors
import com.example.ui.theme.CelebrationGold

@Composable
fun AgentsScreen(
    agents: List<Agent>,
    showAddDialogInitially: Boolean = false,
    onConsumeInitialDialog: () -> Unit = {},
    onSaveAgent: (Agent, Boolean) -> Unit,
    onDeleteAgent: (Agent) -> Unit,
    onOpenCampaignForAgent: (Agent) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf("Tous") }
    var editingAgent by remember { mutableStateOf<Agent?>(null) }
    var showFormDialog by remember { mutableStateOf(showAddDialogInitially) }
    var pendingDeleteAgent by remember { mutableStateOf<Agent?>(null) }

    androidx.compose.runtime.LaunchedEffect(showAddDialogInitially) {
        if (showAddDialogInitially) {
            showFormDialog = true
            onConsumeInitialDialog()
        }
    }

    val departments = remember(agents) {
        listOf("Tous") + agents.map { it.department }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredAgents = remember(agents, searchQuery, selectedDept) {
        agents.filter { agent ->
            val matchesDept = selectedDept == "Tous" || agent.department == selectedDept
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                agent.fullName.lowercase().contains(q) ||
                agent.department.lowercase().contains(q) ||
                agent.role.lowercase().contains(q)
            matchesDept && matchesQuery
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAgent = null
                    showFormDialog = true
                },
                modifier = Modifier.testTag("add_agent_fab"),
                containerColor = CelebrationGold,
                contentColor = Color.White
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Ajouter un agent")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Rechercher un agent ou service...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agents_search_input"),
                        shape = MaterialTheme.shapes.medium
                    )

                    if (departments.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            departments.forEach { dept ->
                                FilterChip(
                                    selected = selectedDept == dept,
                                    onClick = { selectedDept = dept },
                                    label = { Text(dept) }
                                )
                            }
                        }
                    }
                }

                if (filteredAgents.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmptyCelebrationIllustration()
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (agents.isEmpty()) "Aucun agent enregistré" else "Aucun résultat",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (agents.isEmpty()) {
                                "Ajoutez les collaborateurs pour activer les rappels et les cotisations d'anniversaire."
                            } else {
                                "Essayez un autre mot-clé ou filtre de service."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredAgents, key = { it.id }) { agent ->
                            AgentDirectoryCard(
                                agent = agent,
                                onEdit = {
                                    editingAgent = agent
                                    showFormDialog = true
                                },
                                onDelete = { pendingDeleteAgent = agent },
                                onOpenCampaign = { onOpenCampaignForAgent(agent) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        AgentFormDialog(
            initialAgent = editingAgent,
            onDismiss = { showFormDialog = false },
            onConfirm = { savedAgent, isEdit ->
                onSaveAgent(savedAgent, isEdit)
                showFormDialog = false
            }
        )
    }

    pendingDeleteAgent?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAgent = null },
            title = { Text("Retirer ${target.fullName} ?") },
            text = {
                Text("Cet agent ne recevra plus de nouvelles cotisations imposées. Les campagnes déjà créées restent conservées.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAgent(target)
                        pendingDeleteAgent = null
                    }
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAgent = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun AgentDirectoryCard(
    agent: Agent,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenCampaign: () -> Unit,
) {
    val days = BirthdayDateUtils.daysUntil(agent.birthDay.toInt(), agent.birthMonth.toInt())
    val dateLabel = BirthdayDateUtils.formatFrenchDate(agent.birthDay.toInt(), agent.birthMonth.toInt())

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AgentAvatar(
                    fullName = agent.fullName,
                    colorIndex = agent.avatarColorIndex.toInt()
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = agent.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!agent.active) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = "Inactif",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(agent.department)
                            if (agent.role.isNotBlank()) append(" • ${agent.role}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Anniversaire : $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                CountdownBadge(daysUntil = days)
            }

            if (agent.giftIdeas.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = agent.giftIdeas,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenCampaign,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cotisation fête", style = MaterialTheme.typography.labelMedium)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Modifier ${agent.fullName}",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Supprimer ${agent.fullName}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentFormDialog(
    initialAgent: Agent?,
    onDismiss: () -> Unit,
    onConfirm: (Agent, Boolean) -> Unit,
) {
    val isEdit = initialAgent != null
    var fullName by remember(initialAgent) { mutableStateOf(initialAgent?.fullName ?: "") }
    var department by remember(initialAgent) {
        mutableStateOf(initialAgent?.department ?: BirthdayConstants.DEPARTMENT_SUGGESTIONS.first())
    }
    var role by remember(initialAgent) { mutableStateOf(initialAgent?.role ?: "") }
    var birthDayText by remember(initialAgent) {
        mutableStateOf((initialAgent?.birthDay ?: 15L).toString())
    }
    var birthMonth by remember(initialAgent) {
        mutableIntStateOf((initialAgent?.birthMonth ?: 1L).toInt().coerceIn(1, 12))
    }
    var birthYearText by remember(initialAgent) {
        mutableStateOf(initialAgent?.birthYear?.toString() ?: "")
    }
    var giftIdeas by remember(initialAgent) { mutableStateOf(initialAgent?.giftIdeas ?: "") }
    var colorIndex by remember(initialAgent) {
        mutableIntStateOf((initialAgent?.avatarColorIndex ?: 0L).toInt().coerceIn(0, 7))
    }
    var active by remember(initialAgent) { mutableStateOf(initialAgent?.active ?: true) }
    var deptExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEdit) "Modifier l'agent" else "Nouvel agent")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(80) },
                    label = { Text("Nom complet *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agent_name_input")
                )

                ExposedDropdownMenuBox(
                    expanded = deptExpanded,
                    onExpandedChange = { deptExpanded = it }
                ) {
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it.take(60) },
                        label = { Text("Service / Département *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                            .fillMaxWidth()
                            .testTag("agent_dept_input")
                    )
                    ExposedDropdownMenu(
                        expanded = deptExpanded,
                        onDismissRequest = { deptExpanded = false }
                    ) {
                        BirthdayConstants.DEPARTMENT_SUGGESTIONS.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    department = option
                                    deptExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it.take(60) },
                    label = { Text("Poste (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = birthDayText,
                        onValueChange = { input ->
                            birthDayText = input.filter { it.isDigit() }.take(2)
                        },
                        label = { Text("Jour *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.35f)
                            .testTag("agent_day_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = monthExpanded,
                        onExpandedChange = { monthExpanded = it },
                        modifier = Modifier.weight(0.65f)
                    ) {
                        OutlinedTextField(
                            value = BirthdayConstants.FRENCH_MONTHS[birthMonth - 1],
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Mois *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = monthExpanded,
                            onDismissRequest = { monthExpanded = false }
                        ) {
                            BirthdayConstants.FRENCH_MONTHS.forEachIndexed { index, monthLabel ->
                                DropdownMenuItem(
                                    text = { Text(monthLabel) },
                                    onClick = {
                                        birthMonth = index + 1
                                        monthExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = birthYearText,
                    onValueChange = { input -> birthYearText = input.filter { it.isDigit() }.take(4) },
                    label = { Text("Année de naissance (optionnel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = giftIdeas,
                    onValueChange = { giftIdeas = it.take(200) },
                    label = { Text("Idées cadeaux / préférences") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Couleur du badge",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AgentAvatarColors.forEachIndexed { idx, swatch ->
                        val selected = idx == colorIndex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Couleur sélectionnée",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Agent actif", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Inclus automatiquement dans les cotisations",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = fullName.trim()
                    val trimmedDept = department.trim()
                    val dayInt = birthDayText.toIntOrNull()
                    val yearLong = birthYearText.toLongOrNull()

                    when {
                        trimmedName.length < 2 -> validationError = "Le nom doit contenir au moins 2 caractères."
                        trimmedDept.isEmpty() -> validationError = "Veuillez indiquer un service."
                        dayInt == null || dayInt !in 1..31 -> validationError = "Le jour doit être compris entre 1 et 31."
                        birthYearText.isNotBlank() && (yearLong == null || yearLong !in 1920L..2020L) ->
                            validationError = "Année invalide (1920 à 2020)."
                        else -> {
                            val result = (initialAgent ?: Agent()).copy(
                                fullName = trimmedName,
                                department = trimmedDept,
                                role = role.trim(),
                                birthDay = dayInt.toLong(),
                                birthMonth = birthMonth.toLong(),
                                birthYear = yearLong,
                                giftIdeas = giftIdeas.trim(),
                                avatarColorIndex = colorIndex.toLong(),
                                active = active
                            )
                            onConfirm(result, isEdit)
                        }
                    }
                },
                modifier = Modifier.testTag("save_agent_button")
            ) {
                Text(if (isEdit) "Enregistrer" else "Ajouter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
