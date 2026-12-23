package app.otto.voice

enum class SetupStop(private val ask: String, val adapterAnswered: Boolean = false, val waitsForPermission: Boolean = false) {
    NoAdapterLinkOnThisPhone("This build of the app cannot connect to an adapter on this phone yet. Say so plainly, and do not offer to try again."),
    BluetoothOff("Bluetooth is off on the phone. Ask the user to turn it on, then try again."),
    PermissionMissing(
        "The app does not have the Bluetooth permission it needs to find the adapter, so the call screen is showing " +
            "the phone's prompt for it now. Say only \"Tap Allow on your screen.\"",
        waitsForPermission = true,
    ),
    PermissionInAndroidSettings(
        "The app does not have the Bluetooth permission it needs to find the adapter, and Android will not ask for it " +
            "again, so the call screen shows an App settings button. Say in a few words that the setting is in the app " +
            "settings, under Permissions: Nearby devices on Android 12 and later, and location on older versions. Do not " +
            "say it is set or fixed.",
        waitsForPermission = true,
    ),
    PermissionInIphoneSettings(
        "The app does not have the Bluetooth permission it needs to find the adapter, and the iPhone will not ask for it " +
            "again, so the call screen shows an App settings button. Say in a few words that the button opens this app's page in " +
            "the iPhone's Settings, where they turn on Bluetooth. Do not say it is set or fixed.",
        waitsForPermission = true,
    ),
    LocationOff("Location is off, and this phone finds Bluetooth devices only with location on. Ask the user to turn it on, then try again."),
    NoAdapterFound(
        "No adapter was found nearby. Ask the user to check that the adapter is pushed fully into the port, that its light " +
            "is on, and that the ignition is on, then try again. If the adapter pairs with a PIN like 1234, say " +
            "\"that kind of adapter doesn't work with me\". If they need another, say a cheap one works if the listing says " +
            "${AdapterPicks.LISTING_WORDS}.",
    ),
    NoneNamedLikeAnAdapter(
        "Bluetooth devices are nearby, but none is named like an OBD adapter, so none was picked. Ask the user to check that " +
            "the adapter is plugged in with the ignition on, then try again. If the adapter has an unusual name, the user can " +
            "pick it from the scan list in the app once the car is parked.",
    ),
    CouldNotConnect(
        "The adapter was found but would not connect. Ask the user to unplug it, plug it back in, and try again within a " +
            "few minutes. If the phone asks to pair, they tap Pair. Another app that uses the adapter can also block it.",
    ),
    NotAnAdapter(
        "The device that answered is not an OBD adapter. Try again. If it happens again, the user can pick the adapter " +
            "from the scan list in the app once the car is parked.",
    ),
    AdapterSilent("The adapter connected but did not answer. Ask the user to unplug it, wait a few seconds, plug it back in, and try again."),
    CarSilent(
        "The adapter answered, but the car did not. Ask the user to turn the ignition on, with the engine off if they like, then try again.",
        adapterAnswered = true,
    ),
    NewStandard(
        "The adapter works, but this car uses the newer OBD on UDS standard. Say so plainly, in words like \"I can't read that standard yet\".",
        adapterAnswered = true,
    ),
    LinkLost("The connection dropped during the read. Ask the user to keep the phone near the car, then try again."),
    Paused(
        "The adapter link paused because the app left the screen. The connection did not drop, so do not say it did. The " +
            "link comes back by itself when the app is open again. Then call ${OttoTool.ConnectAdapter.toolName} again.",
    ),
    SearchReplaced(
        "A scan started in the app replaced this search, and the app's scan is running now. Wait a few seconds, then " +
            "call ${OttoTool.ConnectAdapter.toolName} again.",
    ),
    PickedInTheApp(
        "The user picked an adapter in the app, so the app is reading it instead. Wait a few seconds, then call " +
            "${OttoTool.ConnectAdapter.toolName} again.",
    ),
    SearchDismissed("The search was closed in the app. Ask the user whether to try again, and call ${OttoTool.ConnectAdapter.toolName} if they say yes."),
    CodesNotRead(
        "The adapter connected, but the car's trouble codes could not be read, so the first read did not work. Ask the user " +
            "to check that the ignition is on, then try again.",
        adapterAnswered = true,
    ),
    ;

    val nextStep: String get() = if (waitsForPermission) "$ask $RECONNECTS_BY_ITSELF" else ask

    val guestNextStep: String get() = if (waitsForPermission) "$ask $GUEST_READ_AGAIN" else ask
}

private const val RECONNECTS_BY_ITSELF =
    "The app reconnects by itself to the adapter once the permission is allowed, so do not promise a retry or ask the user to tell you."

private val GUEST_READ_AGAIN =
    "The app does not read the guest car again by itself, so once the user says it is allowed, call ${OttoTool.ConnectAdapter.toolName} again."
