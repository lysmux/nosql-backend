package ru.itmo.delivery.auth.internal

import java.security.SecureRandom
import java.util.Base64

object SessionTokenGenerator {
    private val random = SecureRandom()

    const val TOKEN_BYTES = 32

    fun generate(): String {
        val bytes = ByteArray(TOKEN_BYTES)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}