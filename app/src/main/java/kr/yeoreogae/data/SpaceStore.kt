package kr.yeoreogae.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 공간 목록을 앱 내부 저장소(JSON)에 보관한다. 메인 프로세스 전용. */
class SpaceStore(private val context: Context) {
    private val file = AtomicFile(File(context.filesDir, "spaces.json"))
    /** 엔진(:black 프로세스)이 읽는 공간 이름·알림 설정 (engine/.../SpaceMeta.java) */
    private val metaFile = AtomicFile(File(context.filesDir, "space_meta.json"))
    private val _readFailed = MutableStateFlow(false)
    val readFailed = _readFailed.asStateFlow()
    private val _spaces = MutableStateFlow(load().orEmpty())
    val spaces: StateFlow<List<Space>> = _spaces.asStateFlow()
    private val _pendingSave = MutableStateFlow(false)
    val pendingSave = _pendingSave.asStateFlow()

    private fun load(): List<Space>? = try {
        // 한 번 읽지 못한 목록은 재시도 중 파일이 사라져도 새 설치로 취급하지 않는다.
        if (!_readFailed.value && !file.baseFile.exists() && !File(context.filesDir, "spaces.json.bak").exists()) {
            // 첫 설치에서는 빈 메타 파일만 있을 수 있다. 기존 공간 정보가 남아 있으면 복구를 기다린다.
            if (metaFile.baseFile.exists() || File(context.filesDir, "space_meta.json.bak").exists()) {
                val metadata = org.json.JSONObject(String(metaFile.readFully(), Charsets.UTF_8))
                check(metadata.length() == 0) { "Missing space list" }
            }
            emptyList()
        } else {
            Space.listFromJson(String(file.readFully(), Charsets.UTF_8))
        }
    } catch (e: Exception) {
        Log.e("SpaceStore", "load failed", e)
        _readFailed.value = true
        null
    }

    /** 목록을 못 읽은 상태에서 새 공간을 만들면 기존 공간 번호를 재사용할 수 있다. 원본을 먼저 다시 읽는다. */
    @Synchronized
    fun retryLoad(): Boolean {
        if (!_readFailed.value) return true
        val recovered = load() ?: return false
        _spaces.value = recovered
        _readFailed.value = false
        refreshMetadata()
        return true
    }

    private fun save(list: List<Space>, updateMeta: Boolean) {
        val out = file.startWrite()
        try {
            out.write(Space.listToJson(list).toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
        if (updateMeta) saveMeta(list)
    }

    private fun saveMeta(list: List<Space>) {
        val root = org.json.JSONObject()
        // 키: "userId:패키지" (한 공간에 앱이 여럿일 수 있음, D9). "userId" 는 그 공간에서 먼저 만든 것 (예전 엔진·모르는 패키지 대비)
        val first = list.sortedBy { it.id }.distinctBy { it.userId }.map { it.id }.toSet()
        list.forEach {
            val meta = org.json.JSONObject().apply {
                put("name", it.displayName)
                put("muted", !it.notificationsEnabled)
                // 최근 앱 화면 아이콘의 공간 번호·색 배지, 직접 고른 아이콘 (F5, engine TaskIconBadge)
                put("number", it.number)
                put("color", kr.yeoreogae.ui.theme.SpaceColors.argb(it.colorTag, it.number))
                it.customIconPath?.let { path -> put("icon", path) }
                // 알림 받는 시간 (D5): 엔진이 알림을 띄울 때 지금 시각으로 판단 (SpaceMeta.mutedNow)
                if (it.hoursDays != 0) {
                    put("hoursDays", it.hoursDays); put("hoursStart", it.hoursStart); put("hoursEnd", it.hoursEnd)
                }
                // 잠근 공간: 잠금 화면에는 내용 대신 이 문구 (BNotificationManagerService)
                if (it.locked) {
                    put("locked", true)
                    put("lockedText", context.getString(kr.yeoreogae.R.string.lock_notification_hidden))
                }
            }
            root.put("${it.userId}:${it.packageName}", meta)
            if (it.id in first) root.put(it.userId.toString(), meta)
        }
        val out = metaFile.startWrite()
        try {
            out.write(root.toString().toByteArray(Charsets.UTF_8))
            metaFile.finishWrite(out)
        } catch (e: Exception) {
            metaFile.failWrite(out)
            throw e
        }
    }

    init {
        if (!_readFailed.value) refreshMetadata()
    }

    private fun refreshMetadata() {
        try {
            saveMeta(_spaces.value)
        } catch (e: Exception) {
            Log.e("SpaceStore", "metadata write failed", e)
            _pendingSave.value = true
        }
    }

    /** 이전에 한 파일이라도 저장을 못 했다면 최근 사용 갱신 때도 두 파일 모두 복구한다. */
    private fun persist(list: List<Space>, updateMeta: Boolean): Boolean {
        try {
            save(list, updateMeta || _pendingSave.value)
            _pendingSave.value = false
        } catch (e: Exception) {
            Log.e("SpaceStore", "save failed", e)
            _pendingSave.value = true
        }
        return !_pendingSave.value
    }

    @Synchronized
    fun retrySave(): Boolean = !_pendingSave.value || persist(_spaces.value, updateMeta = true)

    @Synchronized
    private fun mutate(updateMeta: Boolean = true, block: (List<Space>) -> List<Space>) {
        if (_readFailed.value) return
        val next = block(_spaces.value)
        persist(next, updateMeta)
        _spaces.value = next
    }

    /** 최근 사용 시각은 엔진 메타에 없으므로 별도 파일을 다시 쓰지 않는다. */
    fun markUsed(id: Long, now: Long) = mutate(updateMeta = false) { list ->
        list.map { if (it.id == id) it.copy(lastUsedAt = now) else it }
    }

    fun get(id: Long): Space? = _spaces.value.firstOrNull { it.id == id }

    fun add(space: Space) = mutate { it + space }
    fun remove(id: Long) = mutate { list -> list.filterNot { it.id == id } }
    fun update(id: Long, f: (Space) -> Space) = mutate { list -> list.map { if (it.id == id) f(it) else it } }

    /** 아직 어느 공간도 쓰지 않는 가장 작은 엔진 userId */
    fun nextUserId(reserved: Set<Int> = emptySet()): Int {
        val used = _spaces.value.map { it.userId }.toSet() + reserved
        return generateSequence(0) { it + 1 }.first { it !in used }
    }

    /** 이 앱의 공간 중 비어 있는 가장 작은 번호 */
    fun nextNumber(packageName: String, reserved: Set<Int> = emptySet()): Int {
        val used = _spaces.value.filter { it.packageName == packageName }.map { it.number }.toSet() + reserved
        return generateSequence(1) { it + 1 }.first { it !in used }
    }

    /**
     * 새 공간 id. 지운 공간의 id 를 다시 쓰지 않는다 (지운 공간의 홈 화면 바로가기·광고 간격 기록이 새 공간에 붙지 않게)
     */
    @Synchronized
    fun nextId(): Long {
        val sp = context.getSharedPreferences("space_store", Context.MODE_PRIVATE)
        val id = maxOf(sp.getLong("lastId", 0L), _spaces.value.maxOfOrNull { it.id } ?: 0L) + 1
        sp.edit().putLong("lastId", id).apply()
        return id
    }
}
