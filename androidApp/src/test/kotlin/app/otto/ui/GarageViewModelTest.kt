package app.otto.ui

import app.otto.car3d.carZip
import app.otto.garage.AdapterRadio
import app.otto.garage.CarDeletion
import app.otto.garage.CarForm
import app.otto.garage.CarLeftover
import app.otto.garage.CarWatch
import app.otto.garage.Connection
import app.otto.garage.DriveBook
import app.otto.garage.DriveSample
import app.otto.garage.GarageStore
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.RecordedDrive
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.garage.SelectedCar
import app.otto.garage.SetAside
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerSource
import app.otto.model.PrintedSheet
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.ByteLink
import app.otto.obd.LivePid
import app.otto.storage.Car3dFile
import app.otto.storage.Car3dFolder
import app.otto.storage.CarPhotoFolder
import app.otto.storage.CarWalkFolder
import app.otto.storage.DriveFolder
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.walk.takeAPhoto
import app.otto.walk.walkShot
import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@OptIn(ExperimentalCoroutinesApi::class)
class GarageViewModelTest {
    private val main = StandardTestDispatcher()
    private val gti = CarId("gti")
    private val file = Text()
    private val saved = SavedGarage(GarageStore(file, SetAside { }))
    private var forgets = true
    private val forgotten = mutableListOf<CarId>()
    private val photoFolder = CarPhotoFolder(createTempDirectory("files").toFile(), main)
    private val car3d = Car3dFolder(createTempDirectory("files").toFile(), main)
    private val walkFiles = createTempDirectory("files").toFile()
    private val carWalks = CarWalkFolder(walkFiles, File(walkFiles, "zips"), main)
    private val drives = DriveBook(DriveFolder(createTempDirectory("files").toFile(), main))
    private val photo = Photo(byteArrayOf(1, 2, 3), PhotoType.Jpeg)

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private suspend fun TestScope.viewModelWithTheGti(): GarageViewModel {
        saved.update { it.add(gti, "GTI") }
        val watch = CarWatch(
            backgroundScope, NoRadio, saved, SavedHold(Text()), MutableStateFlow(true), appShown = flowOf(false), callUp = flowOf(false),
            now = { Instant.DISTANT_PAST }, time = testScheduler.timeSource, newId = { CarId("new") }, decoder = { error("no VIN is decoded here") },
            drives = drives,
        )
        val files = mapOf<CarLeftover, suspend (CarId) -> Unit>(CarLeftover.Photo to photoFolder::remove, CarLeftover.Model3d to car3d::remove, CarLeftover.Walk to carWalks::remove)
        return GarageViewModel(saved, watch, photoFolder, CarDeletion(saved, drives, { car -> forgets.also { forgotten += car } }, files)).also { runCurrent() }
    }

