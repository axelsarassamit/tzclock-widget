import React, { useState, useEffect, useMemo, useCallback, useRef } from 'react'
import { WidgetInstance, WidgetStyleId, PhotoAlbum, PhotoItem } from './types/widget'
import { loadWidgets, saveWidgets, createDefaultWidget } from './utils/storage'
import { WIDGET_STYLES, ALL_STYLES } from './data/widgetStyles'
import { loadCustomAlbums, saveCustomAlbums, BUNDLED_DEFAULT_PHOTO } from './data/photoAlbums'
import { Widget4x2 } from './components/Widget4x2'
import { WidgetConfigModal } from './components/WidgetConfigModal'
import { PhotoAlbumModal } from './components/PhotoAlbumModal'
import { GithubReleaseModal } from './components/GithubReleaseModal'
import { UpdateManagerModal } from './components/UpdateManagerModal'
import { PWAInstallButton } from './components/PWAInstallButton'
import { OfflineIndicator } from './components/OfflineIndicator'
import {
  RotateCw,
  Sliders,
  Plus,
  Trash2,
  Maximize2,
  Minimize2,
  Clock,
  Sparkles,
  Smartphone,
  Info,
  CheckCircle2,
  Eye,
  Image as ImageIcon,
  ChevronLeft,
  ChevronRight,
  Calendar,
  ArrowUpCircle,
  Sun,
} from 'lucide-react'

const COLOR_WALLPAPERS = [
  { id: 'dark-nebula', label: 'Dark Nebula', bg: 'linear-gradient(145deg, #0d1222 0%, #151d36 50%, #090e1a 100%)' },
  { id: 'slate-minimal', label: 'Slate Minimal', bg: 'linear-gradient(180deg, #181d28 0%, #10141d 100%)' },
  { id: 'aurora-dusk', label: 'Aurora Dusk', bg: 'linear-gradient(135deg, #131d36 0%, #1f2b52 50%, #2b1d3d 100%)' },
  { id: 'sunset-amber', label: 'Warm Sunset', bg: 'linear-gradient(160deg, #2a1b24 0%, #1a1520 60%, #0f1016 100%)' },
]

interface WakeLockSentinelLike {
  release: () => Promise<void>
}

