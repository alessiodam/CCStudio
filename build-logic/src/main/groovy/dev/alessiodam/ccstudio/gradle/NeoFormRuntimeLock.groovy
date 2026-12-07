package dev.alessiodam.ccstudio.gradle

import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

abstract class NeoFormRuntimeLock implements BuildService<BuildServiceParameters.None> {
}
