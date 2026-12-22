package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import java.lang.ref.WeakReference
import java.util.IdentityHashMap
import net.minecraft.client.gui.components.debug.DebugEntryFps
//? if >= 26.4 {
import java.util.function.Consumer
import net.minecraft.client.gui.components.debug.DebugCustomRenderer
import net.minecraft.client.gui.components.debug.DebugFact
import net.minecraft.client.gui.components.debug.DebugGroup
import net.minecraft.network.chat.Component
//?}
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer
import net.minecraft.client.gui.components.debug.DebugScreenEntry
//? if < 26.4
//import net.minecraft.resources.Identifier

// Ported from Argentum with permission from rdh
object DebugEntryCache {
    private val INTERVAL_NANOS = Integer.getInteger("polydium.debugEntryCacheMs", 250) * 1_000_000L

    private val RECORDINGS = IdentityHashMap<DebugScreenEntry, Recording>()

    @JvmStatic fun cacheable(entry: DebugScreenEntry): Boolean = entry !is DebugEntryFps && entry.javaClass.name.startsWith("net.minecraft.")

    @JvmStatic fun replay(entry: DebugScreenEntry, displayer: DebugScreenDisplayer, level: Any?, clientChunk: Any?, serverChunk: Any?, now: Long): Boolean = replay(entry, displayer, level, clientChunk, serverChunk, now, INTERVAL_NANOS)

    @JvmStatic fun replay(entry: DebugScreenEntry, displayer: DebugScreenDisplayer, level: Any?, clientChunk: Any?, serverChunk: Any?, now: Long, interval: Long): Boolean {
        val recording = RECORDINGS[entry]
        if (recording == null || recording.live || now - recording.at >= interval
            || !recording.level.refersTo(level) || !recording.clientChunk.refersTo(clientChunk) || !recording.serverChunk.refersTo(serverChunk)) {
            return false
        }
        recording.replay(displayer)
        return true
    }

    @JvmStatic fun recorder(entry: DebugScreenEntry, displayer: DebugScreenDisplayer, level: Any?, clientChunk: Any?, serverChunk: Any?, now: Long): DebugScreenDisplayer {
        val recording = Recording(displayer, level, clientChunk, serverChunk, now)
        RECORDINGS.put(entry, recording)
        return recording
    }

    @JvmStatic fun finish(recorder: DebugScreenDisplayer) {
        (recorder as Recording).target = null
    }

    private class Recording(@JvmField var target: DebugScreenDisplayer?, level: Any?, clientChunk: Any?, serverChunk: Any?, @JvmField val at: Long) : DebugScreenDisplayer {
        private val lines: MutableList<Any> = ArrayList()

        @JvmField val level = WeakReference(level)

        @JvmField val clientChunk = WeakReference(clientChunk)

        @JvmField val serverChunk = WeakReference(serverChunk)

        @JvmField var live = false

        override fun addPriorityLine(line: String) {
            this.lines.add(PRIORITY)
            this.lines.add(line)
            this.target?.addPriorityLine(line)
        }

        //? if >= 26.4 {
        override fun addToGroup(group: DebugGroup, lines: Collection<String>) {
            val copy = java.util.List.copyOf(lines)
            this.lines.add(group)
            this.lines.add(copy)
            this.target?.addToGroup(group, copy)
        }

        override fun addToGroup(group: DebugGroup, line: String) {
            this.lines.add(group)
            this.lines.add(line)
            this.target?.addToGroup(group, line)
        }

        override fun addFactToGroup(group: DebugGroup, name: String, builder: Consumer<DebugFact>) {
            val built = DebugFact()
            builder.accept(built)
            val fact = Fact(name, built.result())
            this.lines.add(group)
            this.lines.add(fact)
            this.target?.addFactToGroup(group, name, fact::fill)
        }

        override fun addToGroup(group: DebugGroup, renderer: DebugCustomRenderer) {
            this.live = true
            this.target?.addToGroup(group, renderer)
        }

        // the only other values recorded are the List<String> copies from addToGroup
        fun replay(displayer: DebugScreenDisplayer) {
            var i = 0
            val size = this.lines.size
            while (i < size) {
                val kind = this.lines[i]
                val value = this.lines[i + 1]
                if (kind === PRIORITY) {
                    displayer.addPriorityLine(value.uncheckedCast<String>())
                } else if (value is String) {
                    displayer.addToGroup(kind.uncheckedCast<DebugGroup>(), value)
                } else if (value is Fact) {
                    displayer.addFactToGroup(kind.uncheckedCast<DebugGroup>(), value.name, value::fill)
                } else {
                    displayer.addToGroup(kind.uncheckedCast<DebugGroup>(), value.uncheckedCast<Collection<String>>())
                }
                i += 2
            }
        }

        @JvmRecord private data class Fact(val name: String, val result: Component) {
            fun fill(fact: DebugFact) {
                fact.text(this.result)
            }
        }
        //?} else {
        /*
        override fun addLine(line: String) {
            this.lines.add(REGULAR)
            this.lines.add(line)
            this.target?.addLine(line)
        }

        override fun addToGroup(group: Identifier, lines: Collection<String>) {
            this.lines.add(group)
            this.lines.add(java.util.List.copyOf(lines))
            this.target?.addToGroup(group, lines)
        }

        override fun addToGroup(group: Identifier, line: String) {
            this.lines.add(group)
            this.lines.add(line)
            this.target?.addToGroup(group, line)
        }

        // the recorded entries keep the types they were added with
        fun replay(displayer: DebugScreenDisplayer) {
            var i = 0
            val size = this.lines.size
            while (i < size) {
                val kind = this.lines[i]
                val value = this.lines[i + 1]
                if (kind === PRIORITY) {
                    displayer.addPriorityLine(value.uncheckedCast<String>())
                } else if (kind === REGULAR) {
                    displayer.addLine(value.uncheckedCast<String>())
                } else if (value is String) {
                    displayer.addToGroup(kind.uncheckedCast<Identifier>(), value)
                } else {
                    displayer.addToGroup(kind.uncheckedCast<Identifier>(), value.uncheckedCast<Collection<String>>())
                }
                i += 2
            }
        }
        *///?}

        companion object {
            private val PRIORITY = Any()

            //? if < 26.4
            //private val REGULAR = Any()
        }
    }
}
//?}
