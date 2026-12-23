package app.otto.voice

import java.net.InetAddress
import java.net.Socket
import javax.net.SocketFactory

internal object NoDelaySockets : SocketFactory() {
    private val plain = getDefault()

    override fun createSocket(): Socket = plain.createSocket().withNoDelay()

    override fun createSocket(host: String, port: Int): Socket = plain.createSocket(host, port).withNoDelay()

    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
        plain.createSocket(host, port, localHost, localPort).withNoDelay()

    override fun createSocket(host: InetAddress, port: Int): Socket = plain.createSocket(host, port).withNoDelay()

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
        plain.createSocket(address, port, localAddress, localPort).withNoDelay()

    private fun Socket.withNoDelay() = apply { tcpNoDelay = true }
}
