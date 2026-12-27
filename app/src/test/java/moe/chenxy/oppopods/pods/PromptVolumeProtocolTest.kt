package moe.chenxy.oppopods.pods

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptVolumeProtocolTest {
    @Test
    fun `build query and set prompt volume packets follow official wire format`() {
        val query = OppoPackets.buildQueryPromptVolume()
        val setLow = OppoPackets.buildSetPromptVolume(0)
        val setNormal = OppoPackets.buildSetPromptVolume(6)
        val setHigh = OppoPackets.buildSetPromptVolume(20)

        assertEquals(Cmd.QUERY_PROMPT_VOLUME, command(query))
        assertEquals(emptyList<Int>(), payload(query))

        assertEquals(Cmd.SET_PROMPT_VOLUME, command(setLow))
        assertEquals(listOf(PromptVolumeDefaults.MIN), payload(setLow))

        assertEquals(Cmd.SET_PROMPT_VOLUME, command(setNormal))
        assertEquals(listOf(6), payload(setNormal))

        assertEquals(Cmd.SET_PROMPT_VOLUME, command(setHigh))
        assertEquals(listOf(PromptVolumeDefaults.MAX), payload(setHigh))
    }

    @Test
    fun `handshake capability bit 57 coexists with spatial bit 47`() {
        val capabilityBytes = ByteArray(8).also {
            it[5] = 0x80.toByte() // bit 47
            it[7] = 0x02.toByte() // bit 57
        }
        val both = packet(Cmd.HANDSHAKE_RESPONSE, byteArrayOf(0) + capabilityBytes)
        val onlyPrompt = packet(
            Cmd.HANDSHAKE_RESPONSE,
            byteArrayOf(0) + ByteArray(8).also { it[7] = 0x02.toByte() },
        )
        val shortBitmap = packet(Cmd.HANDSHAKE_RESPONSE, byteArrayOf(0) + ByteArray(7))
        val errorStatus = packet(Cmd.HANDSHAKE_RESPONSE, byteArrayOf(1) + capabilityBytes)

        assertTrue(RemoteCapabilityParser.supportsHeadsetSpatialType(both) == true)
        assertTrue(RemoteCapabilityParser.supportsPromptVolume(both) == true)

        assertFalse(RemoteCapabilityParser.supportsHeadsetSpatialType(onlyPrompt) == true)
        assertTrue(RemoteCapabilityParser.supportsPromptVolume(onlyPrompt) == true)

        assertFalse(RemoteCapabilityParser.supportsPromptVolume(shortBitmap) == true)
        assertFalse(RemoteCapabilityParser.supportsPromptVolume(errorStatus) == true)
        assertNull(RemoteCapabilityParser.supportsPromptVolume(packet(Cmd.QUERY_STATUS, byteArrayOf())))
    }

    @Test
    fun `prompt volume parser reads 0x8130 0x8427 and 0x0204 event 0x0F`() {
        val queryOk = packet(Cmd.PROMPT_VOLUME_RESPONSE, byteArrayOf(0, 7))
        val setOk = packet(Cmd.SET_PROMPT_VOLUME_RESPONSE, byteArrayOf(0, 9))
        val errRsp = packet(Cmd.SET_PROMPT_VOLUME_RESPONSE, byteArrayOf(1, 6))
        val zeroVolRsp = packet(Cmd.PROMPT_VOLUME_RESPONSE, byteArrayOf(0, 0))
        val notifyOk = packet(Cmd.ANC_MODE_NOTIFY, byteArrayOf(Cmd.EVENT_CODE_PUBLIC.toByte(), 0x01, 0x00, 4))
        val notifyFlagUnset = packet(Cmd.ANC_MODE_NOTIFY, byteArrayOf(Cmd.EVENT_CODE_PUBLIC.toByte(), 0x00, 0x00, 4))
        val notifyZeroVol = packet(Cmd.ANC_MODE_NOTIFY, byteArrayOf(Cmd.EVENT_CODE_PUBLIC.toByte(), 0x01, 0x00, 0))
        val notifyOtherEvent = packet(Cmd.ANC_MODE_NOTIFY, byteArrayOf(0x03, 0x01, 0x00, 4))

        assertEquals(7, PromptVolumeParser.parse(queryOk))
        assertEquals(9, PromptVolumeParser.parse(setOk))
        assertNull(PromptVolumeParser.parse(errRsp))
        assertNull(PromptVolumeParser.parse(zeroVolRsp))

        assertEquals(4, PromptVolumeParser.parse(notifyOk))
        assertNull(PromptVolumeParser.parse(notifyFlagUnset))
        assertNull(PromptVolumeParser.parse(notifyZeroVol))
        assertNull(PromptVolumeParser.parse(notifyOtherEvent))
    }

    @Test
    fun `subscribe broadcast always includes event code 15`() {
        val sub = OppoPackets.buildSubscribeBroadcast(listOf(1, 3))
        val body = payload(sub)
        val count = body[0]
        val codes = body.drop(1)

        assertEquals(Cmd.SUBSCRIBE_BROADCAST, command(sub))
        assertEquals(count, codes.size)
        assertTrue(codes.contains(Cmd.EVENT_CODE_PUBLIC))
        assertTrue(codes.contains(1))
        assertTrue(codes.contains(3))
    }

    @Test
    fun `model registry parses promptVolume and optional range bounds`() {
        val json = JSONObject(
            """
            {
              "id": "067410",
              "name": "OPPO Enco X3",
              "supportSpp": true,
              "function": {
                "promptVolume": 1,
                "promptVolumeRange": { "min": 2, "max": 9 }
              }
            }
            """.trimIndent(),
        )
        val caps = DeviceModelRegistry.parse(json, "OPPO Enco X3")
        val profile = CapabilityProfileFactory.from(caps)

        assertTrue(caps.hasPromptVolume)
        assertEquals(2, caps.promptVolumeMin)
        assertEquals(9, caps.promptVolumeMax)
        assertTrue(profile.promptVolumeVisible)
        assertEquals(2, profile.promptVolumeMin)
        assertEquals(9, profile.promptVolumeMax)

        val defaultRangeJson = JSONObject(
            """
            {
              "id": "067411",
              "name": "Test Buds",
              "supportSpp": true,
              "function": {
                "promptVolume": 1,
                "promptVolumeRange": { "min": -1, "max": -1 }
              }
            }
            """.trimIndent(),
        )
        val defaultCaps = DeviceModelRegistry.parse(defaultRangeJson, "Test Buds")
        assertTrue(defaultCaps.hasPromptVolume)
        assertEquals(PromptVolumeDefaults.MIN, defaultCaps.promptVolumeMin)
        assertEquals(PromptVolumeDefaults.MAX, defaultCaps.promptVolumeMax)
    }

    @Test
    fun `bt log labeler labels prompt volume send recv and notify packets`() {
        assertEquals("查询提示音音量", BtLogLabeler.labelSend(OppoPackets.buildQueryPromptVolume()))
        assertEquals("设置提示音音量", BtLogLabeler.labelSend(OppoPackets.buildSetPromptVolume(6)))
        assertEquals("提示音音量响应", BtLogLabeler.labelRecv(packet(Cmd.PROMPT_VOLUME_RESPONSE, byteArrayOf(0, 6))))
        assertEquals("设置提示音音量响应", BtLogLabeler.labelRecv(packet(Cmd.SET_PROMPT_VOLUME_RESPONSE, byteArrayOf(0, 6))))
        assertEquals(
            "提示音音量变化通知",
            BtLogLabeler.labelRecv(packet(Cmd.ANC_MODE_NOTIFY, byteArrayOf(Cmd.EVENT_CODE_PUBLIC.toByte(), 0x01, 0x00, 6))),
        )
    }

    private fun packet(command: Int, payload: ByteArray): ByteArray {
        val packetLength = 7 + payload.size
        return byteArrayOf(
            0xAA.toByte(), packetLength.toByte(), 0, 0,
            command.toByte(), (command ushr 8).toByte(), 0xF0.toByte(),
            payload.size.toByte(), 0,
        ) + payload
    }

    private fun command(packet: ByteArray): Int =
        (packet[4].toInt() and 0xFF) or ((packet[5].toInt() and 0xFF) shl 8)

    private fun payload(packet: ByteArray): List<Int> {
        val size = (packet[7].toInt() and 0xFF) or ((packet[8].toInt() and 0xFF) shl 8)
        return (0 until size).map { packet[9 + it].toInt() and 0xFF }
    }
}
