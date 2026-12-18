package app.otto.ios

import platform.Foundation.NSData

interface OnnxModels {
    @Throws(Exception::class)
    fun load(path: String, threads: Int): OnnxModel
}

interface OnnxModel {
    @Throws(Exception::class)
    fun run(inputs: List<OnnxInput>): List<NSData>
}

class OnnxInput(val name: String, val data: NSData, val shape: List<Long>, val element: OnnxElement)

enum class OnnxElement { Float32, Int64 }
