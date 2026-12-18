package com.oslab.faceos.ml

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer

/** Shared ONNX session setup and bitmap-to-NCHW conversion for the bundled models. */
internal class OnnxModel(context: Context, assetName: String, intraOpThreads: Int) : AutoCloseable {
    val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    val session: OrtSession
    val inputName: String
    val outputNames: List<String>
    val modelLoadTimeMs: Long

    init {
        val startedAt = System.currentTimeMillis()
        val bytes = context.applicationContext.assets.open(assetName).use { it.readBytes() }
        val loaded = OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(intraOpThreads)
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            env.createSession(bytes, options)
        }
        try {
            inputName = loaded.inputNames.first()
            outputNames = loaded.outputNames.toList()
            session = loaded
            modelLoadTimeMs = System.currentTimeMillis() - startedAt
        } catch (error: Throwable) {
            runCatching { loaded.close() }
            throw error
        }
    }

    fun tensor(values: FloatArray, shape: LongArray): OnnxTensor =
        OnnxTensor.createTensor(env, FloatBuffer.wrap(values), shape)

    override fun close() = session.close()
}
