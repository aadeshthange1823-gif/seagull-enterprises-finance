package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SeagullRepository
import com.example.data.friendlyErrorMessage
import com.example.model.Member
import com.example.model.OrgConfig
import com.example.model.StaffDirectoryEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data class NeedsFirstTimeSetup(val email: String, val displayName: String) : SessionState
    data class CanClaimInvite(val invite: StaffDirectoryEntry) : SessionState
    data class PendingAccess(val email: String) : SessionState
    data class Deactivated(val member: Member) : SessionState
    data class Active(val member: Member, val orgConfig: OrgConfig?) : SessionState
    data class Error(val message: String) : SessionState
}

class SessionViewModel(
    private val repository: SeagullRepository,
    private val uid: String,
    private val email: String,
    private val displayName: String
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    init {
        refreshSession()
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun refreshSession() {
        viewModelScope.launch {
            _sessionState.value = SessionState.Loading
            _actionError.value = null
            try {
                val memberRes = repository.fetchCurrentMember(uid)
                val member = memberRes.getOrNull()
                if (member != null) {
                    if (!member.active) {
                        _sessionState.value = SessionState.Deactivated(member)
                    } else {
                        val org = repository.fetchOrgConfig().getOrNull()
                        _sessionState.value = SessionState.Active(member, org)
                    }
                    return@launch
                }

                val orgRes = repository.fetchOrgConfig()
                val org = orgRes.getOrNull()
                if (org == null && orgRes.isSuccess) {
                    _sessionState.value = SessionState.NeedsFirstTimeSetup(
                        email = email,
                        displayName = displayName
                    )
                    return@launch
                }

                if (email.isNotBlank()) {
                    val invite = repository.fetchInviteForEmail(email)
                    if (invite != null && invite.active) {
                        _sessionState.value = SessionState.CanClaimInvite(invite)
                        return@launch
                    }
                }

                if (orgRes.isFailure) {
                    val err = orgRes.exceptionOrNull()!!
                    _sessionState.value = SessionState.Error(
                        friendlyErrorMessage(err, "Unable to verify organization setup.")
                    )
                } else {
                    _sessionState.value = SessionState.PendingAccess(email)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sessionState.value = SessionState.Error(
                    friendlyErrorMessage(e, "Failed to load account session.")
                )
            }
        }
    }

    fun completeFirstTimeSetup(
        ownerFullName: String,
        ownerUsername: String,
        ownerPhone: String,
        orgName: String,
        publicName: String,
        contactPhone: String,
        officeStartHour: Int,
        officeStartMinute: Int
    ) {
        if (ownerFullName.trim().length < 2) {
            _actionError.value = "Please enter Owner / Admin full name."
            return
        }
        if (ownerUsername.trim().length < 2) {
            _actionError.value = "Please enter an admin username."
            return
        }
        viewModelScope.launch {
            _actionBusy.value = true
            _actionError.value = null
            val res = repository.bootstrapOwnerAndOrg(
                ownerFullName = ownerFullName,
                ownerUsername = ownerUsername,
                ownerPhone = ownerPhone,
                orgName = orgName,
                publicName = publicName,
                contactPhone = contactPhone,
                officeStartHour = officeStartHour,
                officeStartMinute = officeStartMinute
            )
            _actionBusy.value = false
            res.onSuccess {
                refreshSession()
            }.onFailure { err ->
                _actionError.value = friendlyErrorMessage(err, "Setup failed. Please try again.")
            }
        }
    }

    fun claimInvite(invite: StaffDirectoryEntry) {
        viewModelScope.launch {
            _actionBusy.value = true
            _actionError.value = null
            val res = repository.claimStaffInvite(invite)
            _actionBusy.value = false
            res.onSuccess {
                refreshSession()
            }.onFailure { err ->
                _actionError.value = friendlyErrorMessage(
                    err,
                    "Could not activate account. Confirm your Google email is verified and matches the invited email."
                )
            }
        }
    }
}
