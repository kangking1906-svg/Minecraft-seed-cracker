// Package seedprobe joins a Bedrock server as a normal, Xbox-authenticated client
// and reports what the server itself sends: version, StartGame world data, chunk coverage.
package seedprobe

import (
	"context"
	"encoding/json"
	"fmt"
	"os"
	"strings"
	"sync"
	"time"

	"github.com/sandertv/gophertunnel/minecraft"
	"github.com/sandertv/gophertunnel/minecraft/auth"
	"github.com/sandertv/gophertunnel/minecraft/protocol/packet"
	"golang.org/x/oauth2"
)

// Listener is implemented on the Kotlin side.
type Listener interface {
	OnLog(msg string)
	OnDeviceCode(prompt string)
	OnProgress(percent int32, stage string)
}

type writerFunc func(p []byte) (int, error)

func (f writerFunc) Write(p []byte) (int, error) { return f(p) }

var (
	mu     sync.Mutex
	cancel context.CancelFunc
)

// Cancel aborts a running Probe.
func Cancel() {
	mu.Lock()
	defer mu.Unlock()
	if cancel != nil {
		cancel()
	}
}

func tokenSource(path string, l Listener) (oauth2.TokenSource, error) {
	if b, err := os.ReadFile(path); err == nil {
		var t oauth2.Token
		if json.Unmarshal(b, &t) == nil {
			src := auth.RefreshTokenSource(&t)
			if nt, err := src.Token(); err == nil {
				save(path, nt)
				return src, nil
			}
			l.OnLog("Saved sign-in expired; signing in again.")
		}
	}
	t, err := auth.RequestLiveTokenWriter(writerFunc(func(p []byte) (int, error) {
		l.OnDeviceCode(strings.TrimSpace(string(p)))
		return len(p), nil
	}))
	if err != nil {
		return nil, fmt.Errorf("sign-in failed: %w", err)
	}
	save(path, t)
	return auth.RefreshTokenSource(t), nil
}

func save(path string, t *oauth2.Token) {
	if b, err := json.Marshal(t); err == nil {
		_ = os.WriteFile(path, b, 0o600)
	}
}

// Probe runs one session and returns a JSON result. listenSeconds > 0 also spawns in and
// records which chunks the server sends (coverage only; Bedrock does not send structure data).
func Probe(host string, port int32, tokenPath string, listenSeconds int32, l Listener) (string, error) {
	ctx, c := context.WithCancel(context.Background())
	mu.Lock()
	cancel = c
	mu.Unlock()
	defer c()

	addr := fmt.Sprintf("%s:%d", host, port)
	res := map[string]any{"host": host, "port": port, "time": time.Now().Unix()}

	l.OnProgress(5, "Pinging server")
	if pong, err := minecraft.PingContext(ctx, addr); err == nil {
		// MCPE;motd;protocol;version;players;max;serverId;worldName;gamemode;...
		f := strings.Split(string(pong), ";")
		res["pong"] = string(pong)
		if len(f) > 5 {
			res["motd"], res["protocol"], res["version"] = f[1], f[2], f[3]
			res["players"], res["max_players"] = f[4], f[5]
		}
		l.OnLog("Ping OK: " + string(pong))
	} else {
		l.OnLog("Ping failed (continuing): " + err.Error())
	}

	l.OnProgress(15, "Signing in to Xbox Live")
	src, err := tokenSource(tokenPath, l)
	if err != nil {
		return "", err
	}

	l.OnProgress(40, "Joining server")
	d := minecraft.Dialer{TokenSource: src}
	conn, err := d.DialContext(ctx, "raknet", addr)
	if err != nil {
		return "", fmt.Errorf("join failed (a protocol-version mismatch shows up here): %w", err)
	}
	defer conn.Close()

	gd := conn.GameData()
	res["seed"] = gd.WorldSeed
	res["seed_str"] = fmt.Sprintf("%d", gd.WorldSeed)
	res["seed_hex"] = fmt.Sprintf("0x%016X", uint64(gd.WorldSeed))
	res["world_name"] = gd.WorldName
	res["dimension"] = gd.Dimension
	res["generator"] = gd.Generator
	res["world_spawn"] = []int32{gd.WorldSpawn[0], gd.WorldSpawn[1], gd.WorldSpawn[2]}
	res["player_pos"] = []float32{gd.PlayerPosition[0], gd.PlayerPosition[1], gd.PlayerPosition[2]}
	l.OnLog(fmt.Sprintf("StartGame received. Seed field = %d", gd.WorldSeed))

	if listenSeconds > 0 {
		l.OnProgress(60, "Collecting chunk coverage")
		if err := conn.DoSpawn(); err == nil {
			go func() {
				select {
				case <-ctx.Done():
				case <-time.After(time.Duration(listenSeconds) * time.Second):
				}
				_ = conn.Close()
			}()
			seen := map[[2]int32]struct{}{}
			for {
				pk, err := conn.ReadPacket()
				if err != nil {
					break
				}
				if lc, ok := pk.(*packet.LevelChunk); ok {
					seen[[2]int32{lc.Position[0], lc.Position[1]}] = struct{}{}
				}
			}
			res["chunks_seen"] = len(seen)
		}
	}
	l.OnProgress(100, "Done")
	b, _ := json.Marshal(res)
	return string(b), nil
}
