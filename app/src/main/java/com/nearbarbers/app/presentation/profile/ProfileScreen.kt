package com.nearbarbers.app.presentation.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.core.components.BarberCareOptionsEditor
import com.nearbarbers.app.domain.auth.UserRole
import com.nearbarbers.app.domain.booking.Service
import com.nearbarbers.app.domain.language.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val currentBarber = uiState.currentBarber

    var showAddServiceDialog by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showEditImageDialog by remember { mutableStateOf(false) }
    var isEditingCover by remember { mutableStateOf(false) }
    var newImageUrl by remember { mutableStateOf("") }

    val sheetState = rememberModalBottomSheetState()
    val snackbarHostState = remember { SnackbarHostState() }

    // ✅ Image Picker Launchers
    val profileImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.onProfileImageSelected(it) }
    }

    val coverImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.onCoverImageSelected(it) }
    }

    val galleryImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.onGalleryImageSelected(it) }
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            showEditProfileSheet = false
            snackbarHostState.showSnackbar("Profile updated successfully")
            viewModel.resetSaveSuccess()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            NearBarbersTopBar(
                title = "Edit Profile",
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = Color(0xFF121212)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!uiState.profileReady) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator()
                        } else {
                            Text(
                                if (uiState.publicProfileMissing) {
                                    if (uiState.currentLanguage == AppLanguage.SPANISH) "Crea tu perfil público desde el panel antes de editarlo."
                                    else "Create your public profile from the dashboard before editing it."
                                } else errorMessage ?: "Could not load your profile.",
                                color = Color.White
                            )
                            Button(onClick = if (uiState.publicProfileMissing) onNavigateToDashboard else viewModel::loadProfileData) {
                                Text(
                                    if (uiState.publicProfileMissing) {
                                        if (uiState.currentLanguage == AppLanguage.SPANISH) "Abrir panel" else "Open dashboard"
                                    } else if (uiState.currentLanguage == AppLanguage.SPANISH) "Reintentar" else "Retry"
                                )
                            }
                        }
                    }
                } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isLoading || uiState.isSaving) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF4CAF50),
                            trackColor = Color(0xFF1E1E1E)
                        )
                    }

                    // COVER PHOTO SECTION
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color(0xFF1E1E1E))
                    ) {
                        val coverUrl = uiState.editedCoverImage ?: currentBarber?.coverImageUrl
                        if (coverUrl != null) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = "Cover Photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .size(36.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                .clickable { 
                                    isEditingCover = true
                                    newImageUrl = coverUrl ?: ""
                                    showEditImageDialog = true 
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Edit Cover",
                                modifier = Modifier.size(20.dp),
                                tint = Color.White
                            )
                        }
                    }

                    // PROFILE IMAGE SECTION
                    Box(
                        modifier = Modifier
                            .offset(y = (-60).dp)
                            .size(130.dp)
                            .background(Color(0xFF121212), CircleShape)
                            .padding(5.dp) 
                            .border(3.dp, Color(0xFF121212), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val profileUrl = uiState.editedProfileImage ?: currentBarber?.profileImageUrl
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color(0xFF2A2A2A)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profileUrl != null) {
                                AsyncImage(
                                    model = profileUrl,
                                    contentDescription = "Profile Picture",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = Color.Gray
                                )
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(36.dp)
                                .background(Color(0xFF4CAF50), CircleShape)
                                .border(2.dp, Color(0xFF121212), CircleShape)
                                .clickable { 
                                    isEditingCover = false
                                    newImageUrl = profileUrl ?: ""
                                    showEditImageDialog = true 
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Change Photo",
                                modifier = Modifier.size(18.dp),
                                tint = Color.White
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .offset(y = (-40).dp)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = currentBarber?.name ?: "User",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        if (uiState.userRole == UserRole.BARBER) {
                            Text(
                                text = currentBarber?.specialty ?: "Professional Barber",
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray)
                            )
                            Text(
                                text = if (uiState.currentLanguage == AppLanguage.SPANISH)
                                    "Los cambios guardados aparecen en tu perfil público."
                                else "Saved changes appear on your public profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.LightGray
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))

                        if (errorMessage != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE74C3C).copy(alpha = 0.1f)),
                                border = BorderStroke(1.dp, Color(0xFFE74C3C))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFE74C3C))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(text = errorMessage ?: "Unknown error", color = Color(0xFFE74C3C), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        // INFO CARDS
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Personal Information",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { 
                                        viewModel.startEditing()
                                        showEditProfileSheet = true 
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit",
                                            tint = Color(0xFF4CAF50)
                                        )
                                    }
                                }

                                ProfileField(
                                    label = "User Nickname",
                                    value = currentBarber?.name ?: "User",
                                    icon = Icons.Default.Badge
                                )

                                ProfileField(
                                    label = "Email Address",
                                    value = currentBarber?.email ?: "email@example.com",
                                    icon = Icons.Default.Email
                                )

                                if (uiState.userRole == UserRole.BARBER && currentBarber?.bio?.isNotEmpty() == true) {
                                    ProfileField(
                                        label = "Bio",
                                        value = currentBarber.bio,
                                        icon = Icons.Default.Info
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        if (uiState.userRole == UserRole.BARBER) {
                            BarberCareOptionsEditor(
                                selected = uiState.editedCareOptions,
                                isSpanish = uiState.currentLanguage == AppLanguage.SPANISH,
                                enabled = !uiState.isSaving,
                                onOptionChange = viewModel::onCareOptionChange
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            // SERVICES SECTION
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Services & Prices",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = { showAddServiceDialog = true }) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add Service",
                                                tint = Color(0xFF4CAF50)
                                            )
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    if (uiState.services.isEmpty()) {
                                        Text(
                                            text = "No services added yet. Click + to add your haircut services and prices.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    } else {
                                        uiState.services.forEachIndexed { index, service ->
                                            ServiceEditItem(
                                                service = service,
                                                onUpdate = { updated -> viewModel.updateService(index, updated) },
                                                onRemove = { viewModel.removeService(index) }
                                            )
                                            if (index < uiState.services.size - 1) {
                                                HorizontalDivider(color = Color(0xFF333333), modifier = Modifier.padding(vertical = 4.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // PORTFOLIO SECTION
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Portfolio Gallery",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = { 
                                            galleryImagePicker.launch("image/*")
                                        }) {
                                            Icon(
                                                imageVector = Icons.Default.AddPhotoAlternate,
                                                contentDescription = "Add Photo",
                                                tint = Color(0xFF4CAF50)
                                            )
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    val galleryUrls = uiState.editedGalleryUrls
                                    if (galleryUrls.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(galleryUrls) { url ->
                                                AsyncImage(
                                                    model = url,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(80.dp)
                                                        .clip(RoundedCornerShape(8.dp)),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Add photos of your best work to attract more clients.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        // SAVE BUTTON
                        Button(
                            onClick = { viewModel.saveChanges() },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            shape = MaterialTheme.shapes.medium,
                            enabled = !uiState.isSaving && !uiState.isUploading && uiState.profileReady
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            } else {
                                Text("Save All Changes", fontWeight = FontWeight.Bold)
                            }
                        }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE74C3C)),
                            border = BorderStroke(1.dp, Color(0xFFE74C3C)),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Log Out", fontWeight = FontWeight.Bold)
                        }
                        
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }

                // ✅ UPLOADING OVERLAY
                if (uiState.isUploading) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = Color(0xFF4CAF50))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Uploading Image...", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showEditProfileSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEditProfileSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1E1E1E),
            dragHandle = { BottomSheetDefaults.DragHandle(color = Color.Gray) }
        ) {
            EditProfileContent(
                name = uiState.editedName,
                bio = uiState.editedBio,
                userRole = uiState.userRole,
                email = currentBarber?.email ?: "",
                onNameChange = viewModel::onNameChange,
                onBioChange = viewModel::onBioChange,
                onSave = viewModel::saveChanges,
                isSaving = uiState.isSaving,
                errorMessage = errorMessage,
                onCancel = { showEditProfileSheet = false }
            )
        }
    }

    if (showEditImageDialog) {
        AlertDialog(
            onDismissRequest = { showEditImageDialog = false },
            title = { Text(if (isEditingCover) "Update Cover Photo" else "Update Profile Photo", color = Color.White) },
            text = {
                Column {
                    Text("Choose how you want to update the photo", color = Color.Gray, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Device Upload Button
                    Button(
                        onClick = { 
                            showEditImageDialog = false
                            if (isEditingCover) coverImagePicker.launch("image/*")
                            else profileImagePicker.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload from Device")
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF333333))
                        Text(" OR ", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp))
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF333333))
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = newImageUrl,
                        onValueChange = { newImageUrl = it },
                        label = { Text("Image URL") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF4CAF50)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEditingCover) viewModel.onCoverImageChange(newImageUrl)
                        else viewModel.onProfileImageChange(newImageUrl)
                        showEditImageDialog = false
                    },
                    enabled = newImageUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("Update URL")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditImageDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = Color(0xFF1E1E1E)
        )
    }

    if (showAddServiceDialog) {
        AddServiceDialog(
            onDismiss = { showAddServiceDialog = false },
            onConfirm = { service ->
                viewModel.addService(service)
                showAddServiceDialog = false
            }
        )
    }
}

