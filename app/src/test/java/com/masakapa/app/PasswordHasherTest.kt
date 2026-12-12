package com.masakapa.app

import com.masakapa.app.data.model.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun hashAndVerify_behavesDeterministicallyAndSecurely() {
        val raw = "MasakEnak123"
        val hash1 = PasswordHasher.hash(raw)
        val hash2 = PasswordHasher.hash(raw)

        assertEquals(hash1, hash2)
        assertNotEquals(raw, hash1)
        assertEquals(64, hash1.length)
        assertTrue(PasswordHasher.verify(raw, hash1))
        assertFalse(PasswordHasher.verify("WrongPass99", hash1))
    }
}
