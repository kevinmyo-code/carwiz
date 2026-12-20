# CONSTRAINT: Otto writes exception and outcome class names into its logs, call marks, and tool results, so R8 must keep every name.
-dontobfuscate

# CONSTRAINT: ONNX Runtime's native library finds its Java classes, constructors, and fields by name through JNI, and its AAR ships no rules for them.
-keep class ai.onnxruntime.** { *; }