@Composable
fun EditProfileContent(
    name: String,
    bio: String,
    userRole: UserRole?,
    email: String,
    onNameChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onSave: () -> Unit,
    isSaving: Boolean,
    errorMessage: String?,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Edit Profile", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = email,
            onValueChange = {},
            label = { Text("Email Address") },
            modifier = Modifier.fillMaxWidth(),
            enabled = false,
            readOnly = true,
            colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Color.Gray, disabledBorderColor = Color.DarkGray, disabledLabelColor = Color.Gray),
            trailingIcon = { Icon(Icons.Default.Lock, contentDescription = "Locked", tint = Color.Gray) }
        )
        
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("User Nickname") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4CAF50), unfocusedBorderColor = Color.Gray)
        )

        if (userRole == UserRole.BARBER) {
            OutlinedTextField(
                value = bio,
                onValueChange = onBioChange,
                label = { Text("Bio") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4CAF50), unfocusedBorderColor = Color.Gray)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (errorMessage != null) Text(errorMessage, color = MaterialTheme.colorScheme.error)
        Button(onClick = onSave, enabled = !isSaving, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) {
            if (isSaving) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
            else Text("Update Information", fontWeight = FontWeight.Bold)
        }
        
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel", color = Color.Gray)
        }
    }
}

@Composable
fun ProfileField(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = Color.Gray)
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = value, style = MaterialTheme.typography.bodyLarge, color = Color.White)
        }
        HorizontalDivider(color = Color(0xFF333333), thickness = 0.5.dp)
    }
}

