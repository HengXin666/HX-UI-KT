package com.hengxin.hxui

import kotlin.test.Test
import kotlin.test.assertEquals

class MessageLookTest {
    // 存下的 key 与 Web CHAT_LOOKS 同值同序; 新加的静排在最后, 旧 key 不变
    @Test
    fun keysKeepOrder() = assertEquals(listOf("qq", "multica", "still"), ChatLook.entries.map { it.key })

    @Test
    fun stillRoundTrips() = assertEquals(ChatLook.Still, ChatLook.of(ChatLook.Still.key))

    @Test
    fun unknownFallsBackToDefault() {
        assertEquals(ChatLook.Qq, ChatLook.of("bubble"))
        assertEquals(ChatLook.Qq, ChatLook.of(null))
    }
}
