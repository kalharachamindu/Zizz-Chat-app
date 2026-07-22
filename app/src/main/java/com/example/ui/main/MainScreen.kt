package com.example.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.ui.navigation.WindowWidthClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.Chat
import com.example.model.User
import com.example.ui.theme.ContainerBlueLight
import com.example.ui.theme.ContainerPurpleLight
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.UnreadBadge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenChat: (String) -> Unit,
    onLogout: () -> Unit,
    windowWidthClass: WindowWidthClass = WindowWidthClass.COMPACT
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val userChats by viewModel.userChats.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val chatQuery by viewModel.chatSearchQuery.collectAsState()
    val contactQuery by viewModel.contactSearchQuery.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showAddFriendByEmailDialog by remember { mutableStateOf(false) }

    val isWideScreen = windowWidthClass != WindowWidthClass.COMPACT

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        if (isWideScreen) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                header = {
                    Box(
                        modifier = Modifier
                            .padding(16.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PurplePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Z", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                }
            ) {
                NavigationRailItem(
                    selected = selectedTab == MainTab.CHATS,
                    onClick = { viewModel.setTab(MainTab.CHATS) },
                    icon = {
                        val totalUnread = userChats.sumOf { it.getUnreadForUser(viewModel.currentUserId ?: "") }
                        if (totalUnread > 0) {
                            BadgedBox(badge = { Badge { Text("$totalUnread") } }) {
                                Icon(Icons.Default.Message, contentDescription = "Chats")
                            }
                        } else {
                            Icon(Icons.Default.Message, contentDescription = "Chats")
                        }
                    },
                    label = { Text("Chats") }
                )
                NavigationRailItem(
                    selected = selectedTab == MainTab.CONTACTS,
                    onClick = { viewModel.setTab(MainTab.CONTACTS) },
                    icon = { Icon(Icons.Default.People, contentDescription = "Contacts") },
                    label = { Text("Contacts") }
                )
                NavigationRailItem(
                    selected = selectedTab == MainTab.PROFILE,
                    onClick = { viewModel.setTab(MainTab.PROFILE) },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile") }
                )
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (selectedTab) {
                                    MainTab.CHATS -> "Zizz Messages"
                                    MainTab.CONTACTS -> "Contacts & Groups"
                                    MainTab.PROFILE -> "My Profile"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                            if (currentUser != null) {
                                Text(
                                    text = currentUser?.displayName?.ifBlank { currentUser?.email } ?: "",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleDarkMode() }) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Dark/Light Mode"
                            )
                        }
                        IconButton(onClick = { showLogoutDialog = true }) {
                            Icon(Icons.Default.Logout, contentDescription = "Log Out")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        val totalUnread = userChats.sumOf { it.getUnreadForUser(viewModel.currentUserId ?: "") }
                        NavigationBarItem(
                            selected = selectedTab == MainTab.CHATS,
                            onClick = { viewModel.setTab(MainTab.CHATS) },
                            icon = {
                                if (totalUnread > 0) {
                                    BadgedBox(badge = { Badge { Text("$totalUnread") } }) {
                                        Icon(Icons.Default.Message, contentDescription = "Chats")
                                    }
                                } else {
                                    Icon(Icons.Default.Message, contentDescription = "Chats")
                                }
                            },
                            label = { Text("Chats") },
                            modifier = Modifier.testTag("nav_chats_tab")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.CONTACTS,
                            onClick = { viewModel.setTab(MainTab.CONTACTS) },
                            icon = { Icon(Icons.Default.People, contentDescription = "Contacts") },
                            label = { Text("Contacts") },
                            modifier = Modifier.testTag("nav_contacts_tab")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.PROFILE,
                            onClick = { viewModel.setTab(MainTab.PROFILE) },
                            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                            label = { Text("Profile") },
                            modifier = Modifier.testTag("nav_profile_tab")
                        )
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == MainTab.CHATS) {
                    FloatingActionButton(
                        onClick = { viewModel.setTab(MainTab.CONTACTS) },
                        containerColor = PurplePrimary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("new_chat_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New Chat")
                    }
                } else if (selectedTab == MainTab.CONTACTS) {
                    FloatingActionButton(
                        onClick = { showCreateGroupDialog = true },
                        containerColor = PurplePrimary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("create_group_fab")
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = "Create Group")
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (selectedTab) {
                    MainTab.CHATS -> ChatsTabView(
                        chats = userChats,
                        query = chatQuery,
                        currentUserId = viewModel.currentUserId ?: "",
                        allUsers = allUsers,
                        onQueryChange = { viewModel.setChatSearchQuery(it) },
                        onChatClick = { onOpenChat(it.chatId) }
                    )
                    MainTab.CONTACTS -> ContactsTabView(
                        users = allUsers,
                        query = contactQuery,
                        onQueryChange = { viewModel.setContactSearchQuery(it) },
                        onStartChat = { user ->
                            viewModel.startPrivateChat(user) { chatId ->
                                onOpenChat(chatId)
                            }
                        },
                        onAddFriendClick = { showAddFriendByEmailDialog = true }
                    )
                    MainTab.PROFILE -> ProfileTabView(
                        user = currentUser,
                        onUpdateProfile = { name, bio, photo ->
                            viewModel.updateProfile(name, bio, photo)
                        },
                        onLogoutClick = { showLogoutDialog = true }
                    )
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out from Zizz?") },
            text = { Text("Are you sure you want to log out of your session?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Log Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            allUsers = allUsers,
            onDismiss = { showCreateGroupDialog = false },
            onCreateGroup = { name, memberIds ->
                showCreateGroupDialog = false
                viewModel.createGroupChat(name, memberIds) { chatId ->
                    onOpenChat(chatId)
                }
            }
        )
    }

    if (showAddFriendByEmailDialog) {
        AddFriendByEmailDialog(
            onDismiss = { showAddFriendByEmailDialog = false },
            onAddFriend = { email ->
                showAddFriendByEmailDialog = false
                viewModel.addFriendByEmail(email) { foundUser ->
                    viewModel.startPrivateChat(foundUser) { chatId ->
                        onOpenChat(chatId)
                    }
                }
            }
        )
    }
}

@Composable
fun ChatsTabView(
    chats: List<Chat>,
    query: String,
    currentUserId: String,
    allUsers: List<User>,
    onQueryChange: (String) -> Unit,
    onChatClick: (Chat) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search conversations...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("chat_search_input"),
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (chats.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Message,
                        contentDescription = "No chats",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (query.isBlank()) "No conversations yet.\nTap + to start a chat!" else "No chats matching '$query'",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(chats, key = { it.chatId }) { chat ->
                    ChatItemRow(
                        chat = chat,
                        currentUserId = currentUserId,
                        allUsers = allUsers,
                        onClick = { onChatClick(chat) }
                    )
                }
            }
        }
    }
}

@Composable
fun ChatItemRow(
    chat: Chat,
    currentUserId: String,
    allUsers: List<User>,
    onClick: () -> Unit
) {
    val unreadCount = chat.getUnreadForUser(currentUserId)
    val otherUserId = chat.getOtherUserId(currentUserId)
    val otherUser = allUsers.firstOrNull { it.uid == otherUserId }

    val displayName = if (chat.isGroup) chat.groupName else (otherUser?.displayName?.ifBlank { otherUser.email } ?: "Chat User")
    val photoUrl = if (chat.isGroup) chat.groupPhoto else (otherUser?.photoUrl ?: "")
    val isOnline = !chat.isGroup && otherUser?.isOnline == true

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("chat_row_${chat.chatId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                if (photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = "Avatar",
                        modifier = Modifier.size(52.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ContainerBlueLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.take(2).uppercase(),
                            color = Color(0xFF041E49),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }

                if (isOnline) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(OnlineGreen)
                            .align(Alignment.BottomEnd)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    val timeFormatted = formatTimestamp(chat.lastMessageTimestamp)
                    Text(
                        text = timeFormatted,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chat.lastMessage,
                        fontSize = 14.sp,
                        color = if (unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clip(CircleShape)
                                .background(UnreadBadge)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$unreadCount",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactsTabView(
    users: List<User>,
    query: String,
    onQueryChange: (String) -> Unit,
    onStartChat: (User) -> Unit,
    onAddFriendClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search users...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("contact_search_input"),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onAddFriendClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                modifier = Modifier.testTag("add_friend_by_email_button")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (users.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (query.isBlank()) "No other registered users found." else "No users matching '$query'",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(users, key = { it.uid }) { user ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartChat(user) }
                            .testTag("user_row_${user.uid}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                if (user.photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = user.photoUrl,
                                        contentDescription = "Avatar",
                                        modifier = Modifier.size(48.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(ContainerPurpleLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = user.getInitials(),
                                            color = PurplePrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (user.isOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(OnlineGreen)
                                            .align(Alignment.BottomEnd)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName.ifBlank { user.email.substringBefore("@") },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = user.status,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { onStartChat(user) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary, contentColor = Color.White)
                            ) {
                                Text("Message", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileTabView(
    user: User?,
    onUpdateProfile: (displayName: String, status: String, photoUrl: String) -> Unit,
    onLogoutClick: () -> Unit
) {
    var displayName by remember(user) { mutableStateOf(user?.displayName ?: "") }
    var statusText by remember(user) { mutableStateOf(user?.status ?: "") }
    var photoUrl by remember(user) { mutableStateOf(user?.photoUrl ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(PurplePrimary),
            contentAlignment = Alignment.Center
        ) {
            if (photoUrl.isNotBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Profile Photo",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = user?.getInitials() ?: "Z",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = user?.email ?: "Not logged in",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = statusText,
            onValueChange = { statusText = it },
            label = { Text("Status / Bio") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_status_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = photoUrl,
            onValueChange = { photoUrl = it },
            label = { Text("Profile Picture URL (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_photo_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onUpdateProfile(displayName, statusText, photoUrl) },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary, contentColor = Color.White)
        ) {
            Icon(Icons.Default.Check, contentDescription = "Save")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Profile Changes", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onLogoutClick,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Default.Logout, contentDescription = "Log Out")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out")
        }
    }
}

@Composable
fun CreateGroupDialog(
    allUsers: List<User>,
    onDismiss: () -> Unit,
    onCreateGroup: (groupName: String, selectedUserIds: List<String>) -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    val selectedUserIds = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Group Chat") },
        text = {
            Column(modifier = Modifier.height(300.dp)) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Select Members:", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                LazyColumn {
                    items(allUsers, key = { it.uid }) { user ->
                        val isSelected = selectedUserIds.contains(user.uid)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSelected) selectedUserIds.remove(user.uid) else selectedUserIds.add(user.uid)
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = {
                                    if (it) selectedUserIds.add(user.uid) else selectedUserIds.remove(user.uid)
                                }
                            )
                            Text(user.displayName.ifBlank { user.email })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateGroup(groupName, selectedUserIds.toList()) },
                enabled = groupName.isNotBlank() && selectedUserIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddFriendByEmailDialog(
    onDismiss: () -> Unit,
    onAddFriend: (email: String) -> Unit
) {
    var email by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Friend by Email") },
        text = {
            Column {
                Text(
                    text = "Enter your friend's registered email address to find them and start chatting.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Friend's Email Address") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_friend_email_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddFriend(email) },
                enabled = email.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) {
                Text("Find & Chat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun formatTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val date = Date(timestamp)

    return when {
        diff < 24 * 3600 * 1000 -> SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)
        diff < 48 * 3600 * 1000 -> "Yesterday"
        else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(date)
    }
}
