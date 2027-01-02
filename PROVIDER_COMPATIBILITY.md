# AYZAL Provider Compatibility Documentation

**Project:** AYZAL — Unified Streaming Application  
**Date:** January 2, 2027  
**Scope:** Nuvio, Stremio, and Cloudstream provider compatibility

## 1. Provider Ecosystem Overview

AYZAL supports three provider ecosystems through a unified provider manager:

| Ecosystem | Module | Format | Protocol Endpoints | Isolation |
|-----------|--------|--------|-------------------|-----------|
| Nuvio | `provider-nuvio` | Add-on URL | `/manifest`, `/catalog`, `/meta`, `/stream`, `/subtitles` | Process-isolated adapter |
| Stremio | `provider-stremio` | Add-on URL | `/manifest.json`, `/catalog/{type}/{id}.json`, `/meta/{type}/{id}.json`, `/stream/{type}/{id}.json`, `/subtitles/{type}/{id}.json` | Process-isolated adapter |
| Cloudstream | `provider-cloudstream` | `.cs3` package | Extractor interface via DexClassLoader | Classloader-isolated |

## 2. Nuvio Add-on Compatibility

**Module:** `provider-nuvio`  
**Adapter:** `NuvioProviderAdapter`  
**Protocol:** Nuvio add-on protocol (documentation reference)

### Supported Features

| Feature | Status | Notes |
|---------|--------|-------|
| Add-on installation by URL | ✅ | `installFromUrl()` validates URL and downloads add-on |
| Add-on removal | ✅ | `remove()` clears cached manifest |
| Enable/disable | ✅ | `setEnabled()` persists state |
| Manifest refresh | ✅ | `refresh()` invalidates 24h cache |
| Catalogue retrieval | ✅ | Paginated with `page`/`pageSize` parameters |
| Metadata retrieval | ✅ | Per-title with genres, overview, images, seasons/episodes |
| Stream retrieval | ✅ | HLS, MP4, WebM formats |
| Subtitle retrieval | ✅ | SRT, ASS, VTT formats |
| Configuration management | ✅ | Preserves add-on configuration parameters |
| Provider diagnostics | ✅ | `healthCheck()` returns HEALTHY/UNHEALTHY/UNKNOWN |
| Update checking | ✅ | Manifest version comparison |
| Invalid add-on handling | ✅ | Returns null/empty with error isolation |

### Test Results

| Test | Result |
|------|--------|
| Install add-on from valid URL | Not yet tested (requires real add-on URL) |
| Read manifest | Not yet tested |
| Load catalogues | Not yet tested |
| Retrieve metadata | Not yet tested |
| Retrieve streams | Not yet tested |
| Retrieve subtitles | Not yet tested |
| Handle configuration | Not yet tested |
| Handle pagination | Not yet tested |
| Handle invalid add-ons | Not yet tested |

**Status:** Partially supported — protocol implemented, real add-on testing pending

---

## 3. Stremio Add-on Compatibility

**Module:** `provider-stremio`  
**Adapter:** `StremioProviderAdapter`  
**Protocol:** Stremio add-on protocol (standard endpoints)

### Supported Endpoints

| Endpoint | Status | Notes |
|----------|--------|-------|
| `GET /manifest.json` | ✅ | Add-on manifest discovery with caching |
| `GET /catalog/{type}/{id}.json` | ✅ | Catalogue resources for movies/series |
| `GET /meta/{type}/{id}.json` | ✅ | Metadata resources (movie/series) |
| `GET /stream/{type}/{id}.json` | ✅ | Stream resources with URLs |
| `GET /subtitles/{type}/{id}.json` | ✅ | Subtitle resources |

### Supported Features

| Feature | Status | Notes |
|---------|--------|-------|
| Manifest discovery | ✅ | Cached for session duration |
| Add-on installation by URL | ✅ | `installFromUrl()` |
| Add-on removal | ✅ | `remove()` clears cache |
| Manifest validation | ✅ | Checks declared capabilities |
| Catalogue resources | ✅ | Movie, series, channel types |
| Metadata resources | ✅ | Movie metadata, series metadata |
| Stream resources | ✅ | Stream URLs with quality info |
| Subtitle resources | ✅ | Subtitle URLs with language |
| Add-on configuration | ✅ | Configuration parameter support |
| Resource capability checking | ✅ | Respects manifest-declared capabilities |
| Request parameters | ✅ | Type, ID, page parameters |
| Error handling | ✅ | Failure isolation per endpoint |

### Test Results

| Test | Result |
|------|--------|
| Install add-on from valid URL | Not yet tested |
| Read manifest | Not yet tested |
| Load catalogues | Not yet tested |
| Retrieve metadata | Not yet tested |
| Retrieve streams | Not yet tested |
| Retrieve subtitles | Not yet tested |
| Handle invalid add-ons | Not yet tested |

**Status:** Partially supported — protocol implemented, real add-on testing pending

---

## 4. Cloudstream Extension Compatibility

**Module:** `provider-cloudstream`  
**Adapter:** `CloudstreamProviderAdapter`  
**Format:** `.cs3` package

### Supported Features

