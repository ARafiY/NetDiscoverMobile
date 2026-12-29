package com.netdiscover.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netdiscover.mobile.ui.MainViewModel
import com.netdiscover.mobile.ui.NetDiscoverScreen
import com.netdiscover.mobile.ui.theme.NetDiscoverTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetDiscoverTheme {
                val viewModel: MainViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                NetDiscoverScreen(
                    state = state,
                    onRefreshNetwork = viewModel::refreshNetworkInfo,
                    onCidrChange = viewModel::onCustomCidrChange,
                    onStartScan = viewModel::startScan,
                    onStopScan = viewModel::stopScan,
                    onSearchChange = viewModel::onSearchQueryChange,
                    onSelectDevice = viewModel::selectDevice,
                    onScanDevicePorts = viewModel::scanPortsForDevice
                )
            }
        }
    }
}
