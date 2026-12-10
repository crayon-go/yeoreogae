package kr.yeoreogae.support

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RedactTest {
    private fun hidden(input: String, secret: String) =
        assertFalse("'$secret' left in: ${Redact.line(input)}", Redact.line(input).contains(secret))

    @Test fun email() = hidden("login user=someone.test+1@example.co.kr ok", "someone.test")
    @Test fun phoneKr() {
        hidden("sms to 010-1234-5678", "1234-5678")
        hidden("tel:01012345678", "12345678")
        hidden("phone +82 10-1234-5678", "1234-5678")
    }
    @Test fun keyValue() {
        hidden("""{"access_token":"abcDEF123456xyz"}""", "abcDEF123456xyz")
        hidden("Cookie: sessionid=QWERTY987654", "QWERTY987654")
        hidden("password=hunter2hunter2", "hunter2")
    }
    @Test fun bearerAndJwt() {
        hidden("Authorization: Bearer abc.def.ghi1234567", "abc.def.ghi1234567")
        hidden("t=eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N", "eyJzdWIi")
    }
    @Test fun fcmToken() =
        hidden("token dX3kP9:APA91bH1x2y3z4a5b6c7d8e9f0g1h2i3j4k5l6m7n8o9p0q1r2s3t4", "APA91b")
    @Test fun urlQuery() = hidden("GET https://api.example.com/v1/me?uid=998877&sig=abc", "998877")

    @Test fun keepsUsefulLines() {
        val log = "12-10 11:22:40.609 29052 29052 E AndroidRuntime: at com.kakao.talk.activity.MainActivity.onCreate(MainActivity.java:123)"
        assertEquals(log, Redact.line(log))
        val fatal = "12-10 11:22:40.609  1234  1250 F libc    : Fatal signal 11 (SIGSEGV), code 1, fault addr 0x7f12345678 in tid 1250"
        assertEquals(fatal, Redact.line(fatal))
        val path = "/data/app/~~Ab12Cd34Ef56Gh78Ij90Kl==/com.mintchoco.yeoreogae-1/base.apk"
        assertEquals(path, Redact.line(path))
        val pkgPath = "/data/app/~~cMnD==/com.google.android.trichromelibrary_744208933-Ab12Cd34Ef56Gh78Ij90Kl==/TrichromeLibrary.apk"
        assertEquals(pkgPath, Redact.line(pkgPath))
    }
}