export default function App() {
  const [widgets, setWidgets] = useState<WidgetInstance[]>(() => loadWidgets())
  const [editingWidgetId, setEditingWidgetId] = useState<string | null>(null)
  const [statusMessage, setStatusMessage] = useState<string | null>(null)
  const [isFullscreen, setIsFullscreen] = useState(false)
  const [keepScreenOn, setKeepScreenOn] = useState(false)
  const [viewMode, setViewMode] = useState<'launcher' | 'standalone'>('launcher')
  const [weatherRefreshNonce, setWeatherRefreshNonce] = useState(0)

  const wakeLockRef = useRef<WakeLockSentinelLike | null>(null)

  // Wallpaper mode
  const [wallpaperMode, setWallpaperMode] = useState<'photo' | 'gradient'>('photo')
  const [selectedGradient, setSelectedGradient] = useState(COLOR_WALLPAPERS[0].id)

  // Photo Albums state
  const [albums, setAlbums] = useState<PhotoAlbum[]>(() => loadCustomAlbums())
  const [currentPhotoUrl, setCurrentPhotoUrl] = useState<string>(() => {
    const loaded = loadCustomAlbums()
    return loaded[0]?.photos[0]?.url || BUNDLED_DEFAULT_PHOTO
  })
  const [isPhotoModalOpen, setIsPhotoModalOpen] = useState(false)
  const [isAutoRotate, setIsAutoRotate] = useState(true)
  const [rotateIntervalSec, setRotateIntervalSec] = useState(30)
  const [overlayOpacity, setOverlayOpacity] = useState(0.35)
  const [blurLevel, setBlurLevel] = useState(0)

  // Clock state
  const [now, setNow] = useState<Date>(new Date())
  const [timeOffsetMinutes, setTimeOffsetMinutes] = useState<number>(0)

  useEffect(() => {
    const timer = setInterval(() => {
      setNow(new Date())
    }, 1000)
    return () => clearInterval(timer)
  }, [])

  // Screen Wake Lock for Phone Standby / Desk Widget mode
  useEffect(() => {
    const nav = navigator as unknown as {
      wakeLock?: { request: (type: 'screen') => Promise<WakeLockSentinelLike> }
    }
    if (!keepScreenOn || !nav.wakeLock) {
      if (wakeLockRef.current) {
        wakeLockRef.current.release().catch(() => undefined)
        wakeLockRef.current = null
      }
      return
    }

    let cancelled = false
    nav.wakeLock
      .request('screen')
      .then((sentinel) => {
        if (cancelled) {
          sentinel.release().catch(() => undefined)
        } else {
          wakeLockRef.current = sentinel
        }
      })
      .catch(() => {
        setKeepScreenOn(false)
      })

    return () => {
      cancelled = true
      if (wakeLockRef.current) {
        wakeLockRef.current.release().catch(() => undefined)
        wakeLockRef.current = null
      }
    }
  }, [keepScreenOn])

  const effectiveTime = useMemo(() => {
    if (timeOffsetMinutes === 0) return now
    return new Date(now.getTime() + timeOffsetMinutes * 60 * 1000)
  }, [now, timeOffsetMinutes])

  useEffect(() => {
    saveWidgets(widgets)
  }, [widgets])

  useEffect(() => {
    saveCustomAlbums(albums)
  }, [albums])

  const allPhotos = useMemo(() => {
    return albums.flatMap((a) => a.photos)
  }, [albums])

  const handleNextPhoto = useCallback(() => {
    if (allPhotos.length === 0) return
    const idx = allPhotos.findIndex((p) => p.url === currentPhotoUrl)
    const nextIdx = (idx + 1) % allPhotos.length
    setCurrentPhotoUrl(allPhotos[nextIdx].url)
  }, [allPhotos, currentPhotoUrl])

  const handlePrevPhoto = useCallback(() => {
    if (allPhotos.length === 0) return
    const idx = allPhotos.findIndex((p) => p.url === currentPhotoUrl)
    const prevIdx = (idx - 1 + allPhotos.length) % allPhotos.length
    setCurrentPhotoUrl(allPhotos[prevIdx].url)
  }, [allPhotos, currentPhotoUrl])

  useEffect(() => {
    if (!isAutoRotate || wallpaperMode !== 'photo' || allPhotos.length <= 1) return
    const timer = setInterval(() => {
      handleNextPhoto()
    }, rotateIntervalSec * 1000)
    return () => clearInterval(timer)
  }, [isAutoRotate, wallpaperMode, allPhotos.length, rotateIntervalSec, handleNextPhoto])

  const showToast = (msg: string) => {
    setStatusMessage(msg)
    setTimeout(() => {
      setStatusMessage(null)
    }, 3000)
  }

  const handleRefreshAll = () => {
    setNow(new Date())
    setWeatherRefreshNonce((n) => n + 1)
    showToast('All clocks and live weather refreshed.')
  }

  const handleEditFirst = () => {
    if (widgets.length > 0) {
      setEditingWidgetId(widgets[0].id)
    } else {
      showToast('No widget configured yet. Add one first.')
    }
  }

  const handleSaveWidget = (updated: WidgetInstance) => {
    setWidgets((prev) => prev.map((w) => (w.id === updated.id ? updated : w)))
    showToast(`Widget "${WIDGET_STYLES[updated.style]?.label || 'Clock'}" saved.`)
  }

  const handleAddWidget = () => {
    const newId = String(Date.now())
    const newWidget = createDefaultWidget(newId)
    if (wallpaperMode === 'photo') {
      newWidget.style = 'photo'
      newWidget.photoUrl = currentPhotoUrl
      newWidget.photoAlbumId = albums[0]?.id
    } else if (widgets.length % 2 === 1) {
      newWidget.style = 'daylight'
    }
    setWidgets((prev) => [...prev, newWidget])
    showToast('New 4×2 widget added.')
  }

  const handleDeleteWidget = (id: string, e: React.MouseEvent) => {
    e.stopPropagation()
    if (widgets.length <= 1) return
    setWidgets((prev) => prev.filter((w) => w.id !== id))
    showToast('Widget removed.')
  }

  const handleQuickStyleSwitch = (widgetId: string, styleId: WidgetStyleId) => {
    setWidgets((prev) =>
      prev.map((w) =>
        w.id === widgetId
          ? {
              ...w,
              style: styleId,
              photoUrl: styleId === 'photo' ? w.photoUrl || currentPhotoUrl : w.photoUrl,
              showWeather: styleId === 'weather',
            }
          : w
      )
    )
  }

  const handleApplyToClock = (photoUrl: string) => {
    if (widgets.length > 0) {
      setWidgets((prev) =>
        prev.map((w, idx) =>
          idx === 0
            ? {
                ...w,
                style: 'photo',
                photoUrl,
              }
            : w
        )
      )
      showToast('Applied photo as clock background theme.')
    }
  }

  const handleAddAlbum = (newAlbum: PhotoAlbum) => {
    setAlbums((prev) => [newAlbum, ...prev])
  }

  const handleAddPhotoToAlbum = (albumId: string, photo: PhotoItem) => {
    setAlbums((prev) =>
      prev.map((a) =>
        a.id === albumId ? { ...a, photos: [photo, ...a.photos] } : a
      )
    )
  }

  const handleDeletePhoto = (albumId: string, photoId: string) => {
    setAlbums((prev) =>
      prev.map((a) =>
        a.id === albumId
          ? { ...a, photos: a.photos.filter((p) => p.id !== photoId) }
          : a
      )
    )
  }

  const activeGradientBg =
    COLOR_WALLPAPERS.find((w) => w.id === selectedGradient)?.bg || COLOR_WALLPAPERS[0].bg

  const editingWidget = widgets.find((w) => w.id === editingWidgetId) || null
  const currentPhotoItem = allPhotos.find((p) => p.url === currentPhotoUrl)

  const headerDateStr = effectiveTime.toLocaleDateString('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  })

  const [isReleaseModalOpen, setIsReleaseModalOpen] = useState(false)
  const [isUpdateModalOpen, setIsUpdateModalOpen] = useState(false)
  const [currentAppVersion, setCurrentAppVersion] = useState('1.5.1')
  const [currentVersionCode] = useState(9)

  return (
    <div className="min-h-screen bg-[#070B14] text-[#F5F7FF] flex flex-col font-sans-labels selection:bg-[#6FE7D1]/30">
      {/* Top Header */}
      <header className="border-b border-[#1A2338] bg-[#0B1220]/90 backdrop-blur-md sticky top-0 z-30">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-[#1B2540] to-[#0F1524] border border-[#2E3956] flex items-center justify-center shadow-lg shadow-black/40 shrink-0">
              <Clock size={20} className="text-[#6FE7D1]" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <h1 className="font-bold text-lg tracking-tight text-[#F5F7FF] whitespace-nowrap">
                  TZ Clock
                </h1>
                <button
                  onClick={() => setIsUpdateModalOpen(true)}
                  className="text-xs font-mono-digits font-semibold text-[#6FE7D1] hover:underline whitespace-nowrap"
                  title="Open Update Center"
                >
                  v{currentAppVersion}
                </button>
              </div>
              <p className="text-xs text-[#9AA6C8] hidden sm:flex items-center gap-1.5">
                <Calendar size={12} className="text-[#6FE7D1]" />
                <span>{headerDateStr}</span>
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <PWAInstallButton />

            <button
              onClick={() => setIsReleaseModalOpen(true)}
              className="hidden lg:flex items-center gap-1.5 px-3 py-2 text-xs font-semibold rounded-xl bg-[#131B2D] hover:bg-[#1A253D] text-[#9AA6C8] hover:text-[#F5F7FF] border border-[#222E49] transition-colors whitespace-nowrap"
              title="Android APK & Release v1.5.1"
            >
              <ArrowUpCircle size={14} className="text-[#6FE7D1]" />
              <span>Android APK</span>
            </button>

            <div className="hidden sm:flex items-center bg-[#131B2D] border border-[#222E49] rounded-xl p-1 text-xs">
              <button
                onClick={() => setViewMode('launcher')}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg font-medium transition-colors ${
                  viewMode === 'launcher'
                    ? 'bg-[#1E2B47] text-[#6FE7D1] shadow-sm'
                    : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                }`}
              >
                <Smartphone size={14} />
                <span className="hidden md:inline">Phone</span>
              </button>
              <button
                onClick={() => setViewMode('standalone')}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg font-medium transition-colors ${
                  viewMode === 'standalone'
                    ? 'bg-[#1E2B47] text-[#6FE7D1] shadow-sm'
                    : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                }`}
              >
                <Eye size={14} />
                <span className="hidden md:inline">Cards</span>
              </button>
            </div>

            <button
              onClick={handleEditFirst}
              className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-[#1B2740] hover:bg-[#253554] text-[#F5F7FF] border border-[#2B3B5C] transition-colors shadow-sm whitespace-nowrap"
              title="Configure primary widget"
            >
              <Sliders size={14} />
              <span className="hidden sm:inline">Configure</span>
            </button>

            <button
              onClick={handleRefreshAll}
              className="p-2.5 text-[#9AA6C8] hover:text-[#F5F7FF] bg-[#121927] hover:bg-[#1C273E] border border-[#222E49] rounded-xl transition-colors"
              title="Refresh clocks & weather"
              aria-label="Refresh clocks and weather"
            >
              <RotateCw size={15} />
            </button>

            <button
              onClick={() => setIsFullscreen(!isFullscreen)}
              className="p-2.5 text-[#9AA6C8] hover:text-[#F5F7FF] hover:bg-[#18233A] rounded-xl transition-colors border border-[#222E49]"
              title={isFullscreen ? 'Exit Fullscreen' : 'Fullscreen Phone Clock'}
              aria-label="Toggle Fullscreen Clock"
            >
              {isFullscreen ? <Minimize2 size={15} /> : <Maximize2 size={15} />}
            </button>
          </div>
        </div>
      </header>

      {/* Status Bar Toast */}
      {statusMessage && (
        <div className="bg-[#6FE7D1]/15 border-b border-[#6FE7D1]/30 py-2 px-4 text-center text-xs font-semibold text-[#6FE7D1] animate-in slide-in-from-top-2 duration-150 flex items-center justify-center gap-2">
          <CheckCircle2 size={14} />
          <span>{statusMessage}</span>
        </div>
      )}

      {/* Fullscreen Standby / Phone Widget Mode */}
      {isFullscreen ? (
        <main className="flex-1 flex flex-col items-center justify-center p-4 sm:p-6 relative transition-all duration-300 overflow-hidden">
          {wallpaperMode === 'photo' ? (
            <div className="absolute inset-0 z-0">
              <img
                src={currentPhotoUrl}
                alt="Wallpaper"
                referrerPolicy="no-referrer"
                className="w-full h-full object-cover transition-all duration-700"
                style={{ filter: blurLevel > 0 ? `blur(${blurLevel}px)` : 'none' }}
              />
              <div
                className="absolute inset-0 bg-black transition-opacity"
                style={{ opacity: overlayOpacity }}
              />
            </div>
          ) : (
            <div className="absolute inset-0 z-0" style={{ background: activeGradientBg }} />
          )}

          <div className="absolute top-6 right-6 z-20 flex items-center gap-2">
            <button
              onClick={() => setKeepScreenOn(!keepScreenOn)}
              className={`flex items-center gap-1.5 px-3 py-2 rounded-full text-xs font-semibold backdrop-blur-md border transition-all shadow-xl ${
                keepScreenOn
                  ? 'bg-[#6FE7D1] text-[#0B1220] border-[#6FE7D1]'
                  : 'bg-black/60 text-white/85 border-white/15 hover:bg-black/80'
              }`}
              title="Keep phone screen awake while viewing clock"
            >
              <Sun size={14} />
              <span>{keepScreenOn ? 'Screen Awake' : 'Keep Awake'}</span>
            </button>

            <button
              onClick={() => {
                setKeepScreenOn(false)
                setIsFullscreen(false)
              }}
              className="p-3 rounded-full bg-black/60 text-white/80 hover:text-white hover:bg-black/80 backdrop-blur-md transition-all shadow-xl"
              title="Exit Fullscreen"
              aria-label="Exit Fullscreen"
            >
              <Minimize2 size={18} />
            </button>
          </div>

          {wallpaperMode === 'photo' && (
            <div className="absolute bottom-6 right-6 z-20 flex items-center gap-2 bg-black/50 backdrop-blur-md p-1.5 rounded-2xl border border-white/10">
              <button
                onClick={handlePrevPhoto}
                className="p-2 text-white/80 hover:text-white hover:bg-white/10 rounded-xl transition-colors"
                title="Previous photo"
              >
                <ChevronLeft size={16} />
              </button>
              <button
                onClick={() => setIsPhotoModalOpen(true)}
                className="text-[11px] font-semibold text-white/90 px-2 py-1 hover:text-[#6FE7D1]"
              >
                Albums
              </button>
              <button
                onClick={handleNextPhoto}
                className="p-2 text-white/80 hover:text-white hover:bg-white/10 rounded-xl transition-colors"
                title="Next photo"
              >
                <ChevronRight size={16} />
              </button>
            </div>
          )}

          <div className="relative z-10 w-full max-w-2xl transform transition-transform hover:scale-[1.01]">
            {widgets[0] && (
              <Widget4x2
                widget={widgets[0]}
                currentTime={effectiveTime}
                albums={albums}
                weatherRefreshNonce={weatherRefreshNonce}
                onClick={() => setEditingWidgetId(widgets[0].id)}
                className="shadow-2xl shadow-black/80"
              />
            )}
          </div>

          <div className="relative z-10 mt-6 text-xs text-white/75 font-mono-digits tracking-wider flex items-center gap-2 bg-black/40 backdrop-blur-md px-3.5 py-1.5 rounded-full border border-white/10">
            <span>Tap clock to configure</span>
            <span>·</span>
            <span>Standby Widget Ready</span>
          </div>
        </main>
      ) : (
        <main className="flex-1 max-w-7xl w-full mx-auto p-4 sm:p-6 lg:p-8 space-y-8">
          {/* Intro Bar */}
          <div className="bg-[#0E1524] border border-[#1C2740] rounded-2xl p-5 sm:p-6 shadow-xl">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div className="space-y-1.5 max-w-2xl">
                <div className="flex items-center gap-2 text-xs text-[#6FE7D1] font-semibold">
                  <span>Android 4×2 World Clock Widget</span>
                  <span aria-hidden="true">·</span>
                  <span>v{currentAppVersion}</span>
                </div>
                <h2 className="text-lg font-bold text-[#F5F7FF] tracking-tight">
                  Ready for Your Phone Home Screen & Native Android Builds
                </h2>
                <p className="text-xs sm:text-sm text-[#9AA6C8] leading-relaxed">
                  Install directly to your phone as an offline PWA clock, or compile the native Kotlin{' '}
                  <code className="text-[#6FE7D1]">android/</code> AppWidget project for your Android home screen with persistent settings, live Open-Meteo weather, and rotating album backgrounds.
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <button
                  onClick={() => setIsPhotoModalOpen(true)}
                  className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-[#1A253C] hover:bg-[#253554] text-[#6FE7D1] border border-[#2B3C5E] transition-colors"
                >
                  <ImageIcon size={14} />
                  <span>Photo Albums</span>
                </button>

                <button
                  onClick={() => setIsReleaseModalOpen(true)}
                  className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-[#1A253C] hover:bg-[#253554] text-[#F5F7FF] border border-[#2B3C5E] transition-colors"
                >
                  <Smartphone size={14} />
                  <span>APK Build Info</span>
                </button>

                <button
                  onClick={handleAddWidget}
                  className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0B1220] transition-colors shadow-lg shadow-[#6FE7D1]/15"
                >
                  <Plus size={15} strokeWidth={2.5} />
                  <span>Add 4×2 Widget</span>
                </button>
              </div>
            </div>
          </div>

          {/* Launcher Simulator or Cards */}
          {viewMode === 'launcher' ? (
            <div className="space-y-4">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="flex items-center gap-2 text-sm font-bold text-[#F5F7FF]">
                  <Smartphone size={16} className="text-[#6FE7D1]" />
                  <span>Android Home Screen Preview</span>
                  {wallpaperMode === 'photo' && currentPhotoItem && (
                    <span className="text-xs font-normal text-[#9AA6C8] hidden md:inline truncate max-w-xs">
                      · {currentPhotoItem.title}
                    </span>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-2 text-xs">
                  <div className="flex items-center bg-[#121927] p-1 rounded-xl border border-[#212E47]">
                    <button
                      onClick={() => setWallpaperMode('photo')}
                      className={`flex items-center gap-1 px-2.5 py-1 rounded-lg font-medium transition-colors ${
                        wallpaperMode === 'photo'
                          ? 'bg-[#1E2B47] text-[#6FE7D1]'
                          : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                      }`}
                    >
                      <ImageIcon size={13} />
                      <span>Albums</span>
                    </button>
                    <button
                      onClick={() => setWallpaperMode('gradient')}
                      className={`flex items-center gap-1 px-2.5 py-1 rounded-lg font-medium transition-colors ${
                        wallpaperMode === 'gradient'
                          ? 'bg-[#1E2B47] text-[#6FE7D1]'
                          : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                      }`}
                    >
                      <span>Colors</span>
                    </button>
                  </div>

                  {wallpaperMode === 'photo' ? (
                    <div className="flex items-center gap-1 bg-[#121927] p-1 rounded-xl border border-[#212E47]">
                      <button
                        onClick={handlePrevPhoto}
                        className="p-1 hover:bg-[#1E2B47] rounded text-[#9AA6C8] hover:text-[#F5F7FF]"
                        title="Previous photo"
                      >
                        <ChevronLeft size={15} />
                      </button>
                      <button
                        onClick={() => setIsPhotoModalOpen(true)}
                        className="text-[11px] font-semibold text-[#6FE7D1] px-2 py-0.5 hover:underline"
                      >
                        Browse
                      </button>
                      <button
                        onClick={handleNextPhoto}
                        className="p-1 hover:bg-[#1E2B47] rounded text-[#9AA6C8] hover:text-[#F5F7FF]"
                        title="Next photo"
                      >
                        <ChevronRight size={15} />
                      </button>
                    </div>
                  ) : (
                    <div className="flex items-center gap-1 bg-[#121927] p-1 rounded-xl border border-[#212E47]">
                      {COLOR_WALLPAPERS.map((wp) => (
                        <button
                          key={wp.id}
                          onClick={() => setSelectedGradient(wp.id)}
                          className={`w-5 h-5 rounded-lg border transition-all ${
                            selectedGradient === wp.id
                              ? 'border-[#6FE7D1] scale-110'
                              : 'border-transparent opacity-60 hover:opacity-100'
                          }`}
                          style={{ background: wp.bg }}
                          title={wp.label}
                        />
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <div className="relative rounded-3xl p-4 sm:p-8 min-h-[540px] flex flex-col justify-between border border-[#293656] shadow-2xl transition-all duration-300 overflow-hidden">
                {wallpaperMode === 'photo' ? (
                  <div className="absolute inset-0 z-0">
                    <img
                      src={currentPhotoUrl}
                      alt="Wallpaper"
                      referrerPolicy="no-referrer"
                      className="w-full h-full object-cover transition-all duration-700"
                      style={{ filter: blurLevel > 0 ? `blur(${blurLevel}px)` : 'none' }}
                    />
                    <div
                      className="absolute inset-0 bg-black transition-opacity"
                      style={{ opacity: overlayOpacity }}
                    />
                  </div>
                ) : (
                  <div className="absolute inset-0 z-0" style={{ background: activeGradientBg }} />
                )}

                {/* Status Bar */}
                <div className="relative z-10 flex items-center justify-between text-[11px] font-mono-digits text-white/90 px-3 py-1 mb-6 select-none bg-black/25 backdrop-blur-sm rounded-full border border-white/10">
                  <div className="font-bold flex items-center gap-2">
                    <span>
                      {effectiveTime.toLocaleTimeString([], {
                        hour: '2-digit',
                        minute: '2-digit',
                        hour12: false,
                      })}
                    </span>
                    <span className="opacity-60">·</span>
                    <span className="font-sans-labels font-medium text-[10px] uppercase tracking-wider text-white/80">
                      {effectiveTime.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' })}
                    </span>
                  </div>
                  <div className="flex items-center gap-2">
                    <span>5G</span>
                    <div className="w-5 h-2.5 rounded-sm border border-white/70 flex items-center p-0.5">
                      <div className="w-full h-full bg-white/90 rounded-2xs" />
                    </div>
                  </div>
                </div>

                {/* Widgets */}
                <div className="relative z-10 flex-1 flex flex-col items-center justify-center space-y-6 max-w-xl mx-auto w-full">
                  {widgets.map((widget) => (
                    <div key={widget.id} className="w-full relative group">
                      <Widget4x2
                        widget={widget}
                        currentTime={effectiveTime}
                        albums={albums}
                        weatherRefreshNonce={weatherRefreshNonce}
                        onClick={() => setEditingWidgetId(widget.id)}
                        className="shadow-2xl shadow-black/70"
                      />

                      <div className="mt-2.5 flex items-center justify-between px-2 text-xs text-white/70 bg-black/30 backdrop-blur-md rounded-xl p-1.5 border border-white/10">
                        <div className="flex items-center gap-1.5">
                          <span className="text-[10px] uppercase tracking-wider font-semibold text-white/70">
                            Theme:
                          </span>
                          <div className="flex items-center gap-1 flex-wrap">
                            {ALL_STYLES.map((st) => (
                              <button
                                key={st.id}
                                onClick={() => handleQuickStyleSwitch(widget.id, st.id)}
                                className={`text-[10px] px-2 py-0.5 rounded-md transition-all ${
                                  widget.style === st.id
                                    ? 'bg-white/25 text-white font-bold border border-white/40'
                                    : 'hover:bg-white/10 text-white/60'
                                }`}
                              >
                                {st.label.split(' ')[0]}
                              </button>
                            ))}
                          </div>
                        </div>

                        {widgets.length > 1 && (
                          <button
                            onClick={(e) => handleDeleteWidget(widget.id, e)}
                            className="text-red-400 hover:text-red-300 p-1 hover:bg-black/30 rounded-md transition-colors"
                            title="Remove widget"
                          >
                            <Trash2 size={13} />
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>

                {/* Dock */}
                <div className="relative z-10 mt-8 pt-4 flex items-center justify-around max-w-sm mx-auto w-full select-none opacity-85">
                  <button
                    onClick={() => setIsFullscreen(true)}
                    className="w-11 h-11 rounded-2xl bg-[#18223C]/90 flex items-center justify-center shadow-lg text-[#6FE7D1] border border-white/20"
                    title="Open Fullscreen Clock"
                  >
                    <Clock size={18} />
                  </button>
                  <button
                    onClick={() => setIsPhotoModalOpen(true)}
                    className="w-11 h-11 rounded-2xl bg-[#18223C]/90 flex items-center justify-center shadow-lg text-[#F5F7FF] border border-white/20"
                    title="Manage Photo Albums"
                  >
                    <ImageIcon size={18} />
                  </button>
                  <button
                    onClick={handleEditFirst}
                    className="w-11 h-11 rounded-2xl bg-[#18223C]/90 flex items-center justify-center shadow-lg text-[#F5F7FF] border border-white/20"
                    title="Configure Widget"
                  >
                    <Sliders size={18} />
                  </button>
                </div>
              </div>
            </div>
          ) : (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-[#F5F7FF] flex items-center gap-2">
                  <Eye size={16} className="text-[#6FE7D1]" />
                  <span>Standalone Widget Cards</span>
                </h3>
                <span className="text-xs text-[#9AA6C8]">
                  Tap any widget to open settings
                </span>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                {widgets.map((widget) => (
                  <div
                    key={widget.id}
                    className="p-5 rounded-3xl bg-[#0D1424] border border-[#1F2C47] space-y-3"
                  >
                    <div className="flex items-center justify-between text-xs text-[#9AA6C8]">
                      <span className="font-semibold text-[#F5F7FF]">
                        {WIDGET_STYLES[widget.style]?.label}
                      </span>
                      <button
                        onClick={() => setEditingWidgetId(widget.id)}
                        className="text-[#6FE7D1] hover:underline flex items-center gap-1 font-semibold"
                      >
                        <Sliders size={12} />
                        Configure
                      </button>
                    </div>

                    <Widget4x2
                      widget={widget}
                      currentTime={effectiveTime}
                      albums={albums}
                      weatherRefreshNonce={weatherRefreshNonce}
                      onClick={() => setEditingWidgetId(widget.id)}
                    />
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Time Simulator */}
          <div className="bg-[#0E1524] border border-[#1C2740] rounded-2xl p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <div className="w-9 h-9 rounded-xl bg-[#172238] border border-[#26375A] flex items-center justify-center text-[#6FE7D1]">
                <Clock size={18} />
              </div>
              <div>
                <div className="text-xs font-semibold text-[#9AA6C8] uppercase tracking-wider">
                  Live Clock & DST Simulator
                </div>
                <div className="text-sm font-mono-digits font-bold text-[#F5F7FF] mt-0.5">
                  {effectiveTime.toISOString().replace('T', ' ').slice(0, 19)} UTC
                  {timeOffsetMinutes !== 0 && (
                    <span className="text-[#6FE7D1] ml-2 text-xs">
                      ({timeOffsetMinutes > 0 ? `+${timeOffsetMinutes}m` : `${timeOffsetMinutes}m`})
                    </span>
                  )}
                </div>
              </div>
            </div>

            <div className="flex items-center gap-2">
              <input
                type="range"
                min="-720"
                max="720"
                step="30"
                value={timeOffsetMinutes}
                onChange={(e) => setTimeOffsetMinutes(Number(e.target.value))}
                className="w-36 sm:w-48 accent-[#6FE7D1]"
                title="Shift time to test day roll-overs and timezone offsets"
              />
              {timeOffsetMinutes !== 0 && (
                <button
                  onClick={() => setTimeOffsetMinutes(0)}
                  className="px-2.5 py-1 text-xs font-semibold rounded-lg bg-[#1B2740] hover:bg-[#253554] text-[#6FE7D1] border border-[#2B3B5C] transition-colors"
                >
                  Live
                </button>
              )}
            </div>
          </div>

          {/* Themes Strip */}
          <div className="bg-[#0E1524] border border-[#1C2740] rounded-2xl p-5 space-y-4">
            <div>
              <h3 className="text-sm font-bold text-[#F5F7FF] flex items-center gap-2">
                <Sparkles size={16} className="text-[#6FE7D1]" />
                <span>Widget Themes (All 7 Styles)</span>
              </h3>
              <p className="text-xs text-[#9AA6C8] mt-0.5">
                Midnight Glass, Porcelain Daylight, Mono Graphite, Aurora Night, Warm Paper, Photo Album, and Live Visual Weather
              </p>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-7 gap-3">
              {ALL_STYLES.map((style) => {
                const sampleWidget: WidgetInstance = {
                  id: `preview-${style.id}`,
                  kind: 'wide_4x2',
                  style: style.id,
                  slots: [null, 'Europe/Stockholm', 'Asia/Qatar', 'Asia/Singapore', 'Australia/Brisbane'],
                  isInitialized: true,
                  showDate: true,
                  dateFormat: 'weekdayDate',
                  photoUrl: currentPhotoUrl,
                  photoDimming: 0.45,
                  showWeather: style.id === 'weather',
                }
                const isActive = widgets[0]?.style === style.id

                return (
                  <button
                    key={style.id}
                    onClick={() => {
                      if (widgets[0]) {
                        handleQuickStyleSwitch(widgets[0].id, style.id)
                        showToast(`Switched primary widget to ${style.label}.`)
                      }
                    }}
                    className={`text-left p-2.5 rounded-2xl border transition-all flex flex-col justify-between ${
                      isActive
                        ? 'border-[#6FE7D1] ring-2 ring-[#6FE7D1]/30 bg-[#162238]'
                        : 'border-[#1C2740] hover:border-[#2C3B5E] bg-[#121927]'
                    }`}
                  >
                    <div className="scale-75 origin-top-left -mr-[33%] -mb-[25%] pointer-events-none">
                      <Widget4x2
                        widget={sampleWidget}
                        currentTime={effectiveTime}
                        albums={albums}
                        showEditHint={false}
                      />
                    </div>
                    <div className="pt-2 border-t border-[#1F2B44] mt-2 flex items-center justify-between w-full">
                      <span className="text-xs font-bold text-[#F5F7FF] truncate">
                        {style.label}
                      </span>
                      {isActive && (
                        <span className="text-[10px] text-[#6FE7D1] font-semibold">Active</span>
                      )}
                    </div>
                  </button>
                )
              })}
            </div>
          </div>

          <div className="p-4 rounded-xl bg-[#0B101C] border border-[#172033] text-xs text-[#7A88A8] space-y-1">
            <div className="flex items-center gap-1.5 font-semibold text-[#9AA6C8]">
              <Info size={13} />
              <span>TZ Clock v{currentAppVersion} — Phone PWA & Native Android AppWidget</span>
            </div>
            <p>
              Web preview works offline as an installable PWA with Wake Lock standby clock mode. Native Kotlin home-screen 4×2 AppWidget source code lives in <code className="text-[#6FE7D1]">android/</code> for building a signed APK in Android Studio or GitHub Actions.
            </p>
          </div>
        </main>
      )}

      {editingWidget && (
        <WidgetConfigModal
          isOpen={true}
          widget={editingWidget}
          albums={albums}
          currentTime={effectiveTime}
          onSave={handleSaveWidget}
          onClose={() => setEditingWidgetId(null)}
        />
      )}

      <PhotoAlbumModal
        isOpen={isPhotoModalOpen}
        albums={albums}
        currentPhotoUrl={currentPhotoUrl}
        isAutoRotate={isAutoRotate}
        rotateIntervalSec={rotateIntervalSec}
        overlayOpacity={overlayOpacity}
        blurLevel={blurLevel}
        onSelectPhoto={(url) => {
          setCurrentPhotoUrl(url)
          setWallpaperMode('photo')
        }}
        onApplyToClock={handleApplyToClock}
        onToggleAutoRotate={setIsAutoRotate}
        onChangeInterval={setRotateIntervalSec}
        onChangeOverlayOpacity={setOverlayOpacity}
        onChangeBlurLevel={setBlurLevel}
        onAddAlbum={handleAddAlbum}
        onAddPhotoToAlbum={handleAddPhotoToAlbum}
        onDeletePhoto={handleDeletePhoto}
        onClose={() => setIsPhotoModalOpen(false)}
      />

      <GithubReleaseModal
        isOpen={isReleaseModalOpen}
        onClose={() => setIsReleaseModalOpen(false)}
        onOpenUpdateCenter={() => setIsUpdateModalOpen(true)}
      />

      <UpdateManagerModal
        isOpen={isUpdateModalOpen}
        currentVersion={currentAppVersion}
        currentVersionCode={currentVersionCode}
        onVersionUpdated={(newVer) => setCurrentAppVersion(newVer)}
        onClose={() => setIsUpdateModalOpen(false)}
      />

      <OfflineIndicator />
    </div>
  )
}
