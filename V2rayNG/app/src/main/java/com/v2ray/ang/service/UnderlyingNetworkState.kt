package com.v2ray.ang.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * نوع الشبكة التي تمر منها حركة الإنترنت فعلياً (شبكة خروج الـ VPN).
 * 1 = واي فاي، 2 = بيانات، 0 = لا شيء.
 */
object UnderlyingNetworkState {
    private val _transport = MutableStateFlow(0)
    val transport: StateFlow<Int> = _transport.asStateFlow()

    fun set(value: Int) {
        _transport.value = value
    }
}
