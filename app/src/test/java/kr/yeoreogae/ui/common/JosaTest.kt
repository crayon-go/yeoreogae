package kr.yeoreogae.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class JosaTest {
    private fun eun(s: String) = s.josa("이", "가")

    @Test fun korean() {
        assertEquals("피클 1이", eun("피클 1"))
        assertEquals("민트 메모가", eun("민트 메모"))
        assertEquals("업무용이", eun("업무용"))
    }
    @Test fun digits() {
        assertEquals("메모 2가", eun("메모 2"))
        assertEquals("메모 3이", eun("메모 3"))
    }
    @Test fun english() {
        assertEquals("KakaoTalk이", eun("KakaoTalk"))
        assertEquals("KakaoTalk 2가", eun("KakaoTalk 2"))
        assertEquals("Instagram이", eun("Instagram"))
        assertEquals("Google이", eun("Google"))
        assertEquals("Chrome이", eun("Chrome"))
        assertEquals("LINE이", eun("LINE"))
        assertEquals("WhatsApp이", eun("WhatsApp"))
        assertEquals("Link가", eun("Link"))
        assertEquals("Mint Drive가", eun("Mint Drive"))
        assertEquals("Messenger가", eun("Messenger"))
        assertEquals("Daily Tasks가", eun("Daily Tasks"))
        assertEquals("X가", eun("X"))
        assertEquals("Discord가", eun("Discord"))
    }
    @Test fun unknown() = assertEquals("☆이(가)", eun("☆"))
}
