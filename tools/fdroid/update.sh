#!/bin/bash
# Rebuild the F-Droid index for the self-hosted repo.
set -eu
cd "$(dirname "$0")/../../.fdroid"
fdroid update
