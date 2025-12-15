name := "webcontext"

version := "0.1.0"

scalaVersion := "3.3.1"

libraryDependencies ++= Seq(
  "dev.zio" %% "zio" % "2.0.19",
  "dev.zio" %% "zio-http" % "3.0.0-RC4",
  "dev.zio" %% "zio-json" % "0.6.2",
  "net.ruippeixotog" %% "scala-scraper" % "3.1.1",
  "com.typesafe.play" %% "play-json" % "2.10.4"
)

enablePlugins(JavaAppPackaging)