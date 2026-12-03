package dev.jidouka.codegen.tasks

import dev.jidouka.codegen.core.messages.GenerationMessage
import dev.jidouka.codegen.core.patterns.WildcardPattern
import dev.jidouka.codegen.di.CodegenBuildService
import dev.jidouka.codegen.feature.entities.generation.models.EntitiesConfiguration
import dev.jidouka.codegen.feature.entities.generation.models.GenerationResult
import dev.jidouka.codegen.feature.entities.snapshot.models.SnapshotConfiguration
import dev.jidouka.common.configuration.HomeAssistantConfiguration
import dev.jidouka.common.configuration.HomeAssistantEnvironmentVariables
import dev.jidouka.common.usecases.exceptions.AuthenticationFailedException
import kotlinx.coroutines.runBlocking
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import java.io.File

public abstract class GenerateEntitiesTask : DefaultTask() {
    @get:Input
    public abstract val outputPackage: Property<String>

    @get:Input
    public abstract val excludedDomains: SetProperty<String>

    @get:Input
    public abstract val excludedEntities: SetProperty<String>

    @get:Input
    public abstract val propertyNameOverrides: MapProperty<String, String>

    @get:Input
    @get:Option(
        option = "domain",
        description = "Only regenerate these domains. Repeat for more: `--domain=light --domain=switch`"
    )
    public abstract val domainFilter: SetProperty<String>

    @get:Internal
    public abstract val haHost: Property<String>

    @get:Internal
    public abstract val haPort: Property<Int>

    @get:Internal
    public abstract val haSecure: Property<Boolean>

    @get:Internal
    public abstract val haAccessToken: Property<String>

    @get:ServiceReference(CodegenBuildService.NAME)
    public abstract val codegenBuildService: Property<CodegenBuildService>

    @get:OutputDirectory
    public abstract val outputDirectory: DirectoryProperty

    /** Where each run's record goes. Not an output: it's kept across runs for analysis. */
    @Deprecated("Temporary: run record, deleted with RunRecord")
    @get:Internal
    public abstract val runRecordDirectory: DirectoryProperty

    init {
        outputs.upToDateWhen { false } //forces a rerun when initiated
    }

    @TaskAction
    public fun generate() {
        val connectionConfiguration = connectionConfiguration()
        val generateEntitiesUseCase = codegenBuildService.get().generateEntitiesUseCase

        val generationResult = runBlocking {
            generateEntitiesUseCase.generate(
                homeAssistantConfiguration = connectionConfiguration,
                entitiesConfiguration = entitiesConfiguration(),
                runRecordDirectory = runRecordDirectory.get().asFile
            )
        }

        when (generationResult) {
            is GenerationResult.Parsed -> {
                logRecordRun(generationResult.warnings, generationResult.runRecord)
                val domains = generationResult.snapshot.domains
                logger.lifecycle("Parsed ${domains.sumOf { it.entities.size }} entities across ${domains.size} domains")
                writePlaceholders()
            }

            is GenerationResult.FetchFailed -> {
                val exception = generationResult.cause

                val reason = exception.message ?: exception::class.simpleName
                val message = when (exception) {
                    is AuthenticationFailedException ->
                        "$reason. Check ${HomeAssistantEnvironmentVariables.ACCESS_TOKEN}"

                    else -> "Fetching from Home Assistant failed: $reason\n${connectionConfiguration.connectionFailedHint}"
                }

                throw GradleException(message, exception)
            }

            is GenerationResult.Failed -> {
                logRecordRun(generationResult.warnings, generationResult.runRecord)
                throw GradleException(
                    "Entity generation found ${generationResult.errors.size} error(s). Nothing was generated:\n" +
                            generationResult.errors.joinToString("\n") {
                                it.text.prependIndent(INDENT)
                            }
                )
            }
        }
    }

    private fun connectionConfiguration(): HomeAssistantConfiguration {
        val accessToken = haAccessToken.orNull
            ?: throw GradleException(
                "${HomeAssistantEnvironmentVariables.ACCESS_TOKEN} is not set. Export a Home Assistant long-lived access token."
            )
        return HomeAssistantConfiguration(
            host = haHost.get(),
            port = haPort.get(),
            accessToken = accessToken,
            isSecure = haSecure.get(),
        )
    }

    private fun entitiesConfiguration(): EntitiesConfiguration {
        val excludedEntityPatterns = excludedEntities.get().map { WildcardPattern(it) }

        val snapshot = SnapshotConfiguration(
            excludedDomains = excludedDomains.get(),
            excludedEntityPatterns = excludedEntityPatterns,
            propertyNameOverrides = propertyNameOverrides.get()
        )

        return EntitiesConfiguration(
            snapshot = snapshot
        )
    }

    @Deprecated("Temporary: run record, deleted with RunRecord")
    private fun logRecordRun(
        warnings: List<GenerationMessage>,
        runRecordFile: File?
    ) {
        warnings.forEach {
            logger.warn(it.text)
        }
        runRecordFile?.let {
            logger.lifecycle("Jidouka run record: $it")
        }
    }

    private fun writePlaceholders() {
        val outputRootFile = outputDirectory.get().asFile

        val domains = domainFilter.get()
        if (domains.isEmpty()) {
            outputRootFile.deleteRecursively()
            writePlaceholder(outputRootFile, outputPackage.get())
        } else {
            domains.forEach { domain ->
                val domainPackage = "${outputPackage.get()}.$domain"
                outputRootFile.resolve(domainPackage.replace('.', '/')).deleteRecursively()
                writePlaceholder(outputRootFile, domainPackage)
            }
        }
    }

    private fun writePlaceholder(outputRoot: File, packageName: String) {
        val packageDirectory = outputRoot.resolve(packageName.replace('.', '/'))
        packageDirectory.mkdirs()
        packageDirectory.resolve("GeneratedPlaceholder.kt").writeText(
            """
                package $packageName

                public object GeneratedPlaceholder
            """.trimIndent()
        )

        logger.lifecycle("Wrote placeholder to $packageDirectory")
    }

    private companion object {
        private const val INDENT = "  "
    }
}
