package i4platform

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.plugins.JavaApplication
import org.gradle.jvm.tasks.Jar

class NativeImageBuilder {
    File compiler
    Directory outputDir
    String mainClass, name, suffix
    List<String> classpath = [], args = []

    NativeImageBuilder(Project project, String mainClass) {
        def isWindows = System.getProperty('os.name').toLowerCase().contains('win')
        compiler = [
                System.getenv("GRAALVM_HOME")
        ].findResult {
            if (it == null || it.isBlank())
                return null;
            def bin = new File("${it}/bin/native-image${isWindows ? '.cmd' : ''}")
            return bin.exists() ? bin : null
        }
        outputDir = project.layout.buildDirectory.dir('native').get()
        name = project.name
        suffix = Platform.CURRENT.suffix
        classpath.add(project.tasks.named('jar', Jar).get().archiveFile.get().asFile.absolutePath)
        classpath.addAll(project.configurations.named('runtimeClasspath').map {
            it.incoming.files.collect {
                it.absolutePath
            }
        }.get())
        this.mainClass = mainClass
    }

    NativeImageBuilder(Project project, JavaApplication application) {
        this(project, application.mainClass.get())
    }

    File exe() {
        return outputDir.file("${name}${suffix}").asFile
    }

    NativeImageBuilder args(List<String> args) {
        this.args = args
        return this
    }

    NativeImageBuilder build() {
        Objects.requireNonNull(outputDir)
        Objects.requireNonNull(name)
        Objects.requireNonNull(mainClass)
        outputDir.asFile.mkdirs()
        def command = [
            compiler.absolutePath
        ]
        command.addAll(args)
        command.addAll(
                '-cp', classpath.unique().join(File.pathSeparator),
                '-o', name,
                mainClass
        )
        def exitCode = new ProcessBuilder(command)
                .directory(outputDir.asFile)
                .inheritIO()
                .start()
                .waitFor()
        if (exitCode != 0)
            throw new GradleException("Exit code ${exitCode}")
        return this
    }
}