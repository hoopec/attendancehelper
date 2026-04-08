package com.hoopec.attendancehelper

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AttendanceApp(viewModel: AttendanceViewModel = viewModel()) {
    val appState by viewModel.state.collectAsState()
    AttendanceScreen(
        state = appState,
        onSwitchGroup = viewModel::switchGroup,
        onCreateGroup = viewModel::createGroup,
        onRenameGroup = viewModel::renameSelectedGroup,
        onDeleteCurrentGroup = viewModel::deleteSelectedGroup,
        onAddMember = viewModel::addMember,
        onUpdateMember = viewModel::updateMember,
        onSetMemberStatus = viewModel::setMemberStatus,
        onDeleteMember = viewModel::deleteMember,
        onResetGroupStatus = viewModel::resetCurrentGroupAttendance
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AttendanceScreen(
    state: AppState,
    onSwitchGroup: (Long) -> Unit,
    onCreateGroup: (String) -> Unit,
    onRenameGroup: (String) -> Unit,
    onDeleteCurrentGroup: () -> Unit,
    onAddMember: (String, String) -> Unit,
    onUpdateMember: (Long, String, String, AttendanceStatus) -> Unit,
    onSetMemberStatus: (Long, AttendanceStatus) -> Unit,
    onDeleteMember: (Long) -> Unit,
    onResetGroupStatus: () -> Unit
) {
    val currentGroup = state.selectedGroup
    val stats = remember(currentGroup.members) { calculateStats(currentGroup.members) }
    val listState = rememberLazyListState()
    var selectedStatusFilter by remember(currentGroup.id) { mutableStateOf<AttendanceStatus?>(null) }
    val filteredMembers = remember(currentGroup.members, selectedStatusFilter) {
        if (selectedStatusFilter == null) {
            currentGroup.members
        } else {
            currentGroup.members.filter { it.status == selectedStatusFilter }
        }
    }

    var groupSwitchMenuExpanded by remember { mutableStateOf(false) }
    var groupActionMenuExpanded by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showRenameGroupDialog by remember { mutableStateOf(false) }
    var showDeleteGroupDialog by remember { mutableStateOf(false) }
    var showResetStatusDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "考勤助手",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(onClick = { showResetStatusDialog = true }) {
                    Text("重置状态")
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { groupSwitchMenuExpanded = true },
                            onLongClick = { groupActionMenuExpanded = true }
                        )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "当前小组：${currentGroup.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "单击切换小组，长按管理小组",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                DropdownMenu(
                    expanded = groupSwitchMenuExpanded,
                    onDismissRequest = { groupSwitchMenuExpanded = false }
                ) {
                    state.groups.forEach { group ->
                        val isCurrent = group.id == currentGroup.id
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.name,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = "${group.members.size}人${if (isCurrent) " · 当前" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            },
                            onClick = {
                                onSwitchGroup(group.id)
                                groupSwitchMenuExpanded = false
                            }
                        )
                    }
                }

                DropdownMenu(
                    expanded = groupActionMenuExpanded,
                    onDismissRequest = { groupActionMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("添加成员") },
                        onClick = {
                            showAddMemberDialog = true
                            groupActionMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("新建小组") },
                        onClick = {
                            showCreateGroupDialog = true
                            groupActionMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("重命名小组") },
                        onClick = {
                            showRenameGroupDialog = true
                            groupActionMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("删除小组") },
                        onClick = {
                            showDeleteGroupDialog = true
                            groupActionMenuExpanded = false
                        }
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = selectedStatusFilter == null,
                        onClick = {
                            selectedStatusFilter = null
                        },
                        label = {
                            Text(
                                text = "全部 ${currentGroup.members.size}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = selectedStatusFilter == AttendanceStatus.ABSENT,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == AttendanceStatus.ABSENT) {
                                null
                            } else {
                                AttendanceStatus.ABSENT
                            }
                        },
                        label = {
                            Text(
                                text = "未到 ${stats.absentCount}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = selectedStatusFilter == AttendanceStatus.PRESENT,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == AttendanceStatus.PRESENT) {
                                null
                            } else {
                                AttendanceStatus.PRESENT
                            }
                        },
                        label = {
                            Text(
                                text = "已到 ${stats.presentCount}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = selectedStatusFilter == AttendanceStatus.LEAVE,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == AttendanceStatus.LEAVE) {
                                null
                            } else {
                                AttendanceStatus.LEAVE
                            }
                        },
                        label = {
                            Text(
                                text = "请假 ${stats.leaveCount}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }

            HorizontalDivider()

            if (filteredMembers.isEmpty()) {
                Text(
                    text = if (currentGroup.members.isEmpty()) {
                        "当前小组暂无成员，请先添加成员。"
                    } else {
                        "当前筛选状态下没有成员。"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredMembers, key = { it.id }) { member ->
                        MemberCard(
                            member = member,
                            onToggleStatus = {
                                val toggled = when (member.status) {
                                    AttendanceStatus.ABSENT -> AttendanceStatus.PRESENT
                                    AttendanceStatus.PRESENT -> AttendanceStatus.ABSENT
                                    AttendanceStatus.LEAVE -> AttendanceStatus.LEAVE
                                }
                                onSetMemberStatus(member.id, toggled)
                            },
                            onEdit = { editingMember = member },
                            onDelete = { onDeleteMember(member.id) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        GroupNameDialog(
            title = "新建小组",
            initialValue = "",
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = {
                onCreateGroup(it)
                showCreateGroupDialog = false
            }
        )
    }

    if (showRenameGroupDialog) {
        GroupNameDialog(
            title = "重命名小组",
            initialValue = currentGroup.name,
            onDismiss = { showRenameGroupDialog = false },
            onConfirm = {
                onRenameGroup(it)
                showRenameGroupDialog = false
            }
        )
    }

    if (showDeleteGroupDialog) {
        ConfirmDialog(
            title = "删除小组",
            message = "确认删除当前小组「${currentGroup.name}」吗？",
            onDismiss = { showDeleteGroupDialog = false },
            onConfirm = {
                onDeleteCurrentGroup()
                showDeleteGroupDialog = false
            }
        )
    }

    if (showResetStatusDialog) {
        ConfirmDialog(
            title = "重置状态",
            message = "确认将当前小组所有成员状态重置为未到吗？",
            onDismiss = { showResetStatusDialog = false },
            onConfirm = {
                onResetGroupStatus()
                showResetStatusDialog = false
            }
        )
    }

    if (showAddMemberDialog) {
        MemberEditDialog(
            title = "添加成员",
            initialName = "",
            initialStatus = AttendanceStatus.ABSENT,
            onDismiss = { showAddMemberDialog = false },
            onConfirm = { name, _ ->
                onAddMember(name, "")
                showAddMemberDialog = false
            }
        )
    }

    if (editingMember != null) {
        val member = editingMember ?: return
        MemberEditDialog(
            title = "编辑成员",
            initialName = member.name,
            initialStatus = member.status,
            onDismiss = { editingMember = null },
            onConfirm = { name, status ->
                onUpdateMember(member.id, name, member.note, status)
                editingMember = null
            }
        )
    }
}

@Composable
private fun MemberCard(
    member: Member,
    onToggleStatus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val containerColor = when (member.status) {
        AttendanceStatus.PRESENT -> MaterialTheme.colorScheme.primaryContainer
        AttendanceStatus.LEAVE -> MaterialTheme.colorScheme.tertiaryContainer
        AttendanceStatus.ABSENT -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleStatus() },
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .defaultMinSize(minHeight = 0.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = member.name, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = member.status.displayName(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onEdit) { Text("编辑") }
                TextButton(onClick = onDelete) { Text("删除") }
            }

            if (member.note.isNotBlank()) {
                Text(
                    text = member.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GroupNameDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("小组名称") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text) },
                enabled = text.trim().isNotEmpty()
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun MemberEditDialog(
    title: String,
    initialName: String,
    initialStatus: AttendanceStatus,
    onDismiss: () -> Unit,
    onConfirm: (String, AttendanceStatus) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var status by remember { mutableStateOf(initialStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("姓名") }
                )

                Text(text = "考勤状态")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = status == AttendanceStatus.ABSENT,
                        onClick = { status = AttendanceStatus.ABSENT },
                        label = { Text("未到") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = status == AttendanceStatus.PRESENT,
                        onClick = { status = AttendanceStatus.PRESENT },
                        label = { Text("已到") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = status == AttendanceStatus.LEAVE,
                        onClick = { status = AttendanceStatus.LEAVE },
                        label = { Text("请假") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, status) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("确认") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private data class AttendanceStats(
    val presentCount: Int,
    val leaveCount: Int,
    val absentCount: Int
)

private fun calculateStats(members: List<Member>): AttendanceStats {
    var present = 0
    var leave = 0
    var absent = 0

    members.forEach {
        when (it.status) {
            AttendanceStatus.PRESENT -> present++
            AttendanceStatus.LEAVE -> leave++
            AttendanceStatus.ABSENT -> absent++
        }
    }

    return AttendanceStats(
        presentCount = present,
        leaveCount = leave,
        absentCount = absent
    )
}

private fun AttendanceStatus.displayName(): String = when (this) {
    AttendanceStatus.ABSENT -> "未到"
    AttendanceStatus.PRESENT -> "已到"
    AttendanceStatus.LEAVE -> "请假"
}