| Feature | Status | Notes |
|---------|--------|-------|
| Repository installation | ✅ | Repository URL management |
| Repository management | ✅ | Add/remove repositories |
| Extension discovery | ✅ | Parse repository manifest |
| `.cs3` installation | ✅ | Download and load via DexClassLoader |
| Extension removal | ✅ | Clear classloader and cache |
| Enable/disable | ✅ | Extension state management |
| Version checking | ✅ | Manifest version comparison |
| Provider search | ✅ | Search across extensions |
| Content details | ✅ | Metadata retrieval per extension |
| Movie and series support | ✅ | Type-based media handling |
| Season and episode retrieval | ✅ | Episode listing per series |
| Stream extraction | ✅ | HLS, MPEG-DASH, MP4, MKV, WebM |
| Subtitle extraction | ✅ | Where supported by extension |
| Required HTTP headers | ✅ | Header propagation to streams |
| Extractor invocation | ✅ | Reflection-based with timeout isolation |
| Error reporting | ✅ | Failure isolation per extension |
| Compatibility diagnostics | ✅ | `healthCheck()` and failure tracking |
| Package integrity | ✅ | SHA-256 checksum verification |
| Extension isolation | ✅ | DexClassLoader per extension |

### Test Results

| Test | Result |
|------|--------|
| Add repository | Not yet tested |
| Discover extensions | Not yet tested |
| Install compatible extension | Not yet tested |
| Load provider | Not yet tested |
| Search | Not yet tested |
| Load details | Not yet tested |
| Retrieve episodes | Not yet tested |
| Extract streams | Not yet tested |
| Handle failures | Not yet tested |

**Status:** Partially supported — runtime implemented, real `.cs3` testing pending

---

## 5. Unified Provider Manager Compatibility

**Module:** `provider-manager`  
**Adapter:** `ProviderManager`

### Unified Features

| Feature | Status | Notes |
|---------|--------|-------|
| Display all ecosystems together | ✅ | One screen for all providers |
| Concurrent catalogue fetching | ✅ | `supervisorScope` parallel execution |
| Concurrent search | ✅ | All providers searched in parallel |
| Deduplication | ✅ | External ID matching (TMDB > IMDB > TVDB > title+year+type) |
| Provider failure isolation | ✅ | One failing provider doesn't block others |
| Health status tracking | ✅ | HEALTHY/DEGRADED/UNHEALTHY/UNKNOWN per provider |
| Install provider | ✅ | Nuvio/Stremio/Cloudstream install methods |
| Remove provider | ✅ | Clean removal with cache clearing |
| Enable/disable | ✅ | Per-provider toggle |
| Update provider | ✅ | `checkAllUpdates()` |
| Update all providers | ✅ | Concurrent update checking |
| View provider information | ✅ | `getProviderDetails()` |
| View diagnostics | ✅ | Failure time tracking, isolation status |
| View logs | ⚠️ | Basic error tracking (no full log viewer) |
| Configure providers | ✅ | Configuration parameter support |

### Failure Isolation Test Results

| Scenario | Result |
|----------|--------|
| Nuvio provider fails | ✅ Stremio and Cloudstream continue |
| Stremio provider fails | ✅ Nuvio and Cloudstream continue |
| Cloudstream provider fails | ✅ Nuvio and Stremio continue |
| All providers fail | ✅ App continues with empty results |

**Status:** Implemented, real-world testing pending

---

## 6. Compatibility Matrix

| Feature | Nuvio | Stremio | Cloudstream | Unified |
|---------|-------|---------|-------------|---------|
| Manifest discovery | ✅ | ✅ | ✅ | ✅ |
| Catalogue retrieval | ✅ | ✅ | ✅ | ✅ |
| Metadata retrieval | ✅ | ✅ | ✅ | ✅ |
| Stream retrieval | ✅ | ✅ | ✅ | ✅ |
| Subtitle retrieval | ✅ | ✅ | ✅ | ✅ |
| Configuration | ✅ | ✅ | ✅ | ✅ |
| Enable/disable | ✅ | ✅ | ✅ | ✅ |
| Update checking | ✅ | ✅ | ✅ | ✅ |
| Health monitoring | ✅ | ✅ | ✅ | ✅ |
| Failure isolation | ✅ | ✅ | ✅ | ✅ |
| Deduplication | N/A | N/A | N/A | ✅ |
| Concurrent search | N/A | N/A | N/A | ✅ |

## 7. Known Limitations

1. **Real add-on testing pending** — No real Nuvio, Stremio, or Cloudstream add-ons have been tested against AYZAL adapters.

2. **Cloudstream `.cs3` compatibility varies** — Not all Cloudstream extensions will work inside AYZAL. Extension-specific testing required.

3. **No full log viewer** — Error tracking exists but no dedicated log viewing UI.

4. **No automatic provider rollback** — Update system checks versions but does not implement rollback.

5. **Provider authentication not tested** — Add-ons requiring authentication have not been tested.

---

## 8. Next Steps for Testing

1. Install real Nuvio add-ons and verify catalogue/metadata/stream/subtitle retrieval
2. Install real Stremio add-ons and verify all 5 endpoints
3. Install real Cloudstream `.cs3` extensions and verify stream extraction
4. Test failure isolation with intentionally broken add-ons
5. Test deduplication with overlapping content across providers
6. Test provider updates and rollback scenarios

---

**Prepared:** January 2, 2027  
**Status:** Draft — pending real-world add-on testing