package com.voicecloner.celebritycloner

import com.voicecloner.celebritycloner.data.repository.CreditRepository
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.data.repository.VoiceRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.MAX_TTS_CHARS
import com.voicecloner.celebritycloner.domain.TtsDraft
import com.voicecloner.celebritycloner.platform.AudioRecorder
import com.voicecloner.celebritycloner.ui.screens.CLONE_MAX_SECONDS
import com.voicecloner.celebritycloner.ui.screens.CLONE_MIN_SECONDS
import com.voicecloner.celebritycloner.ui.screens.ClonePhase
import com.voicecloner.celebritycloner.ui.screens.CloneViewModel
import com.voicecloner.celebritycloner.ui.screens.TtsViewModel
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class M2ViewModelTest {
    private val voicesJson = """[{"id":1,"type":"celebrity","name":"Nova"},{"id":2,"type":"celebrity","name":"Orion"}]"""

    // ---------------- TTS ----------------
    private fun TestScope.tts(requests: MutableList<HttpRequestData> = mutableListOf(), ttsStatus: HttpStatusCode = HttpStatusCode.OK, draft: TtsDraft = TtsDraft()): TtsViewModel {
        val api = testApi(requests) { req ->
            when {
                req.path.endsWith("/voices") -> jsonReply(if (req.url.parameters["type"] == "eq.celebrity") voicesJson else "[]")
                req.path.endsWith("/tts") ->
                    if (ttsStatus == HttpStatusCode.OK) jsonReply("""{"jobId":"j1","audioUrl":"http://x/j1.mp3"}""")
                    else jsonReply("""{"error":"insufficient_credits"}""", ttsStatus)
                req.path.endsWith("/calculate-cost") -> jsonReply("""{"characterCount":5,"creditCost":1}""")
                else -> jsonReply("[]")
            }
        }
        return TtsViewModel(VoiceRepository(api, MemoryStore()), CreditRepository(api), JobRepository(api), draft, this)
    }

    @Test fun ttsSelectsFirstVoiceAndGenerates() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val vm = tts(requests)
        vm.loadVoices()
        assertEquals(1L, vm.state.value.selectedVoiceId)
        vm.onTextChange("Hello", 5)
        vm.setSpeed(1.5f); vm.setFormat("wav")
        vm.generate()?.join()
        assertEquals("http://x/j1.mp3", vm.state.value.result?.audioUrl)
        assertFalse(vm.state.value.generating)
        assertEquals(1, requests.count { it.path.endsWith("/tts") })
    }

    @Test fun ttsDraftVoiceWins() = runTest {
        val vm = tts(draft = TtsDraft().apply { pendingVoiceId = 2 })
        vm.loadVoices()
        assertEquals(2L, vm.state.value.selectedVoiceId)
    }

    @Test fun ttsBlankTextAndDoubleTapAreGuarded() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val vm = tts(requests)
        vm.loadVoices()
        vm.onTextChange("   ", 3)
        assertFalse(vm.state.value.canGenerate)
        vm.generate()
        vm.onTextChange("Hi", 2)
        val job = vm.generate(); assertNull(vm.generate()) // second tap while generating
        job?.join()
        assertEquals(1, requests.count { it.path.endsWith("/tts") })
    }

    @Test fun ttsInsufficientCreditsShowsPrompt() = runTest {
        val vm = tts(ttsStatus = HttpStatusCode.PaymentRequired)
        vm.loadVoices(); vm.onTextChange("Hi", 2); vm.generate()?.join()
        assertTrue(vm.state.value.insufficientCredits)
        assertNull(vm.state.value.error)
    }

    @Test fun ttsTypingPastLimitIsCutWithNotice() = runTest {
        val vm = tts()
        vm.onTextChange("x".repeat(MAX_TTS_CHARS + 20), MAX_TTS_CHARS + 20)
        assertEquals(MAX_TTS_CHARS, vm.state.value.text.length)
        assertTrue(vm.state.value.notice != null)
    }

    @Test fun ttsPasteAndEmotionInsertAtCursor() = runTest {
        val vm = tts()
        vm.onTextChange("Hello world", 5)
        vm.paste(",")
        assertEquals("Hello, world", vm.state.value.text)
        vm.addEmotion("happy")
        assertEquals("Hello, (happy) world", vm.state.value.text)
        vm.paste(null)
        assertEquals("Clipboard is empty.", vm.state.value.notice)
    }

    @Test fun ttsSpeedIsClamped() = runTest {
        val vm = tts()
        vm.setSpeed(5f); assertEquals(2f, vm.state.value.speed)
        vm.setSpeed(0.1f); assertEquals(0.5f, vm.state.value.speed)
    }

    // ---------------- Clone ----------------
    private class FakeRecorder(var startOk: Boolean = true, var audio: String? = "UklGRg==") : AudioRecorder {
        var interrupt: (() -> Unit)? = null
        var cancelled = 0
        override fun start(onInterrupted: () -> Unit): Boolean { interrupt = onInterrupted; return startOk }
        override fun stop(): String? = audio
        override fun cancel() { cancelled++ }
    }

    private fun TestScope.clone(recorder: FakeRecorder, status: HttpStatusCode = HttpStatusCode.OK, requests: MutableList<HttpRequestData> = mutableListOf()): CloneViewModel {
        val api = testApi(requests) {
            if (status == HttpStatusCode.OK) jsonReply("""{"jobId":"j","voiceId":42}""") else jsonReply("""{"error":"insufficient_credits"}""", status)
        }
        return CloneViewModel(JobRepository(api), this, recorder)
    }

    private fun CloneViewModel.record(seconds: Int) { startRecording(); repeat(seconds) { tick() } }

    @Test fun cloneHappyPath() = runTest {
        val vm = clone(FakeRecorder())
        vm.record(CLONE_MIN_SECONDS); vm.stopRecording()
        assertEquals(ClonePhase.Recorded, vm.state.value.phase)
        assertFalse(vm.state.value.canSubmit) // name + consent missing
        vm.setName("Me"); vm.setConsent(true)
        vm.submit()?.join()
        assertEquals(ClonePhase.Done, vm.state.value.phase)
        assertEquals(42L, vm.state.value.voiceId)
    }

    @Test fun cloneTooShortIsRejected() = runTest {
        val rec = FakeRecorder()
        val vm = clone(rec)
        vm.record(CLONE_MIN_SECONDS - 1); vm.stopRecording()
        assertEquals(ClonePhase.Idle, vm.state.value.phase)
        assertEquals(1, rec.cancelled)
        assertTrue(vm.state.value.error!!.contains("$CLONE_MIN_SECONDS"))
    }

    @Test fun cloneAutoStopsAtMax() = runTest {
        val vm = clone(FakeRecorder())
        vm.record(CLONE_MAX_SECONDS + 5)
        assertEquals(ClonePhase.Recorded, vm.state.value.phase)
        assertEquals(CLONE_MAX_SECONDS, vm.state.value.seconds)
    }

    @Test fun cloneMicUnavailable() = runTest {
        val vm = clone(FakeRecorder(startOk = false))
        vm.startRecording()
        assertEquals(ClonePhase.Idle, vm.state.value.phase)
        assertTrue(vm.state.value.error!!.contains("microphone"))
    }

    @Test fun cloneInterruptedKeepsLongEnoughTake() = runTest {
        val rec = FakeRecorder()
        val vm = clone(rec)
        vm.record(CLONE_MIN_SECONDS + 2)
        rec.interrupt!!()
        assertEquals(ClonePhase.Recorded, vm.state.value.phase)
        assertTrue(vm.state.value.error!!.contains("interrupted"))
    }

    @Test fun cloneInterruptedShortTakeIsDropped() = runTest {
        val rec = FakeRecorder()
        val vm = clone(rec)
        vm.record(3)
        rec.interrupt!!()
        assertEquals(ClonePhase.Idle, vm.state.value.phase)
    }

    @Test fun cloneLeavingScreenCancels() = runTest {
        val rec = FakeRecorder()
        val vm = clone(rec)
        vm.record(5); vm.cancelRecording()
        assertEquals(ClonePhase.Idle, vm.state.value.phase); assertEquals(1, rec.cancelled)
    }

    @Test fun cloneInsufficientCredits() = runTest {
        val vm = clone(FakeRecorder(), HttpStatusCode.PaymentRequired)
        vm.record(CLONE_MIN_SECONDS); vm.stopRecording(); vm.setName("Me"); vm.setConsent(true); vm.submit()?.join()
        assertTrue(vm.state.value.insufficientCredits)
        assertEquals(ClonePhase.Recorded, vm.state.value.phase) // recording kept so they can retry after topping up
    }

    @Test fun cloneDoubleSubmitSendsOnce() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val vm = clone(FakeRecorder(), requests = requests)
        vm.record(CLONE_MIN_SECONDS); vm.stopRecording(); vm.setName("Me"); vm.setConsent(true)
        val job = vm.submit()
        assertNull(vm.submit()) // second tap while uploading
        job?.join()
        assertEquals(1, requests.size)
    }

    // ---------------- Voice cache ----------------
    @Test fun voiceCatalogServedFromCacheWhenOffline() = runTest {
        var online = true
        val store = MemoryStore()
        val api = testApi { if (online) jsonReply(voicesJson) else error("offline") }
        val repo = VoiceRepository(api, store)
        assertIs<ApiResult.Success<*>>(repo.celebrities())
        online = false
        val cached = repo.celebrities()
        assertIs<ApiResult.Success<List<*>>>(cached)
        assertEquals(2, cached.data.size)
        // A search is never answered from the cache.
        assertIs<ApiResult.Error>(repo.celebrities(com.voicecloner.celebritycloner.data.remote.models.CelebrityListRequest(search = "x")))
    }
}
