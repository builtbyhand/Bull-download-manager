package com.mizan.bulldm.engine.ftp

import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import org.apache.commons.net.ftp.FTPSClient
import org.apache.commons.net.util.TrustManagerUtils
import java.io.IOException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLException

sealed class FtpFatalException(message: String) : IOException(message) {
    class AuthFailed : FtpFatalException("FTP authentication failed (530)")
    class FileNotFound : FtpFatalException("FTP file not found (550)")
    class UntrustedCertificate : FtpFatalException("Untrusted server certificate")
}

@Singleton
class FtpConnector @Inject constructor() {
    fun connectAndLogin(parsed: ParsedFtpUrl): FTPClient {
        val client = if (parsed.isFtps) {
            connectFtps(parsed)
        } else {
            connectPlainFtp(parsed)
        }
        try {
            val user = parsed.username ?: "anonymous"
            val pass = parsed.password ?: ""
            if (!client.login(user, pass)) {
                if (client.replyCode == 530) {
                    throw FtpFatalException.AuthFailed()
                }
                throw IOException("FTP login failed: ${client.replyCode}")
            }
            if (client is FTPSClient) {
                client.execPBSZ(0)
                client.execPROT("P")
            }
            client.setFileType(FTP.BINARY_FILE_TYPE)
            client.enterLocalPassiveMode()
            return client
        } catch (e: FtpFatalException) {
            disconnectQuietly(client)
            throw e
        } catch (e: SSLException) {
            disconnectQuietly(client)
            if (isCertificateError(e)) {
                throw FtpFatalException.UntrustedCertificate()
            }
            throw e
        } catch (e: CertificateException) {
            disconnectQuietly(client)
            throw FtpFatalException.UntrustedCertificate()
        } catch (e: IOException) {
            disconnectQuietly(client)
            throw e
        }
    }

    private fun connectPlainFtp(parsed: ParsedFtpUrl): FTPClient {
        val port = if (parsed.explicitPort > 0) parsed.explicitPort else 21
        val client = FTPClient()
        configureTimeouts(client)
        client.connect(parsed.host, port)
        client.soTimeout = TIMEOUT_MS
        if (!FTPReply.isPositiveCompletion(client.replyCode)) {
            disconnectQuietly(client)
            throw IOException("FTP server refused connection: ${client.replyCode}")
        }
        return client
    }

    private fun connectFtps(parsed: ParsedFtpUrl): FTPSClient {
        return when {
            parsed.explicitPort == 990 -> connectSingleFtps(parsed.host, 990, isImplicit = true)
            parsed.explicitPort > 0 -> connectSingleFtps(parsed.host, parsed.explicitPort, isImplicit = false)
            else -> {
                try {
                    connectSingleFtps(parsed.host, 21, isImplicit = false)
                } catch (e: FtpFatalException) {
                    throw e
                } catch (_: IOException) {
                    connectSingleFtps(parsed.host, 990, isImplicit = true)
                }
            }
        }
    }

    private fun connectSingleFtps(host: String, port: Int, isImplicit: Boolean): FTPSClient {
        val client = createFtpsClient(isImplicit = isImplicit)
        try {
            client.connect(host, port)
            client.soTimeout = TIMEOUT_MS
            if (!FTPReply.isPositiveCompletion(client.replyCode)) {
                disconnectQuietly(client)
                throw IOException("FTPS server refused connection: ${client.replyCode}")
            }
            return client
        } catch (e: SSLException) {
            disconnectQuietly(client)
            if (isCertificateError(e)) {
                throw FtpFatalException.UntrustedCertificate()
            }
            throw e
        } catch (e: CertificateException) {
            disconnectQuietly(client)
            throw FtpFatalException.UntrustedCertificate()
        } catch (e: IOException) {
            disconnectQuietly(client)
            throw e
        }
    }

    private fun isCertificateError(throwable: Throwable?): Boolean {
        var current = throwable
        while (current != null) {
            if (current is CertificateException || current is CertPathValidatorException) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun createFtpsClient(isImplicit: Boolean): FTPSClient {
        return FTPSClient("TLS", isImplicit).apply {
            trustManager = TrustManagerUtils.getDefaultTrustManager(null)
            hostnameVerifier = HttpsURLConnection.getDefaultHostnameVerifier()
            configureTimeouts(this)
        }
    }

    private fun configureTimeouts(client: FTPClient) {
        client.connectTimeout = TIMEOUT_MS
        client.defaultTimeout = TIMEOUT_MS
        client.setDataTimeout(Duration.ofMillis(TIMEOUT_MS.toLong()))
        client.setControlKeepAliveTimeout(Duration.ofSeconds(15))
    }

    fun disconnectQuietly(client: FTPClient?) {
        if (client == null) return
        runCatching {
            if (client.isConnected) {
                client.disconnect()
            }
        }
    }

    companion object {
        private const val TIMEOUT_MS = 30_000
    }
}
