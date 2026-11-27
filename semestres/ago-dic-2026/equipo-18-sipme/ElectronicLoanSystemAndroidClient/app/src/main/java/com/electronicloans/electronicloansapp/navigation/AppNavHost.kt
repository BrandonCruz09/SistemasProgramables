package com.electronicloans.electronicloansapp.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.electronicloans.electronicloansapp.data.repository.AppContainer
import com.electronicloans.electronicloansapp.domain.model.AppModule
import com.electronicloans.electronicloansapp.domain.model.AppNavigationConfig
import com.electronicloans.electronicloansapp.presentation.buckets.BucketsScreen
import com.electronicloans.electronicloansapp.presentation.buckets.BucketsViewModel
import com.electronicloans.electronicloansapp.presentation.common.SpeNavigationDrawerContent
import com.electronicloans.electronicloansapp.presentation.common.SpeTopBar
import com.electronicloans.electronicloansapp.presentation.dashboard.DashboardScreen
import com.electronicloans.electronicloansapp.presentation.dashboard.DashboardViewModel
import com.electronicloans.electronicloansapp.presentation.espnfc.EspNfcScreen
import com.electronicloans.electronicloansapp.presentation.espnfc.EspNfcViewModel
import com.electronicloans.electronicloansapp.presentation.groups.GroupsScreen
import com.electronicloans.electronicloansapp.presentation.groups.GroupsViewModel
import com.electronicloans.electronicloansapp.presentation.loans.LoansScreen
import com.electronicloans.electronicloansapp.presentation.loans.LoansViewModel
import com.electronicloans.electronicloansapp.presentation.login.LoginScreen
import com.electronicloans.electronicloansapp.presentation.login.LoginViewModel
import com.electronicloans.electronicloansapp.presentation.materials.MaterialsScreen
import com.electronicloans.electronicloansapp.presentation.materials.MaterialsViewModel
import com.electronicloans.electronicloansapp.presentation.students.StudentsScreen
import com.electronicloans.electronicloansapp.presentation.students.StudentsViewModel
import com.electronicloans.electronicloansapp.ui.theme.SpeTheme
import kotlinx.coroutines.launch

/**
 * Mantiene un [ViewModelStore] ligado a la sesión activa para sobrevivir rotaciones
 * y limpiar automáticamente los ViewModels de los módulos al cerrar sesión o cambiar de usuario.
 */
class SessionViewModelHolder : ViewModel() {
    private var activeSessionKey: String? = null
    private val sessionStore = ViewModelStore()

    fun storeForSession(sessionKey: String): ViewModelStore {
        if (activeSessionKey != sessionKey) {
            sessionStore.clear()
            activeSessionKey = sessionKey
        }
        return sessionStore
    }

    fun clearSessionStore() {
        if (activeSessionKey != null) {
            sessionStore.clear()
            activeSessionKey = null
        }
    }

    override fun onCleared() {
        sessionStore.clear()
    }
}

private inline fun <reified T : ViewModel> getViewModel(
    store: ViewModelStore,
    factory: ViewModelProvider.Factory
): T = ViewModelProvider(store, factory)[T::class.java]

