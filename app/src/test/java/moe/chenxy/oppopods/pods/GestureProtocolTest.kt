package moe.chenxy.oppopods.pods

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GestureProtocolTest {

    @Test
    fun parseTouchAndHoldConfig() {
        val config = JSONObject().apply {
            put("longPressType", 1 shl 7) // noise control
            put(
                "noiseReductionMode",
                JSONArray().apply {
                    put(JSONObject().put("modeType", 1).put("protocolIndex", 0))
                    put(JSONObject().put("modeType", 5).put("protocolIndex", 1))
                    put(JSONObject().put("modeType", 2).put("protocolIndex", 2))
                },
            )
            put(
                "control",
                JSONArray().apply {
                    put(
                        JSONObject()
                            .put("action", 2)
                            .put("support", (1 shl 2) or (1 shl 6) or (1 shl 9))
                            .put("defaultFunction", 1 shl 2)
                    )
                    put(
                        JSONObject()
                            .put("action", 11)
                            .put("support", 0)
                    )
                },
            )
            put(
                "callControl",
                JSONArray().apply {
                    put(
                        JSONObject()
                            .put("action", 29)
                            .put("support", (1 shl 18) or (1 shl 19))
                    )
                },
            )
        }

        val cap = GestureCatalog.parse(config)
        assertEquals(3, cap.rows.size)
        assertEquals(3, cap.noiseModes.size)
        assertFalse(cap.sharedCycle)

        val doubleTap = cap.rows[0]
        assertEquals(2, doubleTap.wireAction)
        assertEquals(1, doubleTap.button)
        assertEquals(listOf(0, 1, 6), doubleTap.functions)
        assertEquals(1, doubleTap.defaultFunction)
        assertFalse(doubleTap.shared)

        val hold = cap.rows[1]
        assertTrue(hold.editsNoiseCycle)
        assertEquals(4, hold.wireAction)
        assertEquals(listOf(8), hold.functions)

        val call = cap.rows[2]
        assertTrue(call.isCall)
        assertTrue(call.shared)
        assertEquals(6, call.button)
        assertEquals(2, call.wireAction)
        assertEquals(listOf(28, 29), call.functions)
    }

    @Test
    fun supportsCycleValidatesCountAndAllowedBits() {
        val cap = GestureCapability(
            noiseModes = listOf(
                GestureNoiseMode(index = 0, modeType = 1),
                GestureNoiseMode(index = 1, modeType = 5),
                GestureNoiseMode(index = 2, modeType = 2),
                GestureNoiseMode(index = 3, modeType = 10),
            ),
            sharedCycle = true,
        )

        assertEquals(1, cap.cycleType(1))
        assertEquals(1, cap.cycleType(2))
        assertFalse(cap.supportsCycle(0))
        assertTrue(cap.supportsCycle(0b0001))
        assertTrue(cap.supportsCycle(0b0111))
        assertFalse(cap.supportsCycle(0b1111)) // 4 modes rejected
        assertFalse(cap.supportsCycle(0b10000)) // disallowed bit
    }

    @Test
    fun encodeAndParseGesturePackets() {
        val query = GestureProtocol.queryFunctions()
        assertEquals(GestureProtocol.QUERY_FUNCTIONS, CalibrationProtocol.commandOf(query))

        val row = GestureRow(
            action = 2,
            button = 1,
            wireAction = 2,
            functions = listOf(0, 1, 6),
            shared = false,
            isCall = false,
        )
        val set = GestureProtocol.setFunction(row, side = 1, function = 6)
        assertEquals(GestureProtocol.SET_FUNCTION, CalibrationProtocol.commandOf(set))
        val setPayload = CalibrationProtocol.payloadOf(set)!!
        assertEquals(byteArrayOf(1, 1, 1, 2, 6).toList(), setPayload.toList())

        val sharedRow = row.copy(shared = true)
        val setShared = GestureProtocol.setFunction(sharedRow, side = 2, function = 1)
        assertEquals(4, CalibrationProtocol.payloadOf(setShared)!![1].toInt() and 0xFF)

        val funcResp = OppoPackets.buildPacket(
            cmd = GestureProtocol.QUERY_FUNCTIONS or 0x8000,
            payload = byteArrayOf(0, 2, 1, 1, 2, 6, 2, 1, 2, 5),
        )
        val parsedFuncs = GestureProtocol.parse(funcResp) as? GestureProtocol.Report.Functions
        assertNotNull(parsedFuncs)
        assertEquals(2, parsedFuncs!!.assignments.size)
        assertEquals(6, parsedFuncs.assignments.functionFor(row, side = 1))
        assertEquals(5, parsedFuncs.assignments.functionFor(row, side = 2))

        val cycleResp = OppoPackets.buildPacket(
            cmd = Cmd.QUERY_ANC_MODE or 0x8000,
            payload = byteArrayOf(0, 2, 3, 0x07),
        )
        val parsedCycle = GestureProtocol.parse(cycleResp) as? GestureProtocol.Report.Cycle
        assertNotNull(parsedCycle)
        assertEquals(3, parsedCycle!!.type)
        assertEquals(0x07, parsedCycle.mask)

        val eventCycle = OppoPackets.buildPacket(
            cmd = CalibrationProtocol.CMD_EVENT_NOTIFY,
            payload = byteArrayOf(3, 2, 4, 0x05),
        )
        val parsedEvent = GestureProtocol.parse(eventCycle) as? GestureProtocol.Report.Cycle
        assertNotNull(parsedEvent)
        assertEquals(4, parsedEvent!!.type)
        assertEquals(0x05, parsedEvent.mask)

        val unrelated = OppoPackets.buildPacket(cmd = Cmd.BATTERY_RESPONSE, payload = byteArrayOf(0))
        assertNull(GestureProtocol.parse(unrelated))
    }

    @Test
    fun parseRealDeviceModelsFromAsset() {
        val assetFile = listOf(
            File("src/main/assets/device_models.json"),
            File("app/src/main/assets/device_models.json"),
        ).firstOrNull { it.isFile }
        assertNotNull("device_models.json must exist", assetFile)

        val list = JSONObject(assetFile!!.readText()).getJSONArray("whiteList")
        var withGestures = 0
        for (i in 0 until list.length()) {
            val func = list.getJSONObject(i).optJSONObject("function") ?: continue
            val cap = GestureCatalog.parse(func)
            if (cap.rows.isNotEmpty()) withGestures++
        }
        assertTrue("Expected real models with gestures, got $withGestures", withGestures > 0)
    }
}
