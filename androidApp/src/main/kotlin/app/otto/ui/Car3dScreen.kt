package app.otto.ui

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.Car3dState
import app.otto.garage.model3d.Car3dTrouble
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.triesAgain
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.storage.copyOf
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val modelFileTypes = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")

@Composable
fun Car3dRoute(car: SavedCar, viewModel: Car3dShelf, units: Units, onPhotograph: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val states by viewModel.states.collectAsStateWithLifecycle()
    val builds by viewModel.progress.collectAsStateWithLifecycle()
    val files = LocalContext.current.contentResolver
    val pick = rememberLauncherForActivityResult(OpenDocument()) { picked ->
        if (picked != null) viewModel.choose(car.id) { into -> copyOf(into) { files.openInputStream(picked) } }
    }
    LaunchedEffect(viewModel, car.id) { viewModel.load(car.id) }
    Car3dScreen(
        car,
        states[car.id] ?: Car3dState.Loading,
        builds[car.id],
        units,
        onChoose = {
            try {
                pick.launch(modelFileTypes)
            } catch (_: ActivityNotFoundException) {
                viewModel.noFilesApp(car.id)
            }
        },
        onPhotograph = onPhotograph,
        onBuild = { viewModel.build(car.id) },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun Car3dScreen(
    car: SavedCar,
    state: Car3dState,
    build: CarBuildProgress?,
    units: Units,
    onChoose: () -> Unit,
    onPhotograph: () -> Unit,
    onBuild: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        TopBar(onBack) {
            Spacer(Modifier.weight(1f))
            if (state is Car3dState.Shown) {
                QuietButton(stringResource(R.string.car_3d_photos), onPhotograph)
                QuietButton(stringResource(R.string.car_3d_replace), onChoose)
            }
        }
        ScreenTitle(stringResource(R.string.car_3d), line = car.name)
        build?.let { Build(it, onBuild) }
        when (state) {
            Car3dState.Loading -> Note(stringResource(R.string.car_3d_loading))
            Car3dState.Copying -> Note(stringResource(R.string.car_3d_copying))
            is Car3dState.Empty -> NoModel(state.trouble, build, onChoose, onPhotograph)
            is Car3dState.Shown -> {
                state.trouble?.let { Note(stringResource(it.text)) }
                Car3dParts(state.model, car, units, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Build(progress: CarBuildProgress, onRetry: () -> Unit) {
    Column(Modifier.padding(horizontal = OttoSpace.row).padding(bottom = OttoSpace.apart), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
        CarBuildStatus(progress)
        if (progress is CarBuildProgress.Stopped && progress.why.triesAgain) MainButton(stringResource(R.string.try_again), onRetry, Modifier.fillMaxWidth())
    }
}

@Composable
private fun NoModel(trouble: Car3dTrouble?, build: CarBuildProgress?, onChoose: () -> Unit, onPhotograph: () -> Unit) {
    if (build != null && build !is CarBuildProgress.Stopped) return
    Column(Modifier.padding(horizontal = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
        if (build == null) {
            Text(
                stringResource(trouble?.text ?: R.string.car_3d_none),
                Modifier.padding(horizontal = OttoSpace.section - OttoSpace.row),
                style = OttoTheme.type.body,
                color = OttoTheme.colors.ink,
            )
        }
        MainButton(stringResource(R.string.car_3d_photograph), onPhotograph, Modifier.fillMaxWidth())
        SecondButton(stringResource(R.string.car_3d_choose), onChoose, Modifier.fillMaxWidth())
    }
}

@PreviewLightDark
@Composable
private fun Car3dPreview() {
    OttoTheme {
        Car3dScreen(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            state = Car3dState.Empty(trouble = null),
            build = CarBuildProgress.Sending(sent = 12, of = 84),
            units = Units.UsCustomary,
            onChoose = {},
            onPhotograph = {},
            onBuild = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
