// SPDX-License-Identifier: AGPL-3.0-only

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.LocalState
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

@DisableCachingByDefault(because = "The native tools come from the local Rust and Android installations.")
abstract class BuildHealthCore @Inject constructor(
    private val processes: ExecOperations,
    private val files: FileSystemOperations,
) : DefaultTask() {
    @get:Internal
    abstract val coreDirectory: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val coreSources: ConfigurableFileCollection

    @get:Internal
    abstract val ndkDirectory: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val ndkMetadata: Provider<RegularFile>
        get() = ndkDirectory.file("source.properties")

    @get:Input
    abstract val architectures: ListProperty<String>

    @get:LocalState
    abstract val cargoTargetDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val nativeLibraries: DirectoryProperty

    @get:OutputDirectory
    abstract val kotlinBindings: DirectoryProperty

    @TaskAction
    fun build() {
        val core = coreDirectory.get().asFile
        if (!core.resolve("Cargo.toml").isFile) {
            throw GradleException("Fetch health-core with git submodule update --init --recursive before building.")
        }

        val libraries = nativeLibraries.get().asFile
        val bindings = kotlinBindings.get().asFile
        val targets = architectures.get().flatMap { listOf("-t", it) }
        files.delete { delete(libraries, bindings) }

        processes.exec {
            workingDir(core)
            environment("ANDROID_NDK_HOME", ndkDirectory.get().asFile)
            environment("CARGO_TARGET_DIR", cargoTargetDirectory.get().asFile)
            commandLine(
                listOf("cargo", "ndk") + targets +
                    listOf("--platform", "21", "-o", libraries, "build", "--locked", "--release", "--lib"),
            )
        }
        processes.exec {
            workingDir(core)
            commandLine(
                "uniffi-bindgen", "generate", "--language", "kotlin", "--out-dir", bindings,
                "--no-format", "--metadata-no-deps", libraries.resolve("arm64-v8a/libcore_ffi.so"),
            )
        }

        // UniFFI 0.31.2 emits unused expressions under Kotlin 2.4. Keep its file available for type resolution.
        val generatedBinding = bindings.resolve("uniffi/core_ffi/core_ffi.kt")
        generatedBinding.writeText(
            generatedBinding.readText().replaceFirst(
                "@file:Suppress(\"NAME_SHADOWING\")",
                "@file:Suppress(\"NAME_SHADOWING\", \"UNUSED_EXPRESSION\", \"detekt:all\")",
            ),
        )
    }
}
