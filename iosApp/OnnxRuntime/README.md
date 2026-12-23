# ONNX Runtime for the iPhone app

The iPhone app runs Silero VAD, Smart Turn, and turn-1-mini on ONNX Runtime 1.24.2. Microsoft took down `microsoft/onnxruntime-swift-package-manager` and `download.onnxruntime.ai` in November 2026, so this local Swift package stands in for it. Kevin chose this pinned copy on 2026-12-18.

- `objectivec/` holds Microsoft's Objective-C bindings, copied unchanged from `objectivec/` in github.com/microsoft/onnxruntime at tag `v1.24.2`, without the training files. `LICENSE` is that repository's MIT license.
- The binary is Microsoft's `pod-archive-onnxruntime-c-1.24.2.zip`, served from a mirror's release. Swift Package Manager checks it against SHA-256 `f7100a992d2a8135168c8afd831e6a58b465349101982aa58b3e11d36e600b54`, the checksum in Microsoft's own `Package.swift` at tag 1.24.2. Two unrelated mirrors served byte-identical files on 2026-12-18.
- The mirror controls only whether the file is reachable. A changed file fails the checksum and the build.
