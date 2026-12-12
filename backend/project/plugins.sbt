addSbtPlugin("org.playframework" % "sbt-plugin" % "3.0.12")
csrConfiguration := csrConfiguration.value.withParallelDownloads(1)
