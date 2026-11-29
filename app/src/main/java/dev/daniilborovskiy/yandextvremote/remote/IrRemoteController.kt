package dev.daniilborovskiy.yandextvremote.remote

import android.content.Context
import android.hardware.ConsumerIrManager

/**
 * Sends RCA and NEC IR frames using the phone's built-in IR blaster.
 *
 * The Yandex `monet` firmware normally uses RCA (`rc_tag_str = rca`,
 * `remote_rca_ircus1.tab`, `custom_code = 0x0f`). It also lists NEC tables
 * (`remote_nec_ircus1.tab`, custom code `0xdf20` = address `0x20DF`) inside
 * `remote.sum`; NEC is used as fallback when no RCA code exists. The target
 * must have `ConsumerIrManager.hasIrEmitter() == true` and support the carrier
 * frequency. `transmit` returns no delivery confirmation.
 */
class IrRemoteController(context: Context) {

    private val manager: ConsumerIrManager? =
        context.applicationContext.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    val isAvailable: Boolean = try {
        manager?.hasIrEmitter() == true
    } catch (_: Exception) {
        false
    }

    fun send(command: Int): Boolean {
        val ir = manager ?: return false
        if (!isAvailable) return false

        return try {
            ir.transmit(NecEncoder.CARRIER_HZ, NecEncoder.encode(command))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sendRca(command: Int): Boolean {
        val ir = manager ?: return false
        if (!isAvailable) return false

        return try {
            ir.transmit(RcaEncoder.CARRIER_HZ, RcaEncoder.encode(command))
            true
        } catch (_: Exception) {
            false
        }
    }
}
