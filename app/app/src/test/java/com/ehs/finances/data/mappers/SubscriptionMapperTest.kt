package com.ehs.finances.data.mappers

import com.ehs.finances.data.remote.SubscriptionMeDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `maps paid subscription with features and unlimited limits`() {
        val dto = json.decodeFromString<SubscriptionMeDto>(
            """
            {
              "userId": "u1",
              "admin": false,
              "subscription": {
                "planCode": "FINANCES",
                "planName": "Finanças Pro",
                "cycle": "MONTHLY",
                "status": "ACTIVE",
                "currentPeriodStart": "2026-12-01",
                "currentPeriodEnd": "2027-01-01",
                "graceUntil": null,
                "cancelAtPeriodEnd": true,
                "trialEnd": null
              },
              "apps": {
                "FINANCES": {
                  "plan": "PAY",
                  "features": {
                    "memberInvites": true,
                    "transfers": true,
                    "statementImport": true,
                    "unlimitedAccounts": true,
                    "unlimitedCards": true
                  },
                  "limits": {
                    "accountsPf": null,
                    "accountsPj": null,
                    "cardsPerAccount": 5
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val me = dto.toModel()

        assertEquals("u1", me.userId)
        assertFalse(me.admin)
        assertTrue(me.isPaid)
        assertEquals("Finanças Pro", me.subscription?.planName)
        assertEquals("ACTIVE", me.subscription?.status)
        assertTrue(me.subscription?.cancelAtPeriodEnd == true)
        assertTrue(me.isFeatureIncluded("memberInvites"))
        assertTrue(me.isFeatureIncluded("transfers"))
        assertNull(me.limit("accountsPf", 1))
        assertNull(me.limit("accountsPj", 1))
        assertEquals(5, me.limit("cardsPerAccount", 1))
    }

    @Test
    fun `maps free plan defaults`() {
        val dto = json.decodeFromString<SubscriptionMeDto>(
            """
            {
              "userId": "u2",
              "admin": false,
              "subscription": null,
              "apps": {
                "FINANCES": {
                  "plan": "FREE",
                  "features": {
                    "memberInvites": false,
                    "transfers": false,
                    "statementImport": false,
                    "unlimitedAccounts": false,
                    "unlimitedCards": false
                  },
                  "limits": {
                    "accountsPf": 1,
                    "accountsPj": 1,
                    "cardsPerAccount": 1
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val me = dto.toModel()

        assertFalse(me.isPaid)
        assertNull(me.subscription)
        assertFalse(me.isFeatureIncluded("memberInvites"))
        assertFalse(me.isFeatureIncluded("statementImport"))
        assertEquals(1, me.limit("accountsPf", 1))
        assertEquals(1, me.limit("accountsPj", 1))
        assertEquals(1, me.limit("cardsPerAccount", 1))
    }

    @Test
    fun `admin unlocks everything regardless of free entitlement`() {
        val dto = json.decodeFromString<SubscriptionMeDto>(
            """
            {
              "userId": "u3",
              "admin": true,
              "subscription": null,
              "apps": {
                "FINANCES": {
                  "plan": "FREE",
                  "features": {"memberInvites": false, "transfers": false, "statementImport": false},
                  "limits": {"accountsPf": 1, "accountsPj": 1, "cardsPerAccount": 1}
                }
              }
            }
            """.trimIndent(),
        )

        val me = dto.toModel()

        assertTrue(me.admin)
        assertTrue(me.isPaid)
        assertTrue(me.isFeatureIncluded("memberInvites"))
        assertTrue(me.isFeatureIncluded("transfers"))
        assertTrue(me.isFeatureIncluded("statementImport"))
        assertNull(me.limit("accountsPf", 1))
        assertNull(me.limit("cardsPerAccount", 1))
    }

    @Test
    fun `missing app entitlement falls back to free defaults`() {
        val me = json.decodeFromString<SubscriptionMeDto>(
            """{"userId":"u4","admin":false,"subscription":null,"apps":{}}""",
        ).toModel()

        assertFalse(me.isPaid)
        assertFalse(me.isFeatureIncluded("transfers"))
        assertEquals(1, me.limit("accountsPf", 1))
        assertNull(me.finances)
    }
}
