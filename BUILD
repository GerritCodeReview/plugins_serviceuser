load(
    "@com_googlesource_gerrit_bazlets//:gerrit_plugin.bzl",
    "gerrit_plugin",
    "gerrit_plugin_tests",
)

gerrit_plugin(
    name = "serviceuser",
    srcs = glob(["src/main/java/**/*.java"]),
    manifest_entries = [
        "Gerrit-PluginName: serviceuser",
        "Gerrit-Module: com.googlesource.gerrit.plugins.serviceuser.Module",
        "Gerrit-HttpModule: com.googlesource.gerrit.plugins.serviceuser.HttpModule",
        "Gerrit-SshModule: com.googlesource.gerrit.plugins.serviceuser.SshModule",
        "Gerrit-InitStep: com.googlesource.gerrit.plugins.serviceuser.Init",
    ],
    resource_jars = ["//plugins/serviceuser/web:serviceuser"],
    resources = glob(["src/main/resources/**/*"]),
)

gerrit_plugin_tests(
    name = "serviceuser_tests",
    srcs = glob([
        "src/test/java/**/*Test.java",
        "src/test/java/**/*IT.java",
    ]),
    plugin = "serviceuser",
    tags = ["serviceuser"],
)
