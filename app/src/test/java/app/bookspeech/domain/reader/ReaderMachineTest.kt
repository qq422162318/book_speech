package app.bookspeech.domain.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderMachineTest {

    private val playing = ReaderState(sentence = 10, playing = true)
    private val paused = ReaderState(sentence = 10, playing = false)

    // ── Ownership of position ─────────────────────────────────────────────────

    @Test
    fun `an advance to the same sentence is not worth a write`() {
        val (state, commands) = playing.on(ReaderEvent.PlaybackAdvanced(10))
        assertEquals(10, state.sentence)
        assertTrue("polling four times a second must not write four times", commands.isEmpty())
    }

    @Test
    fun `playback advance moves the reader and saves progress`() {
        val (state, commands) = playing.on(ReaderEvent.PlaybackAdvanced(11))
        assertEquals(11, state.sentence)
        assertEquals(listOf(ReaderCommand.SaveProgress(11)), commands)
    }

    @Test
    fun `playback advance is discarded while a finger is down`() {
        val scrubbing = playing.on(ReaderEvent.TouchDown).state
        val (state, commands) = scrubbing.on(ReaderEvent.PlaybackAdvanced(99))
        assertEquals("finger owns the position", scrubbing.sentence, state.sentence)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `scrolling only moves the reader while a finger is down`() {
        assertEquals(10, paused.on(ReaderEvent.Scrolled(40)).state.sentence)
        val scrubbing = paused.on(ReaderEvent.TouchDown).state
        assertEquals(40, scrubbing.on(ReaderEvent.Scrolled(40)).state.sentence)
    }

    // ── Scrubbing ─────────────────────────────────────────────────────────────

    @Test
    fun `touching the wheel pauses playback`() {
        val (state, commands) = playing.on(ReaderEvent.TouchDown)
        assertTrue(state.scrubbing)
        assertFalse("the button must honestly say paused", state.playing)
        assertEquals(listOf(ReaderCommand.Pause), commands)
    }

    @Test
    fun `releasing while listening goes on listening from the new place`() {
        val (state, commands) = playing
            .on(ReaderEvent.TouchDown).state
            .on(ReaderEvent.Scrolled(42)).state
            .on(ReaderEvent.TouchUp)
        assertEquals(42, state.sentence)
        assertFalse(state.scrubbing)
        assertTrue("moving is not a request to stop", state.playing)
        assertEquals(
            listOf(ReaderCommand.SeekTo(42), ReaderCommand.SaveProgress(42), ReaderCommand.Play),
            commands,
        )
    }

    @Test
    fun `a second finger neither pauses twice nor forgets to resume`() {
        val down = playing.on(ReaderEvent.TouchDown).state
        val (again, commands) = down.on(ReaderEvent.TouchDown)
        assertTrue(commands.isEmpty())
        assertTrue(again.on(ReaderEvent.TouchUp).state.playing)
    }

    @Test
    fun `a stray release without a touch does nothing`() {
        assertTrue(playing.on(ReaderEvent.TouchUp).commands.isEmpty())
    }

    @Test
    fun `scrubbing while already paused does not start playback`() {
        val (state, commands) = paused
            .on(ReaderEvent.TouchDown).state
            .on(ReaderEvent.Scrolled(7)).state
            .on(ReaderEvent.TouchUp)
        assertFalse(state.playing)
        assertEquals(7, state.sentence)
        assertFalse(ReaderCommand.Play in commands)
    }

    // ── Transport ─────────────────────────────────────────────────────────────

    @Test
    fun `play resumes from wherever the reader left the wheel`() {
        val (landed, moved) = paused
            .on(ReaderEvent.TouchDown).state
            .on(ReaderEvent.Scrolled(55)).state
            .on(ReaderEvent.TouchUp)
        assertTrue("the player is moved as the finger lifts", ReaderCommand.SeekTo(55) in moved)
        val (state, commands) = landed.on(ReaderEvent.PlayPause)
        assertTrue(state.playing)
        assertEquals(listOf(ReaderCommand.Play), commands)
    }

    @Test
    fun `a pause is taken up where it was left, not from the top of the paragraph`() {
        val commands = playing.on(ReaderEvent.PlayPause).state.on(ReaderEvent.PlayPause).commands
        assertEquals(listOf(ReaderCommand.Play), commands)
    }

    @Test
    fun `pause stops without moving`() {
        val (state, commands) = playing.on(ReaderEvent.PlayPause)
        assertFalse(state.playing)
        assertEquals(10, state.sentence)
        assertEquals(listOf(ReaderCommand.Pause), commands)
    }

    @Test
    fun `tapping a sentence reads from it, even when paused`() {
        val (state, commands) = paused.on(ReaderEvent.Tap(3))
        assertEquals(3, state.sentence)
        assertTrue(state.playing)
        assertEquals(
            listOf(ReaderCommand.SeekTo(3), ReaderCommand.SaveProgress(3), ReaderCommand.Play),
            commands,
        )
    }

    @Test
    fun `a tap never moves the position out from under a finger`() {
        val scrubbing = playing.on(ReaderEvent.TouchDown).state
        val (state, commands) = scrubbing.on(ReaderEvent.Tap(3))
        assertEquals(scrubbing, state)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `a pause from outside the app is reflected without a command back`() {
        val (state, commands) = playing.on(ReaderEvent.PlayerToggled(false))
        assertFalse(state.playing)
        assertTrue("the player already paused itself", commands.isEmpty())
    }

    @Test
    fun `a play from outside never starts audio under a finger`() {
        val scrubbing = paused.on(ReaderEvent.TouchDown).state
        assertFalse(scrubbing.on(ReaderEvent.PlayerToggled(true)).state.playing)
    }

    // ── Chapter boundaries ────────────────────────────────────────────────────

    @Test
    fun `chapter end asks for the next one`() {
        val (state, commands) = playing.on(ReaderEvent.ChapterEnded)
        assertFalse(state.playing)
        assertEquals(listOf(ReaderCommand.NextChapter(play = true)), commands)
    }

    @Test
    fun `loading a chapter resets every transient flag`() {
        val messy = ReaderState(sentence = 3, playing = true, scrubbing = true)
        val (state, commands) = messy.on(ReaderEvent.ChapterLoaded(sentence = 8))
        assertEquals(ReaderState(sentence = 8, playing = false, scrubbing = false), state)
        assertTrue(commands.isEmpty())
    }

    // ── Buttons that move the position ────────────────────────────────────────

    @Test
    fun `a jump seeks and saves without touching playback`() {
        val (state, commands) = playing.on(ReaderEvent.Jump(0))
        assertEquals(0, state.sentence)
        assertTrue("a button press is not a reason to stop listening", state.playing)
        assertEquals(listOf(ReaderCommand.SeekTo(0), ReaderCommand.SaveProgress(0)), commands)
    }

    @Test
    fun `a jump never moves the position out from under a finger`() {
        val scrubbing = playing.on(ReaderEvent.TouchDown).state
        val (state, commands) = scrubbing.on(ReaderEvent.Jump(0))
        assertEquals(scrubbing.sentence, state.sentence)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `listening carries across a chapter boundary`() {
        val ended = playing.on(ReaderEvent.ChapterEnded)
        assertEquals(listOf(ReaderCommand.NextChapter(play = true)), ended.commands)
        // Loading is what issues the audio; `playing` is the instruction it reads.
        assertTrue(ended.state.on(ReaderEvent.ChapterLoaded(0, autoPlay = true)).state.playing)
    }

    @Test
    fun `opening a chapter by hand starts paused at the saved sentence`() {
        val (state, commands) = playing.on(ReaderEvent.ChapterLoaded(7))
        assertEquals(7, state.sentence)
        assertFalse(state.playing)
        assertFalse(state.scrubbing)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `play pressed under a finger plays when the finger lifts`() {
        val held = paused.on(ReaderEvent.TouchDown).state
        val (pressed, none) = held.on(ReaderEvent.PlayPause)
        assertFalse(pressed.playing)
        assertTrue(none.isEmpty())
        assertTrue(pressed.on(ReaderEvent.TouchUp).state.playing)
    }

    // ── Sleep timer ───────────────────────────────────────────────────────────

    @Test
    fun `the sleep timer stops a voice that was only waiting to go on`() {
        val dragging = playing.on(ReaderEvent.TouchDown).state.on(ReaderEvent.SleepReached).state
        val (lifted, commands) = dragging.on(ReaderEvent.TouchUp)
        assertFalse(lifted.playing)
        assertFalse(ReaderCommand.Play in commands)
    }

    @Test
    fun `the sleep timer lets the paragraph finish, then stops at the next`() {
        val (last, now) = playing.on(ReaderEvent.SleepReached)
        assertTrue(last.playing)
        assertTrue(now.isEmpty())

        val next = playing.sentence + 5
        val (stopped, commands) = last.on(ReaderEvent.PlaybackAdvanced(next))
        assertFalse(stopped.playing)
        assertEquals(next, stopped.sentence)
        assertEquals(listOf(ReaderCommand.Pause, ReaderCommand.SaveProgress(next)), commands)
        // Pressed again it reads on as ever: the timer has had its say.
        assertTrue(stopped.on(ReaderEvent.PlayPause).state.on(ReaderEvent.PlaybackAdvanced(next + 5)).state.playing)
    }

    @Test
    fun `run out in a chapter's last paragraph, the timer opens the next chapter in silence`() {
        val last = playing.on(ReaderEvent.SleepReached).state
        assertEquals(listOf(ReaderCommand.NextChapter(play = false)), last.on(ReaderEvent.ChapterEnded).commands)
    }

    @Test
    fun `after the timer any stop is the last, and any fresh start is a fresh start`() {
        val last = playing.on(ReaderEvent.SleepReached).state
        assertFalse(last.on(ReaderEvent.TouchDown).state.on(ReaderEvent.TouchUp).state.playing)

        for (awake in listOf(ReaderEvent.Tap(3), ReaderEvent.SleepChanged)) {
            assertTrue("$awake", last.on(awake).state.on(ReaderEvent.PlaybackAdvanced(99)).state.playing)
        }
        // Skipping from the lock screen moves on; the paragraph skipped to is then the last.
        val skipped = last.on(ReaderEvent.PlaybackAdvanced(50, skipped = true)).state
        assertTrue(skipped.playing)
        assertFalse(skipped.on(ReaderEvent.PlaybackAdvanced(55)).state.playing)
    }

    @Test
    fun `a chapter running out just as a finger lands stays under the finger`() {
        val (state, commands) = playing.on(ReaderEvent.TouchDown).state.on(ReaderEvent.ChapterEnded)
        assertTrue(state.scrubbing)
        assertTrue(commands.isEmpty())
    }

    // ── One thing open ────────────────────────────────────────────────────────

    @Test
    fun `another button takes the place of what is open`() {
        val settings = playing.on(ReaderEvent.Toggle(Drawer.Settings)).state
        assertTrue("a voice is tried while listening", settings.playing)
        val chapters = settings.on(ReaderEvent.Toggle(Drawer.Chapters)).state
        assertEquals(Drawer.Chapters, chapters.open)
        val back = chapters.on(ReaderEvent.Toggle(Drawer.Settings)).state
        assertEquals(Drawer.Settings, back.open)
    }

    @Test
    fun `loading a chapter leaves the settings open`() {
        val settings = playing.on(ReaderEvent.Toggle(Drawer.Settings)).state
        assertEquals(Drawer.Settings, settings.on(ReaderEvent.ChapterLoaded(10, autoPlay = true)).state.open)
    }

    // ── Every state, every event ──────────────────────────────────────────────

    @Test
    fun `the rules hold for every event from every state`() {
        val states = buildList {
            for (playing in listOf(false, true)) for (scrubbing in listOf(false, true))
                for (resume in listOf(false, true)) for (open in listOf(null) + Drawer.entries)
                for (lastParagraph in listOf(false, true)) {
                    // Only the states the rules themselves allow.
                    if (scrubbing && playing) continue
                    if (resume && !scrubbing) continue
                    if (lastParagraph && !playing) continue
                    add(ReaderState(10, playing, scrubbing, resume, open, lastParagraph))
                }
        }
        val events = listOf(
            ReaderEvent.PlaybackAdvanced(10), ReaderEvent.PlaybackAdvanced(11),
            ReaderEvent.PlaybackAdvanced(11, skipped = true), ReaderEvent.SleepChanged,
            ReaderEvent.TouchDown, ReaderEvent.Scrolled(20), ReaderEvent.TouchUp,
            ReaderEvent.Jump(5), ReaderEvent.Tap(5), ReaderEvent.PlayPause,
            ReaderEvent.Toggle(Drawer.Chapters), ReaderEvent.Toggle(Drawer.Settings), ReaderEvent.Close,
            ReaderEvent.ChapterEnded,
            ReaderEvent.PlayerToggled(true), ReaderEvent.PlayerToggled(false),
            ReaderEvent.SleepReached, ReaderEvent.ChapterLoaded(0, false), ReaderEvent.ChapterLoaded(0, true),
        )
        for (before in states) for (event in events) {
            val (after, commands) = before.on(event)
            val case = "$before + $event -> $after $commands"
            assertFalse("voice under a finger: $case", after.scrubbing && after.playing)
            assertFalse("resume with nothing to wait for: $case", after.resume && !after.scrubbing)
            assertFalse("a last paragraph nobody is reading: $case", after.lastParagraph && !after.playing)
            if (ReaderCommand.Play in commands) assertTrue("play without playing: $case", after.playing)
            if (ReaderCommand.Pause in commands) assertFalse("pause while playing: $case", after.playing)
            // One thing open: its button closes it, any other takes its place.
            if (event is ReaderEvent.Toggle) {
                assertEquals("its button: $case", event.drawer.takeIf { it != before.open }, after.open)
            }
            val hand = event is ReaderEvent.Close || event is ReaderEvent.Tap || event is ReaderEvent.Jump ||
                event == ReaderEvent.TouchDown
            if (hand && !before.scrubbing) assertEquals("left open: $case", null, after.open)
            // Nothing else touches the drawers, the voice least of all.
            if (!hand && event !is ReaderEvent.Toggle) {
                assertEquals("closed unasked: $case", before.open, after.open)
            }
            if (event == ReaderEvent.TouchDown && !before.lastParagraph) {
                assertEquals("a finger only holds the voice: $case", before.listening, after.listening)
            }
        }
    }

    // ── Invariant ─────────────────────────────────────────────────────────────

    @Test
    fun `only a finger, the player or a button ever moves the position`() {
        val scrubbing = paused.on(ReaderEvent.TouchDown).state
        assertEquals(1, paused.on(ReaderEvent.PlaybackAdvanced(1)).state.sentence)
        assertEquals(1, scrubbing.on(ReaderEvent.Scrolled(1)).state.sentence)
        assertEquals(1, paused.on(ReaderEvent.Jump(1)).state.sentence)
        assertEquals(1, paused.on(ReaderEvent.Tap(1)).state.sentence)
        assertEquals(1, paused.on(ReaderEvent.ChapterLoaded(1)).state.sentence)

        listOf(
            ReaderEvent.TouchDown,
            ReaderEvent.TouchUp,
            ReaderEvent.PlayPause,
            ReaderEvent.ChapterEnded,
            ReaderEvent.PlayerToggled(true),
            ReaderEvent.SleepReached,
        ).forEach {
            assertEquals("$it must not move the position", 10, paused.on(it).state.sentence)
        }
    }
}
