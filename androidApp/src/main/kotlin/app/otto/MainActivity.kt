package app.otto

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.otto.graph.RecallTap
import app.otto.log.shareDebugLog
import app.otto.theme.OttoTheme
import app.otto.ui.AccountViewModel
import app.otto.ui.CallViewModel
import app.otto.ui.Car3dTrial
import app.otto.ui.Car3dViewModel
import app.otto.ui.CarWalkViewModel
import app.otto.ui.CheckedCar
import app.otto.ui.DeleteDataViewModel
import app.otto.ui.DeleteUploadsViewModel
import app.otto.ui.DriveHistoryViewModel
import app.otto.ui.GarageViewModel
import app.otto.ui.HandoverViewModel
import app.otto.ui.MemoryViewModel
import app.otto.ui.OttoApp
import app.otto.ui.PastCallsViewModel
import app.otto.ui.ReportIssueViewModel
import app.otto.ui.UpdateGate
import app.otto.update.UpdateFlow
import app.otto.voice.voiceLog

class MainActivity : ComponentActivity() {
    private val updateFlow = UpdateFlow(this, store = { (application as OttoApplication).playStore }, log = { voiceLog((application as OttoApplication).debugLog) })

    private val garage: GarageViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as OttoApplication
                GarageViewModel(app.graph.garage, app.graph.carWatch, app.carPhotos, app.graph.carDeletion)
            }
        }
    }

    private val calls: CallViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as OttoApplication
                CallViewModel(app.graph.currentCall, app.graph.bluetoothRequest, app.graph.setupRetry, voiceLog(app.debugLog)) { app.clips.ready() }
            }
        }
    }

    private val history: PastCallsViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as OttoApplication
                PastCallsViewModel(app.graph.callHistory, app.graph.pastCallDeletion)
            }
        }
    }

    private val memory: MemoryViewModel by viewModels {
        viewModelFactory {
            initializer { MemoryViewModel((application as OttoApplication).graph.callMemory) }
        }
    }

    private val account: AccountViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as OttoApplication
                AccountViewModel(app.account, app.phoneSync.state, app.phoneSync::signOut, app.phoneSync::addToThisAccount, app.phoneSync::deleteAccount)
            }
        }
    }

    private val deleteData: DeleteDataViewModel by viewModels {
        viewModelFactory {
            initializer { DeleteDataViewModel((application as OttoApplication).dataDeletion) }
        }
    }

    private val deleteUploads: DeleteUploadsViewModel by viewModels {
        viewModelFactory {
            initializer { DeleteUploadsViewModel((application as OttoApplication).graph.transcriptUploader::deleteUploaded) }
        }
    }

    private val reportIssue: ReportIssueViewModel by viewModels {
        viewModelFactory {
            initializer { ReportIssueViewModel((application as OttoApplication).graph.reports::send) }
        }
    }

    private val driveHistory: DriveHistoryViewModel by viewModels {
        viewModelFactory {
            initializer { DriveHistoryViewModel((application as OttoApplication).graph.drives) }
        }
    }

    private val handover: HandoverViewModel by viewModels {
        viewModelFactory {
            initializer { HandoverViewModel((application as OttoApplication).carHandovers) }
        }
    }

    private val car3d: Car3dViewModel by viewModels {
        viewModelFactory {
            initializer { (application as OttoApplication).run { Car3dViewModel(car3d, carBuilds) } }
        }
    }

    private val carWalk: CarWalkViewModel by viewModels {
        viewModelFactory {
            initializer { (application as OttoApplication).run { CarWalkViewModel(carWalks, carBuilds::forget) } }
        }
    }

    private val car3dTrial: Car3dTrial by lazy { Car3dTrial(car3d, carWalk) { (application as OttoApplication).walkGear } }

    override fun onStart() {
        super.onStart()
        val app = application as OttoApplication
        app.background.gate.appShown(true)
        app.shownActivity.shown(this)
        if (app.savedTrialLock.open.value) app.carBuilds.resume()
    }

    override fun onStop() {
        val app = application as OttoApplication
        app.shownActivity.hidden(this)
        if (!isChangingConfigurations) app.background.gate.appShown(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (openCarLink(intent)) return
        calls.showLiveCall()
        openTappedRecall(intent)
    }

    private fun openCarLink(intent: Intent?): Boolean {
        if (intent?.action != Intent.ACTION_VIEW || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return false
        return intent.dataString?.let(handover.desk::opened) ?: false
    }

    private fun openTappedRecall(intent: Intent?) {
        val extras = intent?.extras ?: return
        RecallTap.of(extras.keySet().associateWith { extras.getString(it) })?.let(garage::openRecall)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && !openCarLink(intent)) openTappedRecall(intent)
        val app = application as OttoApplication
        setContent {
            val appearance by app.savedAppearance.appearance.collectAsStateWithLifecycle()
            val voice by app.voiceSetting.voice.collectAsStateWithLifecycle()
            val helpImprove by app.savedHelpImprove.on.collectAsStateWithLifecycle()
            val remembers by app.savedRemembers.on.collectAsStateWithLifecycle()
            val recallAlerts by app.savedRecallAlerts.on.collectAsStateWithLifecycle()
            val carAlerts by app.savedCarAlerts.on.collectAsStateWithLifecycle()
            val aiAgreed by app.savedAiConsent.agreed.collectAsStateWithLifecycle()
            val update by app.appUpdates.prompt.collectAsStateWithLifecycle(initialValue = null)
            val checked = remember(app) { CheckedCar(app.graph.carChecker, app.graph::callCar, app.graph::checkInstead) }
            val dark = appearance.isDark(isSystemInDarkTheme())
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            OttoTheme(dark) {
                UpdateGate(update?.need, onUpdate = updateFlow::start, onNotNow = app.appUpdates::notNow) {
                    OttoApp(
                        garage,
                        checked,
                        calls,
                        history,
                        memory,
                        account,
                        deleteData,
                        deleteUploads,
                        reportIssue,
                        driveHistory,
                        handover,
                        car3dTrial,
                        app.carCheckPages,
                        app.savedTrialLock,
                        app.graph.screenDesk,
                        app.units,
                        app.background.refusal.raised,
                        app.dongleCompanion,
                        appearance = appearance,
                        onChooseAppearance = app.savedAppearance::choose,
                        voice = voice,
                        voices = app.voiceSetting.offered,
                        onChooseVoice = app.voiceSetting::choose,
                        helpImprove = helpImprove,
                        onHelpImprove = app.savedHelpImprove::choose,
                        recallAlerts = recallAlerts,
                        onRecallAlerts = app.savedRecallAlerts::choose,
                        carAlerts = carAlerts,
                        onCarAlerts = app.savedCarAlerts::choose,
                        remembers = remembers,
                        onRemembers = app.savedRemembers::choose,
                        aiAgreed = aiAgreed,
                        onAgreeToAi = app.savedAiConsent::agree,
                        onShareLog = { shareDebugLog(this, app.debugLog) },
                        onHomeShown = app.homeWarmUp::homeShown,
                    )
                }
            }
        }
    }
}
