load("//tools/bzl:junit.bzl", "junit_tests")
load("//tools/bzl:plugin.bzl", "PLUGIN_DEPS", "PLUGIN_TEST_DEPS", "gerrit_plugin")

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
    deps = [
        "//java/com/google/gerrit/gpg",
        "//lib/bouncycastle:bcpg-neverlink",
        "//lib/bouncycastle:bcprov-neverlink",
    ]
)

junit_tests(
    name = "serviceuser_tests",
    testonly = 1,
    srcs = glob([
        "src/test/java/**/*Test.java",
        "src/test/java/**/*IT.java",
    ]),
    tags = ["serviceuser"],
    deps = PLUGIN_TEST_DEPS + PLUGIN_DEPS + [
        ":serviceuser__plugin",
    ],
)
