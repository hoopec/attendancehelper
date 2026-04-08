package com.hoopec.attendancehelper

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "attendance_store")

private val stateJsonKey = stringPreferencesKey("state_json")

enum class AttendanceStatus {
    ABSENT,
    PRESENT,
    LEAVE
}

data class Member(
    val id: Long,
    val name: String,
    val note: String,
    val status: AttendanceStatus = AttendanceStatus.ABSENT
)

data class Group(
    val id: Long,
    val name: String,
    val members: List<Member> = emptyList()
)

data class AppState(
    val groups: List<Group> = listOf(defaultGroup()),
    val selectedGroupId: Long = groups.first().id
) {
    val selectedGroup: Group
        get() = groups.firstOrNull { it.id == selectedGroupId } ?: groups.first()
}

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedState = loadState()
            _state.value = normalize(loadedState)
        }
    }

    fun switchGroup(groupId: Long) {
        updateState { current ->
            current.copy(selectedGroupId = groupId)
        }
    }

    fun createGroup(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        updateState { current ->
            val newGroup = Group(id = newId(), name = trimmed)
            current.copy(
                groups = current.groups + newGroup,
                selectedGroupId = newGroup.id
            )
        }
    }

    fun renameSelectedGroup(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        updateState { current ->
            current.copy(
                groups = current.groups.map {
                    if (it.id == current.selectedGroupId) it.copy(name = trimmed) else it
                }
            )
        }
    }

    fun deleteSelectedGroup() {
        updateState { current ->
            val remaining = current.groups.filterNot { it.id == current.selectedGroupId }
            if (remaining.isEmpty()) {
                val fallback = defaultGroup()
                AppState(groups = listOf(fallback), selectedGroupId = fallback.id)
            } else {
                current.copy(
                    groups = remaining,
                    selectedGroupId = remaining.first().id
                )
            }
        }
    }

    fun addMember(name: String, note: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        updateState { current ->
            val member = Member(
                id = newId(),
                name = trimmedName,
                note = note.trim()
            )
            current.copy(
                groups = current.groups.map {
                    if (it.id == current.selectedGroupId) {
                        it.copy(members = it.members + member)
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun updateMember(memberId: Long, name: String, note: String, status: AttendanceStatus) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        updateState { current ->
            current.copy(
                groups = current.groups.map {
                    if (it.id == current.selectedGroupId) {
                        it.copy(
                            members = it.members.map { member ->
                                if (member.id == memberId) {
                                    member.copy(name = trimmedName, note = note.trim(), status = status)
                                } else {
                                    member
                                }
                            }
                        )
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun setMemberStatus(memberId: Long, status: AttendanceStatus) {
        updateState { current ->
            current.copy(
                groups = current.groups.map {
                    if (it.id == current.selectedGroupId) {
                        it.copy(
                            members = it.members.map { member ->
                                if (member.id == memberId) member.copy(status = status) else member
                            }
                        )
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun quickMarkPresent(memberId: Long) {
        updateState { current ->
            current.copy(
                groups = current.groups.map {
                    if (it.id == current.selectedGroupId) {
                        it.copy(
                            members = it.members.map { member ->
                                if (member.id == memberId && member.status == AttendanceStatus.ABSENT) {
                                    member.copy(status = AttendanceStatus.PRESENT)
                                } else {
                                    member
                                }
                            }
                        )
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun deleteMember(memberId: Long) {
        updateState { current ->
            current.copy(
                groups = current.groups.map {
                    if (it.id == current.selectedGroupId) {
                        it.copy(members = it.members.filterNot { member -> member.id == memberId })
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun resetCurrentGroupAttendance() {
        updateState { current ->
            current.copy(
                groups = current.groups.map {
                    if (it.id == current.selectedGroupId) {
                        it.copy(
                            members = it.members.map { member ->
                                member.copy(status = AttendanceStatus.ABSENT)
                            }
                        )
                    } else {
                        it
                    }
                }
            )
        }
    }

    private fun updateState(transform: (AppState) -> AppState) {
        val newState = normalize(transform(_state.value))
        _state.value = newState
        viewModelScope.launch {
            saveState(newState)
        }
    }

    private fun normalize(state: AppState): AppState {
        val groups = if (state.groups.isEmpty()) listOf(defaultGroup()) else state.groups
        val selectedId = if (groups.any { it.id == state.selectedGroupId }) {
            state.selectedGroupId
        } else {
            groups.first().id
        }
        return state.copy(groups = groups, selectedGroupId = selectedId)
    }

    private suspend fun loadState(): AppState {
        val json = getApplication<Application>().dataStore.data.first()[stateJsonKey]
        return if (json.isNullOrBlank()) {
            AppState()
        } else {
            runCatching { decodeState(json) }.getOrDefault(AppState())
        }
    }

    private suspend fun saveState(state: AppState) {
        val encoded = encodeState(state)
        getApplication<Application>().dataStore.edit { prefs ->
            prefs[stateJsonKey] = encoded
        }
    }

    private fun encodeState(state: AppState): String {
        val root = JSONObject()
        root.put("selectedGroupId", state.selectedGroupId)

        val groupsArray = JSONArray()
        state.groups.forEach { group ->
            val groupObj = JSONObject()
            groupObj.put("id", group.id)
            groupObj.put("name", group.name)

            val membersArray = JSONArray()
            group.members.forEach { member ->
                val memberObj = JSONObject()
                memberObj.put("id", member.id)
                memberObj.put("name", member.name)
                memberObj.put("note", member.note)
                memberObj.put("status", member.status.name)
                membersArray.put(memberObj)
            }

            groupObj.put("members", membersArray)
            groupsArray.put(groupObj)
        }

        root.put("groups", groupsArray)
        return root.toString()
    }

    private fun decodeState(json: String): AppState {
        val root = JSONObject(json)
        val groupsJson = root.optJSONArray("groups") ?: JSONArray()
        val groups = buildList {
            for (index in 0 until groupsJson.length()) {
                val groupObj = groupsJson.getJSONObject(index)
                val membersJson = groupObj.optJSONArray("members") ?: JSONArray()

                val members = buildList {
                    for (memberIndex in 0 until membersJson.length()) {
                        val memberObj = membersJson.getJSONObject(memberIndex)
                        val parsedStatus = runCatching {
                            AttendanceStatus.valueOf(memberObj.optString("status", AttendanceStatus.ABSENT.name))
                        }.getOrDefault(AttendanceStatus.ABSENT)

                        add(
                            Member(
                                id = memberObj.optLong("id", newId()),
                                name = memberObj.optString("name", ""),
                                note = memberObj.optString("note", ""),
                                status = parsedStatus
                            )
                        )
                    }
                }.filter { it.name.isNotBlank() }

                add(
                    Group(
                        id = groupObj.optLong("id", newId()),
                        name = groupObj.optString("name", "未命名小组"),
                        members = members
                    )
                )
            }
        }

        return AppState(
            groups = groups,
            selectedGroupId = root.optLong("selectedGroupId", groups.firstOrNull()?.id ?: defaultGroup().id)
        )
    }
}

private fun defaultGroup(): Group = Group(
    id = newId(),
    name = "默认小组"
)

private fun newId(): Long = System.currentTimeMillis() + (System.nanoTime() % 10_000)
