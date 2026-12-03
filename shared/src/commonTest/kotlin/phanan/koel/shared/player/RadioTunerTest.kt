package phanan.koel.shared.player

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.support.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class RadioTunerTest {
    private var nowPlaying: String? = "First Song"
    private val polledStations = mutableListOf<String>()
    private var changeCount = 0

    private fun TestScope.tuner() = RadioTuner(
        backgroundScope,
        nowPlaying = { station -> polledStations += station.id; nowPlaying },
        onChange = { changeCount++ },
    )

    private fun station(id: String) =
        KoelJson.decodeFromJsonElement(RadioStation.serializer(), Fixtures.radioStation(id, "Station $id", "https://stream.example.com/$id"))

    @Test
    fun anUnchangedTitleIsNotAChange() = runTest {
        val tuner = tuner()
        val station = station("r1")
        tuner.tuneTo(station)
        tuner.startPolling(station)

        advanceTimeBy(2.seconds + 15.seconds + 1.seconds / 10)

        assertEquals(2, polledStations.size)
        assertEquals(1, changeCount)
    }
}
