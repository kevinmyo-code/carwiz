// swift-tools-version:5.9; CONSTRAINT: SwiftPM reads the tools version from this first line.
import PackageDescription

let package = Package(
    name: "OnnxRuntime",
    platforms: [.iOS(.v17)],
    products: [
        .library(name: "onnxruntime", type: .static, targets: ["OnnxRuntimeBindings"]),
    ],
    targets: [
        .target(
            name: "OnnxRuntimeBindings",
            dependencies: ["onnxruntime"],
            path: "objectivec",
            cxxSettings: [
                .define("SPM_BUILD"),
                .unsafeFlags(["-fobjc-arc-exceptions"]),
            ],
            linkerSettings: [.unsafeFlags(["-ObjC"])]
        ),
        .binaryTarget(
            name: "onnxruntime",
            url: "https://github.com/watchwrist/onnxruntime-swift-package-manager/releases/download/1.24.2-watchwrist.1/pod-archive-onnxruntime-c-1.24.2.zip",
            checksum: "f7100a992d2a8135168c8afd831e6a58b465349101982aa58b3e11d36e600b54"
        ),
    ],
    cxxLanguageStandard: .cxx17
)
