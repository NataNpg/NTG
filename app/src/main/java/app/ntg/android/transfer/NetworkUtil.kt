package app.ntg.android.transfer

import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkUtil {
    fun localIpv4(): String? {
        val ifaces = NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
        val ordered = ifaces.sortedByDescending { it.name.startsWith("wlan") || it.name.startsWith("eth") }
        for (i in ordered) {
            for (a in i.inetAddresses.toList()) {
                if (a is Inet4Address && a.isSiteLocalAddress) return a.hostAddress
            }
        }
        return null
    }
}