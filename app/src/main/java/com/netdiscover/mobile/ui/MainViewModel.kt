package com.netdiscover.mobile.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netdiscover.mobile.model.ScanState
import com.netdiscover.mobile.network.HostDiscoveryEngine
import com.netdiscover.mobile.network.NetworkInfoProvider
import com.netdiscover.mobile.network.PortScanner
import com.netdiscover.mobile.network.SubnetCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val networkInfoProvider = NetworkInfoProvider(application)
    private val discoveryEngine = HostDiscoveryEngine(application)

    private val _uiState = MutableStateFlow(ScanState())
    val uiState: StateFlow<ScanState> = _uiState.asStateFlow()

    private var scanJob: Job? = null
    private var portScanJob: Job? = null

    init {
        refreshNetworkInfo()
    }

    fun refreshNetworkInfo() {
        val info = networkInfoProvider.getLocalNetworkInfo()
        _uiState.update { state ->
            state.copy(
                networkInfo = info,
                customCidr = state.customCidr.ifBlank { info.subnetCidr },
                errorMessage = if (!info.isConnected) "Wi-Fi veya yerel ağ bağlantısı algılanamadı." else null
            )
        }
    }

    fun onCustomCidrChange(newCidr: String) {
        _uiState.update { it.copy(customCidr = newCidr, errorMessage = null) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun startScan() {
        if (_uiState.value.isScanning) return

        val currentInfo = networkInfoProvider.getLocalNetworkInfo()
        val targetCidr = _uiState.value.customCidr.trim().ifBlank { currentInfo.subnetCidr }

        val subnetRange = SubnetCalculator.parseCidr(targetCidr)
        if (subnetRange == null) {
            _uiState.update {
                it.copy(
                    networkInfo = currentInfo,
                    errorMessage = "Geçersiz CIDR formatı. Örnek: 192.168.1.0/24"
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isScanning = true,
                scannedCount = 0,
                totalCount = subnetRange.hostIps.size,
                devices = emptyList(),
                networkInfo = currentInfo,
                customCidr = subnetRange.cidr,
                errorMessage = if (subnetRange.wasTruncated) {
                    "Büyük alt ağ tespit edildi; performans için ilk ${subnetRange.hostIps.size} IP taranıyor."
                } else {
                    null
                }
            )
        }

        scanJob = viewModelScope.launch {
            try {
                discoveryEngine.scanSubnet(subnetRange, currentInfo).collect { update ->
                    _uiState.update { state ->
                        state.copy(
                            scannedCount = update.scannedCount,
                            totalCount = update.totalCount,
                            devices = update.devices,
                            arpRestrictedNote = update.arpRestrictedByOs
                        )
                    }
                }
            } catch (_: CancellationException) {
                // User cancelled scan
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Tarama hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
                }
            } finally {
                _uiState.update { it.copy(isScanning = false) }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _uiState.update { it.copy(isScanning = false) }
    }

    fun selectDevice(ip: String?) {
        portScanJob?.cancel()
        _uiState.update {
            it.copy(
                selectedDeviceIp = ip,
                isPortScanningDevice = false,
                portScanProgress = 0f
            )
        }
    }

    fun scanPortsForDevice(ip: String) {
        portScanJob?.cancel()
        _uiState.update {
            it.copy(
                isPortScanningDevice = true,
                portScanProgress = 0f
            )
        }

        portScanJob = viewModelScope.launch {
            try {
                val foundPorts = PortScanner.scanPorts(
                    ip = ip,
                    onProgress = { progress ->
                        _uiState.update { it.copy(portScanProgress = progress) }
                    }
                )
                _uiState.update { state ->
                    val updatedDevices = state.devices.map { device ->
                        if (device.ip == ip) {
                            val updatedVendor = com.netdiscover.mobile.network.VendorInference.inferVendor(
                                existingVendor = device.vendor,
                                macAddress = device.macAddress,
                                hostname = device.hostname,
                                mdnsServices = device.mdnsServices,
                                ssdpInfo = device.ssdpInfo,
                                openPorts = foundPorts
                            )
                            device.copy(openPorts = foundPorts, vendor = updatedVendor)
                        } else {
                            device
                        }
                    }
                    state.copy(
                        devices = updatedDevices,
                        isPortScanningDevice = false,
                        portScanProgress = 1f
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isPortScanningDevice = false) }
            } catch (_: Exception) {
                _uiState.update { it.copy(isPortScanningDevice = false) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
        portScanJob?.cancel()
    }
}
