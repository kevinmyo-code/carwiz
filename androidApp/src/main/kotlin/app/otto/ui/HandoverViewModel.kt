package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.garage.CarHandovers
import app.otto.garage.HandoverDesk

class HandoverViewModel(handovers: CarHandovers) : ViewModel() {
    val desk = HandoverDesk(handovers, viewModelScope)
}
