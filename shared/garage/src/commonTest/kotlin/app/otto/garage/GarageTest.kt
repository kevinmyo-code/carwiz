package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class GarageTest {
    private val corolla = CarId("corolla")
    private val civic = CarId("civic")
    private val twoCars = Garage().add(civic, "Daily driver", civicVin).add(corolla, "Mum's Corolla")

    @Test
    fun addedCarIsListedAndSelected() {
        assertEquals(listOf("Daily driver", "Mum's Corolla"), twoCars.cars.map { it.name })
        assertEquals(corolla, twoCars.selected)
    }

    @Test
    fun renameKeepsTheCarAndItsPlace() {
        val renamed = twoCars.rename(civic, "Work car")
        assertEquals(listOf("Work car", "Mum's Corolla"), renamed.cars.map { it.name })
        assertEquals(civicVin, renamed.car(civic)?.vin)
    }

    @Test
    fun deletingTheSelectedCarSelectsTheFirstLeft() {
        val left = twoCars.delete(corolla)
        assertEquals(listOf(civic), left.cars.map { it.id })
        assertEquals(civic, left.selected)
    }

    @Test
    fun deletingTheLastCarLeavesNothingSelected() {
        assertNull(Garage().add(civic, "Daily driver").delete(civic).selected)
    }

    @Test
    fun deletingAnotherCarKeepsTheSelection() {
        assertEquals(corolla, twoCars.delete(civic).selected)
    }

    @Test
    fun scanWithASavedVinGoesToThatCarAndSelectsIt() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(civicVin)), target = corolla))
        assertEquals(civic, received.car)
        assertEquals(civic, received.garage.selected)
        assertEquals(1, received.garage.car(civic)?.scans?.size)
        assertEquals(0, received.garage.car(corolla)?.scans?.size)
    }

    @Test
    fun newVinOnACarWithoutOneIsClaimedByThatCar() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10, carScan(corollaVin)), target = corolla))
        assertEquals(corolla, received.car)
        assertEquals(corollaVin, received.garage.car(corolla)?.vin)
    }

    @Test
    fun newVinOnACarWithAnotherVinIsAnUnknownCar() {
        val scan = scan(10, carScan(corollaVin))
        assertEquals(Received.UnknownCar(scan), twoCars.receive(scan, target = civic))
    }

    @Test
    fun newVinWithNoTargetIsAnUnknownCar() {
        val scan = scan(10, carScan(corollaVin))
        assertEquals(Received.UnknownCar(scan), twoCars.receive(scan, target = null))
    }

    @Test
    fun scanWithoutAVinGoesToTheTarget() {
        val received = assertIs<Received.Saved>(twoCars.receive(scan(10), target = civic))
        assertEquals(civic, received.car)
        assertEquals(civicVin, received.garage.car(civic)?.vin)
    }

    @Test
    fun scanWithoutAVinOrATargetIsAnUnknownCar() {
        val scan = scan(10)
        assertEquals(Received.UnknownCar(scan), twoCars.receive(scan, target = null))
    }

    @Test
    fun addingTheUnknownCarKeepsItsVinAndScan() {
        val scan = scan(10, carScan(corollaVin))
        val garage = twoCars.add(CarId("new"), "Corolla", corollaVin, listOf(scan))
        assertEquals(listOf(scan), garage.car(CarId("new"))?.scans)
        assertEquals(CarId("new"), garage.selected)
    }
}
