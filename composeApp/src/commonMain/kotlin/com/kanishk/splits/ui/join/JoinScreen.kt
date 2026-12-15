package com.kanishk.splits.ui.join

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanishk.splits.LocalRepository
import com.kanishk.splits.LocalSyncEngine
import com.kanishk.splits.model.Group
import com.kanishk.splits.model.Member
import com.kanishk.splits.ui.collectAsStateInApp
import com.kanishk.splits.ui.components.Avatar
import com.kanishk.splits.ui.components.EmptyState
import com.kanishk.splits.ui.components.SplitsCard
import com.kanishk.splits.ui.components.SplitsTopBar
import com.kanishk.splits.ui.components.VSpace
import kotlinx.coroutines.launch

/**
 * The whole point of requirement 1: an invite link lands here, the group's participant names
 * are listed, and the visitor taps whichever one is them. No phone number is ever asked for.
 */
@Composable
fun JoinScreen(
    inviteCode: String,
    onJoined: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repository = LocalRepository.current
    val syncEngine = LocalSyncEngine.current
    val scope = rememberCoroutineScope()

    var group by remember { mutableStateOf<Group?>(null) }
    var resolved by remember { mutableStateOf(false) }

    LaunchedEffect(inviteCode) {
        // A code shared by someone else won't be on this device yet, so ask the server.
        group = repository.findGroupByInvite(inviteCode)
            ?: run {
                syncEngine.fetchInvite(inviteCode)
                repository.findGroupByInvite(inviteCode)
            }
        resolved = true
    }

    val found = group
    val detail by remember(found?.id) {
        if (found == null) {
            kotlinx.coroutines.flow.flowOf(null)
        } else {
            repository.observeGroupDetail(found.id)
        }
    }.collectAsStateInApp(null)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { SplitsTopBar("Join group", onBack = onBack) },
    ) { padding ->
        when {
            !resolved -> Box(Modifier.fillMaxSize().padding(padding))

            found == null -> Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    glyph = "🔍",
                    title = "That invite didn't match anything",
                    subtitle = "Code $inviteCode doesn't match any group we could reach. Check the " +
                        "code, or ask the admin to re-share the invite link.",
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            else -> JoinMemberPicker(
                group = found,
                members = detail?.members.orEmpty(),
                myId = detail?.meIn(repository.deviceId)?.id,
                onPick = { memberId ->
                    scope.launch {
                        repository.claimMember(found.id, memberId)
                        onJoined(found.id)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        }
    }
}

/**
 * A scrollable name list. [LazyColumn] is not used here: on Wasm/iOS, lazy lists inside a
 * [Scaffold] can be measured with an unbounded max height and crash Skia.
 */
@Composable
private fun JoinMemberPicker(
    group: Group,
    members: List<Member>,
    myId: String?,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val available = members.filter { !it.isClaimed || it.id == myId }
    val joined = members.count { it.isClaimed }
    val joinedOthers = members.filter { it.isClaimed && it.id != myId }
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text(group.emoji, fontSize = 32.sp)
            }
            VSpace(14.dp)
            Text(
                group.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            VSpace(6.dp)
            Text(
                "$joined of ${members.size} joined",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (available.isEmpty()) {
            EmptyState(
                glyph = "🔒",
                title = "Every name is taken",
                subtitle = "All ${members.size} names in this group are already in use on other " +
                    "devices. Ask the admin to add one for you, or to free yours up if you're " +
                    "switching phones.",
            )
        } else {
            Text(
                if (myId == null) "Pick your name" else "Your name",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
            available.forEach { member ->
                JoinNameCard(member = member, myId = myId, onClick = { onPick(member.id) })
            }
        }

        if (joinedOthers.isNotEmpty()) {
            Text(
                "Already joined",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, start = 4.dp),
            )
            joinedOthers.forEach { member ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(member.name, member.colorIndex, size = 28.dp)
                    Text(
                        member.name,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        Text(
            "A name disappears from the list once someone claims it, and comes back if they " +
                "give it up or leave the group.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun JoinNameCard(
    member: Member,
    myId: String?,
    onClick: () -> Unit,
) {
    SplitsCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                member.name,
                member.colorIndex,
                size = 42.dp,
                ring = member.id == myId,
            )
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    member.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (member.id == myId) "that's you" else "tap to claim",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (member.id == myId) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Icon(
                Icons.Outlined.PersonAddAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}