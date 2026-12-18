import Foundation
import OnnxRuntimeBindings
import OttoShared

final class OrtModels: NSObject, OnnxModels {
    private static let env = Result { try ORTEnv(loggingLevel: .warning) }

    func load(path: String, threads: Int32) throws -> OnnxModel {
        let options = try ORTSessionOptions()
        try options.setIntraOpNumThreads(threads)
        try options.setGraphOptimizationLevel(.all)
        return try OrtModel(session: ORTSession(env: Self.env.get(), modelPath: path, sessionOptions: options))
    }
}

private final class OrtModel: NSObject, OnnxModel {
    private let session: ORTSession
    private let outputs: [String]

    init(session: ORTSession) throws {
        self.session = session
        outputs = try session.outputNames()
    }

    func run(inputs: [OnnxInput]) throws -> [Data] {
        var values: [String: ORTValue] = [:]
        for input in inputs {
            values[input.name] = try ORTValue(
                tensorData: NSMutableData(data: input.data),
                elementType: input.element == OnnxElement.int64 ? .int64 : .float,
                shape: input.shape.map { NSNumber(value: $0.int64Value) }
            )
        }
        let results = try session.run(withInputs: values, outputNames: Set(outputs), runOptions: nil)
        return try outputs.map { name in
            guard let value = results[name] else { throw OrtOutputMissing(name: name) }
            return try value.tensorData() as Data
        }
    }
}

private struct OrtOutputMissing: Error {
    let name: String
}
