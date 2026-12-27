package com.voicecloner.celebritycloner

import com.voicecloner.celebritycloner.ui.screens.onboarding.MAX_TEXT
import com.voicecloner.celebritycloner.ui.screens.onboarding.OnboardingStep
import com.voicecloner.celebritycloner.ui.screens.onboarding.OnboardingViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnboardingViewModelTest {
    private var finished = 0
    private fun vm(synth: suspend (String) -> String? = { "https://x/a.mp3" }) =
        OnboardingViewModel(synthesize = synth, onFinished = { finished++ }, minSynthMillis = 0)

    private val OnboardingViewModel.step get() = state.value.step

    @Test fun happyPathReachesPaywallAndFinishes() = runTest {
        val vm = vm()
        vm.start()
        assertEquals(OnboardingStep.Goal, vm.step)
        vm.selectGoal("fun")
        assertEquals(OnboardingStep.TryVoice, vm.step)
        assertEquals("fun", vm.state.value.goalId)
        vm.selectVoice(2)
        vm.generate()
        assertEquals(OnboardingStep.Result, vm.step)
        assertEquals("https://x/a.mp3", vm.state.value.audioUrl)
        vm.openPaywall()
        vm.selectPlan("monthly")
        assertEquals("monthly", vm.state.value.planId)
        vm.finish()
        assertEquals(1, finished)
    }

    @Test fun cloudFailureFallsBackToDevicePreview() = runTest {
        val vm = vm { error("no fish key") }
        vm.start(); vm.selectGoal("pro"); vm.generate()
        assertEquals(OnboardingStep.Result, vm.step)
        assertNull(vm.state.value.audioUrl)
    }

    @Test fun blankTextBlocksGenerate() = runTest {
        val vm = vm()
        vm.start(); vm.selectGoal("pro"); vm.updateText("   ")
        assertFalse(vm.state.value.canGenerate)
        vm.generate()
        assertEquals(OnboardingStep.TryVoice, vm.step)
    }

    @Test fun textIsCapped() {
        val vm = vm()
        vm.updateText("a".repeat(MAX_TEXT + 50))
        assertEquals(MAX_TEXT, vm.state.value.text.length)
    }

    @Test fun invalidVoiceAndPlanIgnored() {
        val vm = vm()
        vm.selectVoice(99); vm.selectPlan("lifetime")
        assertEquals(0, vm.state.value.voiceIndex)
        assertEquals("yearly", vm.state.value.planId)
    }

    @Test fun backDuringSynthesisDropsResult() = runTest {
        val gate = CompletableDeferred<String?>()
        val vm = vm { gate.await() }
        vm.start(); vm.selectGoal("fun")
        val job = launch { vm.generate() }
        testScheduler.runCurrent()
        assertEquals(OnboardingStep.Synthesizing, vm.step)
        assertTrue(vm.back())
        gate.complete("late")
        job.join()
        assertEquals(OnboardingStep.TryVoice, vm.step)
    }

    @Test fun backOrderAndExitOnWelcome() {
        val vm = vm()
        assertFalse(vm.back()) // Welcome: leave the app
        vm.start(); vm.selectGoal("fun")
        assertTrue(vm.back()); assertEquals(OnboardingStep.Goal, vm.step)
        assertTrue(vm.back()); assertEquals(OnboardingStep.Welcome, vm.step)
    }

    @Test fun progressIndicatorMatchesSteps() = runTest {
        val vm = vm()
        assertEquals(0, vm.state.value.progressIndex)
        vm.start(); assertEquals(1, vm.state.value.progressIndex)
        vm.selectGoal("fun"); assertEquals(2, vm.state.value.progressIndex)
        vm.generate(); assertEquals(4, vm.state.value.progressIndex)
        vm.openPaywall(); assertEquals(0, vm.state.value.progressIndex)
    }
}