@Composable
fun AppNavHost(
    container: AppContainer,
    owner: ViewModelStoreOwner,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val session by container.authRepository.session.collectAsState()
    val sessionHolder = remember(owner) {
        ViewModelProvider(owner)[SessionViewModelHolder::class.java]
    }
    var activeModuleName by rememberSaveable { mutableStateOf(AppModule.HOME.name) }
    var isEspNfcActive by rememberSaveable { mutableStateOf(false) }
    val activeModule = remember(activeModuleName) {
        AppModule.entries.find { it.name == activeModuleName } ?: AppModule.HOME
    }

    if (session == null) {
        val loginViewModel = remember(owner, container) {
            ViewModelProvider(owner, container.viewModelFactory)[LoginViewModel::class.java]
        }
        val loginState by loginViewModel.uiState.collectAsState()
        LaunchedEffect(Unit) {
            sessionHolder.clearSessionStore()
            activeModuleName = AppModule.HOME.name
            isEspNfcActive = false
        }
        LoginScreen(
            state = loginState,
            onEmailChange = loginViewModel::onEmailChange,
            onPasswordChange = loginViewModel::onPasswordChange,
            onLogin = loginViewModel::login,
            onRetrySession = loginViewModel::verifySavedSession,
            onDismissError = loginViewModel::dismissError
        )
        return
    }

    val currentSession = session!!
    val sessionStore = remember(currentSession.user.id, currentSession.role) {
        sessionHolder.storeForSession("${currentSession.user.id}:${currentSession.role}")
    }
    val isAdmin = currentSession.role == "Admin"
    val allowedModules = remember(currentSession.role) {
        AppNavigationConfig.allowedModules(currentSession.role)
    }

    LaunchedEffect(allowedModules, activeModule, isAdmin) {
        if (activeModule !in allowedModules) {
            activeModuleName = AppModule.HOME.name
        }
        if (isAdmin && isEspNfcActive) {
            isEspNfcActive = false
        }
    }

    val dashboardViewModel = remember(sessionStore) {
        getViewModel<DashboardViewModel>(sessionStore, container.viewModelFactory)
    }
    val materialsViewModel = remember(sessionStore) {
        getViewModel<MaterialsViewModel>(sessionStore, container.viewModelFactory)
    }
    val loansViewModel = remember(sessionStore) {
        getViewModel<LoansViewModel>(sessionStore, container.viewModelFactory)
    }
    val groupsViewModel = remember(sessionStore) {
        getViewModel<GroupsViewModel>(sessionStore, container.viewModelFactory)
    }
    val studentsViewModel = remember(sessionStore) {
        getViewModel<StudentsViewModel>(sessionStore, container.viewModelFactory)
    }
    val bucketsViewModel = remember(sessionStore) {
        getViewModel<BucketsViewModel>(sessionStore, container.viewModelFactory)
    }
    val espNfcViewModel = remember(sessionStore) {
        getViewModel<EspNfcViewModel>(sessionStore, container.viewModelFactory)
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen || isEspNfcActive || activeModule != AppModule.HOME) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            isEspNfcActive -> isEspNfcActive = false
            else -> activeModuleName = AppModule.HOME.name
        }
    }

    LaunchedEffect(activeModule, isEspNfcActive) {
        if (isEspNfcActive) {
            espNfcViewModel.refreshSavedCard()
        } else {
            when (activeModule) {
                AppModule.HOME -> Unit
                AppModule.MATERIALS -> materialsViewModel.loadIfEmpty()
                AppModule.LOANS -> loansViewModel.loadIfEmpty()
                AppModule.GROUPS -> groupsViewModel.loadIfEmpty()
                AppModule.STUDENTS -> studentsViewModel.loadIfEmpty()
                AppModule.BUCKETS -> bucketsViewModel.loadIfEmpty()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SpeNavigationDrawerContent(
                role = currentSession.role,
                activeModule = if (isEspNfcActive) null else activeModule,
                isEspNfcSelected = isEspNfcActive,
                onSelectModule = { target ->
                    isEspNfcActive = false
                    activeModuleName = target.name
                    scope.launch { drawerState.close() }
                },
                onSelectEspNfc = {
                    isEspNfcActive = true
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            containerColor = SpeTheme.colors.base100,
            topBar = {
                SpeTopBar(
                    title = when {
                        isEspNfcActive -> "Acceso ESP32 (NFC)"
                        activeModule == AppModule.HOME -> "Panel"
                        else -> activeModule.title
                    },
                    user = currentSession.user,
                    isDarkTheme = isDarkTheme,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onToggleTheme = onToggleTheme,
                    onLogout = { container.authRepository.logout() }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isEspNfcActive) {
                    val state by espNfcViewModel.uiState.collectAsState()
                    EspNfcScreen(
                        state = state,
                        studentFullName = "${currentSession.user.name} ${currentSession.user.lastName}".trim(),
                        onControlNumberChange = espNfcViewModel::onControlNumberChange,
                        onNipChange = espNfcViewModel::onNipChange,
                        onSaveCard = espNfcViewModel::saveAndActivateCard,
                        onToggleHce = espNfcViewModel::toggleHceEnabled,
                        onStartEditing = espNfcViewModel::startEditing,
                        onCancelEditing = espNfcViewModel::cancelEditing,
                        onStartWritingTag = espNfcViewModel::startWritingTag,
                        onCancelWritingTag = espNfcViewModel::cancelWritingTag,
                        onTagWriteResult = espNfcViewModel::onTagWriteResult,
                        onUnlinkCard = espNfcViewModel::unlinkCard,
                        onDismissError = espNfcViewModel::dismissError
                    )
                } else {
                    when (activeModule) {
                        AppModule.HOME -> {
                            val state by dashboardViewModel.uiState.collectAsState()
                            DashboardScreen(
                                state = state,
                                onNavigateModule = { activeModuleName = it.name },
                                onNavigateEspNfc = { isEspNfcActive = true }
                            )
                        }
                        AppModule.MATERIALS -> {
                            val state by materialsViewModel.uiState.collectAsState()
                            MaterialsScreen(
                                state = state,
                                isAdmin = isAdmin,
                                onSearchQueryChange = materialsViewModel::onSearchQueryChange,
                                onSearchSubmit = materialsViewModel::search,
                                onRefresh = materialsViewModel::refresh,
                                onOpenCreate = materialsViewModel::openCreateForm,
                                onOpenEdit = materialsViewModel::openEditForm,
                                onDismissForm = materialsViewModel::closeForm,
                                onSaveMaterial = materialsViewModel::saveMaterial,
                                onChangePage = materialsViewModel::changePage,
                                onDismissError = materialsViewModel::dismissError
                            )
                        }
                        AppModule.LOANS -> {
                            val state by loansViewModel.uiState.collectAsState()
                            LoansScreen(
                                state = state,
                                isAdmin = isAdmin,
                                onChangeStatus = loansViewModel::changeStatus,
                                onRefresh = loansViewModel::refresh,
                                onOpenCreate = loansViewModel::openCreateForm,
                                onDismissCreate = loansViewModel::closeCreateForm,
                                onCreateLoan = loansViewModel::createLoan,
                                onRequestReturn = loansViewModel::requestReturnConfirmation,
                                onConfirmReturn = loansViewModel::confirmReturnLoan,
                                onDismissReturn = loansViewModel::dismissReturnConfirmation,
                                onChangePage = loansViewModel::changePage,
                                onDismissError = loansViewModel::dismissError
                            )
                        }
                        AppModule.GROUPS -> {
                            val state by groupsViewModel.uiState.collectAsState()
                            GroupsScreen(
                                state = state,
                                onSearchQueryChange = groupsViewModel::onSearchQueryChange,
                                onSearchSubmit = groupsViewModel::search,
                                onRefresh = groupsViewModel::refresh,
                                onOpenCreate = groupsViewModel::openCreateForm,
                                onOpenEdit = groupsViewModel::openEditForm,
                                onDismissForm = groupsViewModel::closeForm,
                                onSaveGroup = groupsViewModel::saveGroup,
                                onChangePage = groupsViewModel::changePage,
                                onDismissError = groupsViewModel::dismissError
                            )
                        }
                        AppModule.STUDENTS -> {
                            val state by studentsViewModel.uiState.collectAsState()
                            StudentsScreen(
                                state = state,
                                onSearchQueryChange = studentsViewModel::onSearchQueryChange,
                                onSearchSubmit = studentsViewModel::search,
                                onRefresh = studentsViewModel::refresh,
                                onOpenCreate = studentsViewModel::openCreateForm,
                                onOpenEdit = studentsViewModel::openEditForm,
                                onDismissForm = studentsViewModel::closeForm,
                                onSaveStudent = studentsViewModel::saveStudent,
                                onChangePage = studentsViewModel::changePage,
                                onDismissError = studentsViewModel::dismissError
                            )
                        }
                        AppModule.BUCKETS -> {
                            val state by bucketsViewModel.uiState.collectAsState()
                            BucketsScreen(
                                state = state,
                                onRefresh = bucketsViewModel::refresh,
                                onOpenCreate = bucketsViewModel::openCreateForm,
                                onOpenEdit = bucketsViewModel::openEditForm,
                                onDismissForm = bucketsViewModel::closeForm,
                                onAddInitialMaterial = bucketsViewModel::addInitialMaterial,
                                onRemoveInitialMaterial = bucketsViewModel::removeInitialMaterial,
                                onClearInitialMaterials = bucketsViewModel::clearInitialMaterials,
                                onSaveBucket = bucketsViewModel::saveBucket,
                                onRequestDelete = bucketsViewModel::requestDelete,
                                onConfirmDelete = bucketsViewModel::confirmDelete,
                                onDismissDelete = bucketsViewModel::dismissDelete,
                                onOpenMaterialsManager = bucketsViewModel::openMaterialsManager,
                                onCloseMaterialsManager = bucketsViewModel::closeMaterialsManager,
                                onAddPendingToBucket = bucketsViewModel::addPendingMaterialToBucket,
                                onRemovePendingFromBucket = bucketsViewModel::removePendingMaterialFromBucket,
                                onConfirmAddToBucket = bucketsViewModel::confirmAddMaterialsToBucket,
                                onToggleSelectToRemove = bucketsViewModel::toggleSelectToRemove,
                                onRemoveSelectedFromBucket = bucketsViewModel::removeSelectedMaterialsFromBucket,
                                onRemoveSingleFromBucket = bucketsViewModel::removeSingleMaterialFromBucket,
                                onChangeBucketMaterialsPage = bucketsViewModel::changeBucketMaterialsPage,
                                onChangePage = bucketsViewModel::changePage,
                                onDismissError = bucketsViewModel::dismissError
                            )
                        }
                    }
                }
            }
        }
    }
}