@Composable
fun ServiceEditItem(
    service: Service,
    onUpdate: (Service) -> Unit,
    onRemove: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxWidth().clickable { showEditDialog = true }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(40.dp).background(Color(0xFF2A2A2A), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.ContentCut, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = service.name, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(text = "$${service.price}", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFE74C3C).copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
        }
    }

    if (showEditDialog) {
        AddServiceDialog(initialService = service, isEditing = true, onDismiss = { showEditDialog = false }, onConfirm = { updated -> onUpdate(updated); showEditDialog = false })
    }
}

@Composable
fun AddServiceDialog(
    initialService: Service? = null,
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Service) -> Unit
) {
    val commonServices = listOf("Haircut" to 30, "Beard Trim" to 20, "Skin Fade" to 45, "Hot Towel Shave" to 30, "Haircut + Beard" to 50, "Buzz Cut" to 20, "Kids Haircut" to 25, "Shape Up" to 15, "Hair Wash" to 10, "Face Massage" to 15)
    var name by remember { mutableStateOf(initialService?.name ?: "") }
    var price by remember { mutableStateOf(initialService?.price?.toString() ?: "") }
    var duration by remember { mutableIntStateOf(initialService?.durationMinutes ?: 30) }
    var expanded by remember { mutableStateOf(false) }
    val parsedPrice = price.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Service" else "Add New Service", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Service Type", color = Color.Gray, style = MaterialTheme.typography.labelMedium)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, placeholder = { Text("Select or type service", color = Color.Gray) }, modifier = Modifier.fillMaxWidth(), trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF4CAF50)) } }, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4CAF50), unfocusedBorderColor = Color.Gray))
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(Color(0xFF2A2A2A)).fillMaxWidth(0.7f)) {
                            commonServices.forEach { (serviceName, serviceDuration) ->
                                DropdownMenuItem(text = { Text(serviceName, color = Color.White) }, onClick = { name = serviceName; duration = serviceDuration; expanded = false })
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Price ($)", color = Color.Gray, style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(value = price, onValueChange = { price = it }, placeholder = { Text("e.g. 25.00", color = Color.Gray) }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), prefix = { Text("$ ", color = Color.Gray) }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4CAF50), unfocusedBorderColor = Color.Gray))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsedPrice != null) onConfirm(Service(name = name.trim(), price = parsedPrice, durationMinutes = duration, imageUrl = initialService?.imageUrl)) },
                enabled = name.isNotBlank() && name.trim().length <= 80 && parsedPrice != null && parsedPrice.isFinite() && parsedPrice in 0.0..100000.0,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isEditing) "Save Service" else "Add Service", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) { Text("Cancel", color = Color.Gray) } },
        containerColor = Color(0xFF1E1E1E),
        shape = RoundedCornerShape(24.dp)
    )
}
