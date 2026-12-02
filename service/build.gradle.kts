plugins {
    java
    alias(libs.plugins.spring.boot)
}

java {
    toolchain { languageVersion = JavaLanguageVersion.of(25) }
}

// ISO 20022: Java classes are generated from the Nexus XSDs in contracts/xsd, one package per XSD
// (the inbound and outbound profiles of a message share a namespace), e.g.
// pacs.008.001.13_Nexus_inbound.xsd -> com.nexuspay.fxp.iso20022.pacs008.inbound
val xjc = configurations.create("xjc")
val contractsDir = rootProject.layout.projectDirectory.dir("contracts")
val xsdDir = contractsDir.dir("xsd")
val generatedDir = layout.buildDirectory.dir("generated/sources/xjc/java/main")

val xsdFiles = xsdDir.asFileTree.matching { include("*_Nexus_*.xsd") }.files.sortedBy { it.name }
val genDirFile = generatedDir.get().asFile
val xjcTasks = xsdFiles.map { xsd ->
    val (msg, direction) = Regex("""(\w+)\.(\d{3})\.\d{3}\.\d{2}_Nexus_(inbound|outbound)\.xsd""")
        .matchEntire(xsd.name)!!.destructured.let { (area, num, dir) -> "$area$num" to dir }
    val pkg = "com.nexuspay.fxp.iso20022.$msg.$direction"
    val pkgDir = File(genDirFile, pkg.replace('.', '/'))
    val xsdPath = xsd.absolutePath
    val genDirAbsolutePath = genDirFile.absolutePath
    tasks.register<JavaExec>("xjc_${msg}_$direction") {
        group = "build"
        description = "Generates JAXB classes for ${xsd.name}"
        classpath = xjc
        mainClass.set("com.sun.tools.xjc.XJCFacade")
        inputs.file(xsdPath)
        outputs.dir(pkgDir)
        args("-quiet", "-encoding", "UTF-8", "-no-header",
             "-p", pkg, "-d", genDirAbsolutePath, xsdPath)
        doFirst { pkgDir.mkdirs() }
    }
}
val generateJaxb = tasks.register("generateJaxb") {
    group = "build"
    description = "Generates JAXB classes for all Nexus XSDs"
    dependsOn(xjcTasks)
}
sourceSets.main { java.srcDir(generatedDir) }
tasks.compileJava { dependsOn(generateJaxb) }

// The XSDs go into the jar so XsdValidator.load() needs no file paths.
tasks.processResources {
    from(xsdDir) { into("nexus/xsd") }
}

dependencies {
    xjc(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    xjc(libs.jaxb.runtime)
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    testImplementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    developmentOnly(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))

    // ISO 20022 (iso20022 package): JAXB API and runtime; xjc only at build time.
    implementation(libs.jaxb.api)
    runtimeOnly(libs.jaxb.runtime)
    xjc(libs.jaxb.xjc)

    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.springdoc.webmvc.ui)
    implementation(libs.h2)
    runtimeOnly(libs.postgresql)
    implementation("org.springframework.boot:spring-boot-h2console")

    // Direct Fabric participant: Gateway client plus the gRPC transport it needs.
    implementation(libs.fabric.gateway)
    runtimeOnly(libs.grpc.netty.shaded)

    developmentOnly(libs.spring.boot.docker.compose)

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.testcontainers.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Fixed name so the Dockerfile can find it.
tasks.bootJar {
    archiveFileName = "application.jar"
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
    // Full causes in the CI log (the SQL error behind a failed migration, for example).
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    // Contract tests read the shared samples in contracts/samples.
    systemProperty("nexus.samples", rootProject.layout.projectDirectory.dir("contracts/samples").asFile.absolutePath)
}
