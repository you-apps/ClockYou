package com.bnyro.clock.presentation.screens.permission

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bnyro.clock.domain.model.Permission
import com.bnyro.clock.presentation.screens.permission.components.PermissionRequestPage
import com.bnyro.clock.ui.MainActivity
import com.bnyro.clock.util.Preferences
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PermissionScreen(onClose: () -> Unit) {
    val permissionModel: PermissionModel = viewModel()
    val pagerState = rememberPagerState() { permissionModel.requiredPermissions.size }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var dontRemindMe by rememberSaveable {
        mutableStateOf(
            Preferences.instance.getBoolean(Preferences.dontShowPermissionScreenKey, false)
        )
    }
    HorizontalPager(
        state = pagerState,
    ) { page ->
        with(permissionModel.requiredPermissions[page]) {
            PermissionRequestPage(
                title = stringResource(id = titleRes),
                subtitle = stringResource(id = descriptionRes),
                onClickConfirm = {
                    requestPermission(context as MainActivity)
                    if (page + 1 < permissionModel.requiredPermissions.size) {
                        scope.launch {
                            pagerState.animateScrollToPage(page + 1)
                        }
                    } else {
                        onClose()
                    }
                },
                onClickCancel = {
                    if (page + 1 < permissionModel.requiredPermissions.size) {
                        scope.launch {
                            pagerState.animateScrollToPage(page + 1)
                        }
                    } else {
                        onClose()
                    }
                },
                icon = iconRes,
                showDontRemindMeBox = this is Permission.AllDonePermission,
                dontRemindMe = dontRemindMe,
                onDontRemindMeChange = {
                    dontRemindMe = it
                    Preferences.edit {
                        putBoolean(Preferences.dontShowPermissionScreenKey, it)
                    }
                }
            )
        }
    }
}