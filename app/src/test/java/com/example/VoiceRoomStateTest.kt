package com.example

import com.example.data.model.AppCatalogDefaults
import com.example.data.model.MicSeat
import com.example.data.model.UserProfile
import com.example.voice.VoiceAudioState
import com.example.voice.VoiceSeatStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceRoomStateTest {

    @Test
    fun `mic is never live without RECORD_AUDIO permission or seat`() {
        val noPerm = VoiceAudioState(
            hasRecordAudioPermission = false,
            rtcEngineInitialized = true,
            mySeatNumber = 1,
            mySeatSelfMuted = false,
            mySeatAdminMuted = false
        )
        assertFalse(noPerm.isLocalMicLive)

        val unseated = VoiceAudioState(
            hasRecordAudioPermission = true,
            rtcEngineInitialized = true,
            mySeatNumber = null
        )
        assertFalse(unseated.isLocalMicLive)

        val adminMuted = VoiceAudioState(
            hasRecordAudioPermission = true,
            rtcEngineInitialized = true,
            mySeatNumber = 3,
            mySeatAdminMuted = true
        )
        assertFalse(adminMuted.isLocalMicLive)

        val live = VoiceAudioState(
            hasRecordAudioPermission = true,
            rtcEngineInitialized = true,
            mySeatNumber = 3,
            mySeatSelfMuted = false,
            mySeatAdminMuted = false
        )
        assertTrue(live.isLocalMicLive)
    }

    @Test
    fun `seat capacities and lock rules behave correctly`() {
        listOf(4, 6, 8, 9, 12, 15, 16, 20, 25, 30, 40, 50).forEach { cap ->
            assertTrue("Expected $cap to be valid", VoiceSeatStateMachine.isValidSeatCapacity(cap))
        }
        assertFalse(VoiceSeatStateMachine.isValidSeatCapacity(5))
        assertFalse(VoiceSeatStateMachine.isValidSeatCapacity(60))

        val lockedSeat = MicSeat(seatNumber = 2, locked = true, occupantUid = "")
        assertFalse(VoiceSeatStateMachine.canTakeSeat(lockedSeat, "userA", isRoomManager = false))
        assertTrue(VoiceSeatStateMachine.canTakeSeat(lockedSeat, "owner", isRoomManager = true))

        val occupiedSeat = MicSeat(seatNumber = 1, locked = false, occupantUid = "userB")
        assertFalse(VoiceSeatStateMachine.canTakeSeat(occupiedSeat, "userA", isRoomManager = true))
    }

    @Test
    fun `owner role and catalog defaults match specification`() {
        val owner = UserProfile(userId = "u1", displayName = "BLACK", role = "owner")
        val member = UserProfile(userId = "u2", displayName = "Guest", role = "member")
        assertTrue(owner.isOwnerOrAdmin)
        assertFalse(member.isOwnerOrAdmin)
        assertEquals(15, AppCatalogDefaults.EMOJIS.count { it.category == "General" })
        assertEquals(10, AppCatalogDefaults.EMOJIS.count { it.category == "Aristocracy" })
        assertEquals(listOf(1, 7, 17, 77, 177, 777), AppCatalogDefaults.GIFT_QUANTITIES)
    }
}
