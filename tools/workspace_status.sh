#!/bin/bash
# Workspace status script for Bazel
# This script provides stable status variables for the build

# Get the plugin version from git or use a default
if git rev-parse --git-dir >/dev/null 2>&1; then
    VERSION=$(git describe --always --dirty --abbrev=7)
else
    VERSION="dev"
fi

# Output stable status variables
echo "STABLE_BUILD_SERVICEUSER_LABEL ${VERSION}"
