package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.FaultLogViewModel
import com.example.ui.screens.FaultDetailScreen
import com.example.ui.screens.FaultEditScreen
import com.example.ui.screens.FaultListScreen
import com.example.ui.screens.JsonBackupScreen
import com.example.ui.theme.StoringLogTheme

object Routes {
  const val LIST = "fault_list"
  const val DETAIL = "fault_detail/{faultId}"
  const val CREATE = "fault_create"
  const val EDIT = "fault_edit/{faultId}"
  const val BACKUP = "json_backup"

  fun detail(faultId: String) = "fault_detail/$faultId"
  fun edit(faultId: String) = "fault_edit/$faultId"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      StoringLogTheme {
        StoringLogApp()
      }
    }
  }
}

@Composable
fun StoringLogApp() {
  val context = LocalContext.current
  val viewModel: FaultLogViewModel = viewModel(
    factory = FaultLogViewModel.Factory(context.applicationContext),
  )
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()

  NavHost(
    navController = navController,
    startDestination = Routes.LIST,
  ) {
    composable(Routes.LIST) {
      FaultListScreen(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onToggleStatusFilter = viewModel::toggleStatusFilter,
        onToggleSystemFilter = viewModel::toggleSystemFilter,
        onToggleVehicleFilter = viewModel::toggleVehicleFilter,
        onClearAllFilters = viewModel::clearAllFilters,
        onOpenDetail = { faultId -> navController.navigate(Routes.detail(faultId)) },
        onCreateNew = { navController.navigate(Routes.CREATE) },
        onOpenBackupPortal = { navController.navigate(Routes.BACKUP) },
      )
    }

    composable(
      route = Routes.DETAIL,
      arguments = listOf(navArgument("faultId") { type = NavType.StringType }),
    ) { backStackEntry ->
      val faultId = backStackEntry.arguments?.getString("faultId") ?: return@composable
      val record by viewModel.observeFault(faultId).collectAsStateWithLifecycle(initialValue = null)
      FaultDetailScreen(
        record = record,
        onBack = { navController.popBackStack() },
        onEdit = { id -> navController.navigate(Routes.edit(id)) },
        onChangeStatus = { newStatus -> viewModel.updateStatus(faultId, newStatus) },
        onDelete = {
          viewModel.deleteFault(faultId) {
            navController.popBackStack()
          }
        },
      )
    }

    composable(Routes.CREATE) {
      FaultEditScreen(
        existingRecord = null,
        onBack = { navController.popBackStack() },
        onSave = { record ->
          viewModel.saveFault(record) {
            navController.popBackStack()
          }
        },
      )
    }

    composable(
      route = Routes.EDIT,
      arguments = listOf(navArgument("faultId") { type = NavType.StringType }),
    ) { backStackEntry ->
      val faultId = backStackEntry.arguments?.getString("faultId") ?: return@composable
      val record by viewModel.observeFault(faultId).collectAsStateWithLifecycle(initialValue = null)
      if (record != null) {
        FaultEditScreen(
          existingRecord = record,
          onBack = { navController.popBackStack() },
          onSave = { updated ->
            viewModel.saveFault(updated) {
              navController.popBackStack()
            }
          },
        )
      }
    }

    composable(Routes.BACKUP) {
      JsonBackupScreen(
        totalEntriesCount = uiState.allFaults.size,
        viewModel = viewModel,
        onBack = { navController.popBackStack() },
      )
    }
  }
}
