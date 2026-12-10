package kr.yeoreogae.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpaceBackupTest {
    private fun space(id: Long, pkg: String, n: Int, name: String? = null, icon: String? = null) =
        Space(id = id, userId = id.toInt(), packageName = pkg, number = n, appLabel = "App", customName = name, customIconPath = icon)

    @Test fun roundTrip() {
        val spaces = listOf(
            space(1, "com.kakao.talk", 1, "업무", icon = "/x.png").copy(colorTag = 3, locked = true, hoursDays = 62, hoursStart = 540, hoursEnd = 1080),
            space(2, "com.kakao.talk", 2).copy(notificationsEnabled = false),
        )
        val json = SpaceBackup.export(spaces, mapOf("example.com" to 1L, "gone.com" to 99L)) { byteArrayOf(1, 2, 3) }
        val b = SpaceBackup.parse(json)!!
        assertEquals(2, b.entries.size)
        val e1 = b.entries.first { it.number == 1 }
        assertEquals("업무", e1.customName)
        assertEquals(3, e1.colorTag)
        assertTrue(e1.locked)
        assertEquals(62, e1.hoursDays)
        assertEquals(listOf<Byte>(1, 2, 3), e1.icon!!.toList())
        assertNull(b.entries.first { it.number == 2 }.icon)
        assertEquals(false, b.entries.first { it.number == 2 }.notificationsEnabled)
        // 지운 공간을 가리키던 규칙은 내보내지 않는다
        assertEquals(listOf(SpaceBackup.Rule("example.com", "com.kakao.talk", 1)), b.rules)
    }

    @Test fun planMatchesByAppAndNumber() {
        val b = SpaceBackup.Backup(
            listOf(
                entry("com.kakao.talk", 1), entry("com.kakao.talk", 3), entry("com.missing.app", 1),
            ),
            emptyList(),
        )
        val p = SpaceBackup.plan(b, listOf(space(7, "com.kakao.talk", 1)), installed = { it == "com.kakao.talk" })
        assertEquals(7L, p.update.single().first.id)
        assertEquals(3, p.create.single().number)
        assertEquals("com.missing.app", p.skip.single().packageName)
    }

    @Test fun rejectsForeignOrBrokenFiles() {
        assertNull(SpaceBackup.parse("not json"))
        assertNull(SpaceBackup.parse("""{"format":"other","version":1}"""))
        assertNull(SpaceBackup.parse("""{"format":"yeoreogae-spaces","version":99}"""))
        val b = SpaceBackup.parse(
            """{"format":"yeoreogae-spaces","version":1,"spaces":[
              {"packageName":"../etc","number":1},
              {"packageName":"com.a.b","number":0},
              {"packageName":"com.a.b","number":2,"name":"${"x".repeat(80)}","color":999,"hoursDays":5000,"hoursStart":-3}
            ],"linkRules":[{"host":"bad host","packageName":"com.a.b","number":2}]}"""
        )
        assertNotNull(b)
        val e = b!!.entries.single()
        assertEquals(30, e.customName!!.length)
        assertNull(e.colorTag)
        assertEquals(127, e.hoursDays)
        assertEquals(0, e.hoursStart)
        assertTrue(b.rules.isEmpty())
    }

    @Test fun lockOnlyWhenDeviceSecure() {
        val e = entry("com.a.b", 1).copy(locked = true)
        assertEquals(false, SpaceBackup.applyTo(space(1, "com.a.b", 1), e, canLock = false).locked)
        assertEquals(true, SpaceBackup.applyTo(space(1, "com.a.b", 1), e, canLock = true).locked)
    }

    private fun entry(pkg: String, n: Int) = SpaceBackup.Entry(pkg, n, "App", null, null, true, false, 0, 540, 1080, null)
}

class SpaceBackupTogetherTest {
    @Test fun keepsSharedSpace() {
        val a = Space(id = 1, userId = 5, packageName = "com.kakao.talk", number = 1, appLabel = "K")
        val b = Space(id = 2, userId = 5, packageName = "net.daum.android.map", number = 1, appLabel = "M")
        val c = Space(id = 3, userId = 6, packageName = "com.kakao.talk", number = 2, appLabel = "K")
        val back = SpaceBackup.parse(SpaceBackup.export(listOf(a, b, c), emptyMap()) { null })!!
        assertEquals("com.kakao.talk" to 1, back.entries.first { it.packageName == "net.daum.android.map" }.with)
        assertNull(back.entries.first { it.number == 2 }.with)
        val plan = SpaceBackup.plan(back, emptyList()) { true }
        // 주인(카카오톡 1)을 먼저 만든다
        assertEquals("net.daum.android.map", plan.create.last().packageName)
    }
}
