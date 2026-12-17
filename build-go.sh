#!/usr/bin/env bash
# Builds the Go protocol core into app/libs/seedprobe.aar (ARM64 only).
# Needs: Go (recent, gophertunnel@latest sets the minimum), Android SDK + NDK, ANDROID_NDK_HOME set.
set -euo pipefail
cd "$(dirname "$0")/go"
[ -f go.mod ] || go mod init seedprobe
go get github.com/sandertv/gophertunnel@latest golang.org/x/oauth2 golang.org/x/mobile/bind
go mod tidy
go install golang.org/x/mobile/cmd/gomobile@latest
"$(go env GOPATH)/bin/gomobile" init
mkdir -p ../app/libs
"$(go env GOPATH)/bin/gomobile" bind -target=android/arm64 -androidapi 33 -o ../app/libs/seedprobe.aar ./seedprobe
echo "OK -> app/libs/seedprobe.aar"