    @Test
    fun aBuildSheetIsSavedWithTheCarAndCanBeRemoved() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.saveBuildSheet(gti, PrintedSheet(bmwSheet.options))
        advanceUntilIdle()
        assertEquals(bmwSheet.options, saved.garage.value?.car(gti)?.buildSheet?.options)
        viewModel.removeBuildSheet(gti)
        advanceUntilIdle()
        assertNull(assertNotNull(saved.garage.value?.car(gti)).buildSheet)
    }

    @Test
    fun deletingACarForgetsWhatOttoLearnedAboutItAndShowsNoNotice() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.delete(gti)
        runCurrent()
        assertEquals(listOf(gti), forgotten)
        assertNull(saved.garage.value?.car(gti))
        assertNull(viewModel.memoryNotForgotten.value)
    }

    @Test
    fun deletingACarDeletesItsDrivesAndKeepsTheOthers() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val corolla = CarId("corolla")
        val morning = Instant.parse("2026-12-17T08:00:00Z")
        listOf(gti, corolla).forEach { car -> drives.save(RecordedDrive(car, morning, morning, mapOf(LivePid.VehicleSpeed to listOf(DriveSample(0, 40.0))), emptyList())) }
        runCurrent()
        viewModel.delete(gti)
        runCurrent()
        assertEquals(emptyList(), drives.startTimes(gti))
        assertEquals(1, drives.startTimes(corolla).size)
    }

    @Test
    fun aCarWhoseMemoriesCannotBeForgottenIsStillDeletedAndSaysSo() = runTest(main) {
        forgets = false
        val viewModel = viewModelWithTheGti()
        viewModel.delete(gti)
        runCurrent()
        assertNull(saved.garage.value?.car(gti))
        val shown = assertNotNull(viewModel.memoryNotForgotten.value)
        viewModel.memoryNoticeGone(shown)
        assertNull(viewModel.memoryNotForgotten.value)
    }

    @Test
    fun aCarAddedByHandIsSavedThenAnnouncedOnce() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val form = CarForm(name = "", vin = "", make = "Toyota", model = "Corolla", year = "2018", engine = "", fuel = null, odometer = "16093")
        viewModel.addByHand(form, Units.Metric)
        runCurrent()
        val added = assertNotNull(viewModel.carAdded.value)
        val car = assertNotNull(saved.garage.value?.car(added))
        assertEquals("2018 Toyota Corolla", car.name)
        assertEquals(Miles(10_000), car.odometers.newest?.miles)
        assertEquals(SelectedCar.Own(added), saved.garage.value?.selected)
        viewModel.carAddedShown(added)
        assertNull(viewModel.carAdded.value)
    }

    @Test
    fun aLogbookEntryIsSavedOnItsCarThenAnnouncedOnce() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(LocalDate(2026, 11, 2)), null, EntrySource.App)
        viewModel.logService(gti, belt)
        runCurrent()
        assertEquals(listOf(belt), saved.garage.value?.car(gti)?.maintenance?.entries)
        val shown = assertNotNull(viewModel.logbookNotice.value)
        assertEquals(LogbookChange.Logged, shown.change)
        viewModel.logbookNoticeGone(shown)
        assertNull(viewModel.logbookNotice.value)
    }

    @Test
    fun aServiceLoggedTodayMovesTheOdometerAndACorrectionFollows() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(today), Miles(63_400), EntrySource.App)
        viewModel.logService(gti, oil)
        runCurrent()
        assertEquals(Miles(63_400), saved.garage.value?.car(gti)?.odometers?.current?.miles)
        viewModel.editService(gti, oil, oil.copy(mileage = Miles(63_140)))
        runCurrent()
        assertEquals(Miles(63_140), saved.garage.value?.car(gti)?.odometers?.current?.miles)
    }

    @Test
    fun anEditedEntryReplacesItsOldSelfInPlaceThenSaysEntrySaved() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val oil = ServiceEntry(checkNotNull(ServiceWork.Described.of("Oil change")), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.App)
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(LocalDate(2026, 11, 2)), null, EntrySource.App)
        val beltAndHoses = belt.copy(work = checkNotNull(ServiceWork.Described.of("New belt and hoses")), mileage = Miles(63_000))
        viewModel.logService(gti, oil)
        viewModel.logService(gti, belt)
        runCurrent()
        viewModel.editService(gti, belt, beltAndHoses)
        runCurrent()
        assertEquals(listOf(oil, beltAndHoses), saved.garage.value?.car(gti)?.maintenance?.entries)
        assertEquals(LogbookChange.Edited, viewModel.logbookNotice.value?.change)
    }

    @Test
    fun anEditOfAnEntryThatIsGoneIsSavedAsANewOne() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val oil = ServiceEntry(checkNotNull(ServiceWork.Described.of("Oil change")), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.App)
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(LocalDate(2026, 11, 2)), null, EntrySource.App)
        val beltAt63 = belt.copy(mileage = Miles(63_000))
        saved.update { it.logService(gti, oil) }
        viewModel.editService(gti, belt, beltAt63)
        runCurrent()
        assertEquals(listOf(oil, beltAt63), saved.garage.value?.car(gti)?.maintenance?.entries)
        assertEquals(LogbookChange.Edited, viewModel.logbookNotice.value?.change)
    }

    @Test
    fun aDeletedEntryLeavesTheLogThenSaysEntryDeleted() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val oil = ServiceEntry(checkNotNull(ServiceWork.Described.of("Oil change")), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.App)
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(LocalDate(2026, 11, 2)), null, EntrySource.App)
        viewModel.logService(gti, oil)
        viewModel.logService(gti, belt)
        runCurrent()
        viewModel.deleteService(gti, oil)
        runCurrent()
        assertEquals(listOf(belt), saved.garage.value?.car(gti)?.maintenance?.entries)
        assertEquals(LogbookChange.Deleted, viewModel.logbookNotice.value?.change)
    }

    @Test
    fun aDoubleTapOnDeleteRemovesOneEntry() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        val oil = ServiceEntry(checkNotNull(ServiceWork.Described.of("Oil change")), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.App)
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(LocalDate(2026, 11, 2)), null, EntrySource.App)
        viewModel.logService(gti, oil)
        viewModel.logService(gti, belt)
        runCurrent()
        file.slow = true
        viewModel.deleteService(gti, oil)
        viewModel.deleteService(gti, oil)
        advanceUntilIdle()
        assertEquals(listOf(belt), saved.garage.value?.car(gti)?.maintenance?.entries)
    }

    @Test
    fun aTypedVinIsSavedOnThatCar() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.typeVin(gti, corollaVin.value)
        runCurrent()
        assertEquals(corollaVin, saved.garage.value?.car(gti)?.vin)
    }

    @Test
    fun closingTheBuildOfferMarksTheFactsToldForThatCar() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.closeBuildOffer(gti)
        runCurrent()
        assertNotNull(saved.garage.value?.car(gti)?.buildFactsToldAt)
    }

    @Test
    fun aChangeThePhoneCannotWriteShowsANoticeAndStaysOnScreen() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        file.full = true
        viewModel.rename(gti, "Golf")
        runCurrent()
        assertEquals("Golf", saved.garage.value?.car(gti)?.name)
        val notice = assertNotNull(viewModel.garageNotSaved.value)
        viewModel.garageNotSavedShown(notice)
        assertNull(viewModel.garageNotSaved.value)
    }

    @Test
    fun aTypedOdometerBecomesTheCarsToldReadingThenSaysOdometerSaved() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.saveOdometer(gti, Miles(61_250))
        runCurrent()
        val current = assertNotNull(saved.garage.value?.car(gti)?.odometers?.current)
        assertEquals(Miles(61_250), current.miles)
        assertEquals(OdometerSource.Told, current.source)
        assertEquals(LogbookChange.OdometerSaved, viewModel.logbookNotice.value?.change)
    }

    @Test
    fun aChosenPhotoIsSavedAndShownForItsCar() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        assertEquals(emptyMap(), viewModel.photos.value)
        viewModel.savePhoto(gti) { photo }
        runCurrent()
        assertContentEquals(photo.bytes, assertNotNull(viewModel.photos.value[gti]).file.readBytes())
        assertNull(viewModel.photoNotice.value)
    }

    @Test
    fun aPhotoThatCannotBeReadIsNotSavedAndSaysSo() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.savePhoto(gti) { error("the picked file is not an image") }
        runCurrent()
        assertNull(viewModel.photos.value[gti])
        val shown = assertNotNull(viewModel.photoNotice.value)
        assertEquals(CarPhotoTrouble.NotSaved, shown.trouble)
        viewModel.photoNoticeGone(shown)
        assertNull(viewModel.photoNotice.value)
    }

    @Test
    fun aRemovedPhotoIsGoneFromTheCar() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.savePhoto(gti) { photo }
        runCurrent()
        viewModel.removePhoto(gti)
        runCurrent()
        assertNull(viewModel.photos.value[gti])
        assertNull(photoFolder.photo(gti))
    }

    @Test
    fun deletingACarDeletesItsPhoto() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.savePhoto(gti) { photo }
        runCurrent()
        viewModel.delete(gti)
        runCurrent()
        assertNull(viewModel.photos.value[gti])
        assertNull(photoFolder.photo(gti))
    }

    @Test
    fun deletingACarDeletesIts3dModel() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        assertIs<Car3dFile.Kept>(car3d.import(gti) { carZip().inputStream() })
        viewModel.delete(gti)
        runCurrent()
        assertEquals(Car3dFile.None, car3d.read(gti))
        assertNull(viewModel.photoNotice.value)
    }

    @Test
    fun deletingACarDeletesThePhotosTakenAroundIt() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        carWalks.keep(gti, walkShot(slot = 0), ::takeAPhoto)
        viewModel.delete(gti)
        runCurrent()
        assertNull(carWalks.read(gti))
        assertNull(viewModel.photoNotice.value)
    }

    private class Text(var text: String? = null) : TextFile {
        var full = false
        var slow = false

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            if (slow) delay(1.seconds)
            if (full) throw IOException("No space left on device")
            this.text = text
        }
    }

    private object NoRadio : AdapterRadio {
        override fun readiness(): RadioReadiness = RadioReadiness.Ready

        override fun sightings(): Flow<NearbyAdapter> = emptyFlow()

        override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = error("nothing connects here")
    }
}
