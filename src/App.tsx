import React, { useState, useEffect, useMemo, useCallback } from 'react'
import { WidgetInstance, WidgetStyleId, PhotoAlbum, PhotoItem, WeatherCondition } from './types/widget'
import { loadWidgets, saveWidgets, createDefaultWidget } from './utils/storage'
import { WIDGET_STYLES, ALL_STYLES } from './data/widgetStyles'
import { loadCustomAlbums, saveCustomAlbums } from './data/photoAlbums'
import { Widget4x2 } from './components/Widget4x2'
import { WidgetConfigModal } from './components/WidgetConfigModal'
import { PhotoAlbumModal } from './components/PhotoAlbumModal'
import { GithubReleaseModal } from './components/GithubReleaseModal'
import { UpdateManagerModal } from './components/UpdateManagerModal'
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
} from 'lucide-react'

// Home screen solid/gradient wallpaper choices
const COLOR_WALLPAPERS = [
  { id: 'dark-nebula', label: 'Dark Nebula', bg: 'linear-gradient(145deg, #0d1222 0%, #151d36 50%, #090e1a 100%)' },
  { id: 'slate-minimal', label: 'Slate Minimal', bg: 'linear-gradient(180deg, #181d28 0%, #10141d 100%)' },
  { id: 'aurora-dusk', label: 'Aurora Dusk', bg: 'linear-gradient(135deg, #131d36 0%, #1f2b52 50%, #2b1d3d 100%)' },
  { id: 'sunset-amber', label: 'Warm Sunset', bg: 'linear-gradient(160deg, #2a1b24 0%, #1a1520 60%, #0f1016 100%)' },
]

export default function App() {
  const [widgets, setWidgets] = useState<WidgetInstance[]>(() => loadWidgets())
  const [editingWidgetId, setEditingWidgetId] = useState<string | null>(null)
  const [statusMessage, setStatusMessage] = useState<string | null>(null)
  const [isFullscreen, setIsFullscreen] = useState(false)
  const [viewMode, setViewMode] = useState<'launcher' | 'standalone'>('launcher')

  // Wallpaper mode: 'photo' (Google Photo album) or 'gradient'
  const [wallpaperMode, setWallpaperMode] = useState<'photo' | 'gradient'>('photo')
  const [selectedGradient, setSelectedGradient] = useState(COLOR_WALLPAPERS[0].id)

  // Photo Albums state
  const [albums, setAlbums] = useState<PhotoAlbum[]>(() => loadCustomAlbums())
  const [currentPhotoUrl, setCurrentPhotoUrl] = useState<string>(() => {
    const loaded = loadCustomAlbums()
    return loaded[0]?.photos[0]?.url || 'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1920&q=85'
  })
  const [isPhotoModalOpen, setIsPhotoModalOpen] = useState(false)
  const [isAutoRotate, setIsAutoRotate] = useState(true)
  const [rotateIntervalSec, setRotateIntervalSec] = useState(30)
  const [overlayOpacity, setOverlayOpacity] = useState(0.35)
  const [blurLevel, setBlurLevel] = useState(0)

  // Clock state: live ticking date
  const [now, setNow] = useState<Date>(new Date())
  const [timeOffsetMinutes, setTimeOffsetMinutes] = useState<number>(0)

  // Live timer tick every 1000ms
  useEffect(() => {
    const timer = setInterval(() => {
      setNow(new Date())
    }, 1000)
    return () => clearInterval(timer)
  }, [])

  // Effective time considering manual offset
  const effectiveTime = useMemo(() => {
    if (timeOffsetMinutes === 0) return now
    return new Date(now.getTime() + timeOffsetMinutes * 60 * 1000)
  }, [now, timeOffsetMinutes])

  // Persist widgets to storage on change
  useEffect(() => {
    saveWidgets(widgets)
  }, [widgets])

  // Persist albums to storage on change
  useEffect(() => {
    saveCustomAlbums(albums)
  }, [albums])

  // All photos flat list for rotation
  const allPhotos = useMemo(() => {
    return albums.flatMap((a) => a.photos)
  }, [albums])

  // Cycle to next photo in album
  const handleNextPhoto = useCallback(() => {
    if (allPhotos.length === 0) return
    const idx = allPhotos.findIndex((p) => p.url === currentPhotoUrl)
    const nextIdx = (idx + 1) % allPhotos.length
    setCurrentPhotoUrl(allPhotos[nextIdx].url)
  }, [allPhotos, currentPhotoUrl])

  // Cycle to previous photo in album
  const handlePrevPhoto = useCallback(() => {
    if (allPhotos.length === 0) return
    const idx = allPhotos.findIndex((p) => p.url === currentPhotoUrl)
    const prevIdx = (idx - 1 + allPhotos.length) % allPhotos.length
    setCurrentPhotoUrl(allPhotos[prevIdx].url)
  }, [allPhotos, currentPhotoUrl])

  // Auto-rotate slideshow effect
  useEffect(() => {
    if (!isAutoRotate || wallpaperMode !== 'photo' || allPhotos.length <= 1) return
    const timer = setInterval(() => {
      handleNextPhoto()
    }, rotateIntervalSec * 1000)
    return () => clearInterval(timer)
  }, [isAutoRotate, wallpaperMode, allPhotos.length, rotateIntervalSec, handleNextPhoto])

  // Handle Refresh All (MainActivity.kt)
  const handleRefreshAll = () => {
    setNow(new Date())
    setStatusMessage('All widgets redrawn.')
    setTimeout(() => {
      setStatusMessage(null)
    }, 3000)
  }

  // Handle Edit First Widget (MainActivity.kt)
  const handleEditFirst = () => {
    if (widgets.length > 0) {
      setEditingWidgetId(widgets[0].id)
    } else {
      setStatusMessage('No widget installed yet. Add one first.')
      setTimeout(() => setStatusMessage(null), 3000)
    }
  }

  // Handle save from config modal
  const handleSaveWidget = (updated: WidgetInstance) => {
    setWidgets((prev) =>
      prev.map((w) => (w.id === updated.id ? updated : w))
    )
    setStatusMessage(`Widget "${WIDGET_STYLES[updated.style]?.label}" saved.`)
    setTimeout(() => setStatusMessage(null), 3000)
  }

  // Add an additional widget instance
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
    newWidget.showDate = true
    newWidget.dateFormat = 'weekdayDate'
    newWidget.showWeather = true
    setWidgets((prev) => [...prev, newWidget])
    setStatusMessage('New 4×2 widget added.')
    setTimeout(() => setStatusMessage(null), 3000)
  }

  // Delete widget instance
  const handleDeleteWidget = (id: string, e: React.MouseEvent) => {
    e.stopPropagation()
    if (widgets.length <= 1) return
    setWidgets((prev) => prev.filter((w) => w.id !== id))
    setStatusMessage('Widget removed.')
    setTimeout(() => setStatusMessage(null), 3000)
  }

  // Quick style switch for active widget
  const handleQuickStyleSwitch = (widgetId: string, styleId: WidgetStyleId) => {
    setWidgets((prev) =>
      prev.map((w) =>
        w.id === widgetId
          ? {
              ...w,
              style: styleId,
              photoUrl: styleId === 'photo' ? (w.photoUrl || currentPhotoUrl) : w.photoUrl,
            }
          : w
      )
    )
  }

  // Quick weather condition / unit switch for active widget
  const handleQuickWeatherChange = (
    widgetId: string,
    simulatedCondition: WeatherCondition | 'auto'
  ) => {
    setWidgets((prev) =>
      prev.map((w) => (w.id === widgetId ? { ...w, simulatedCondition } : w))
    )
  }

  const handleToggleTempUnit = (widgetId: string) => {
    setWidgets((prev) =>
      prev.map((w) =>
        w.id === widgetId ? { ...w, tempUnit: w.tempUnit === 'F' ? 'C' : 'F' } : w
      )
    )
  }

  // Directly set a photo as the background of the primary clock widget
  const handleApplyToClock = (photoUrl: string) => {
    const matchedAlbum = albums.find((a) => a.photos.some((p) => p.url === photoUrl))
    if (widgets.length > 0) {
      setWidgets((prev) =>
        prev.map((w, idx) =>
          idx === 0
            ? {
                ...w,
                style: 'photo',
                photoUrl,
                photoAlbumId: matchedAlbum?.id || w.photoAlbumId,
              }
            : w
        )
      )
      setStatusMessage('Applied photo as clock background theme!')
      setTimeout(() => setStatusMessage(null), 3000)
    }
  }

  // Album management handlers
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

  // Current formatted date string for status header
  const headerDateStr = effectiveTime.toLocaleDateString('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  })

  const [isReleaseModalOpen, setIsReleaseModalOpen] = useState(false)
  const [isUpdateModalOpen, setIsUpdateModalOpen] = useState(false)
  const [currentAppVersion, setCurrentAppVersion] = useState('1.5.0')
  const [currentVersionCode] = useState(8)

  return (
    <div className="min-h-screen bg-[#070B14] text-[#F5F7FF] flex flex-col font-sans-labels selection:bg-[#6FE7D1]/30">
      {/* Top Header / App Shell */}
      <header className="border-b border-[#1A2338] bg-[#0B1220]/90 backdrop-blur-md sticky top-0 z-30">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-[#1B2540] to-[#0F1524] border border-[#2E3956] flex items-center justify-center shadow-lg shadow-black/40">
              <Clock size={20} className="text-[#6FE7D1]" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="font-bold text-lg tracking-tight text-[#F5F7FF]">TZ Clock</h1>
                <button
                  onClick={() => setIsUpdateModalOpen(true)}
                  className="text-[10px] font-mono-digits font-bold px-2 py-0.5 rounded-full bg-[#18233C] hover:bg-[#6FE7D1]/20 text-[#6FE7D1] border border-[#2A3756] transition-colors flex items-center gap-1"
                  title="In-App Update Center — Click to check for updates"
                >
                  <ArrowUpCircle size={11} />
                  <span>v{currentAppVersion}</span>
                </button>
              </div>
              <p className="text-xs text-[#9AA6C8] hidden sm:flex items-center gap-1.5">
                <Calendar size={12} className="text-[#6FE7D1]" />
                <span>{headerDateStr}</span>
              </p>
            </div>
          </div>

          {/* Action buttons matching MainActivity + Photo Album + Update controls */}
          <div className="flex items-center gap-2 sm:gap-3">
            {/* Check for Updates Button */}
            <button
              onClick={() => setIsUpdateModalOpen(true)}
              className="flex items-center gap-1.5 px-3 py-2 text-xs font-semibold rounded-xl bg-[#17233B] hover:bg-[#203152] text-[#6FE7D1] border border-[#2B3E63] transition-colors shadow-sm"
              title="Check for In-App Updates"
            >
              <ArrowUpCircle size={14} />
              <span className="hidden md:inline">Check Updates</span>
            </button>
            {/* GitHub Release Button */}
            <button
              onClick={() => setIsReleaseModalOpen(true)}
              className="hidden lg:flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-xl bg-[#131B2D] hover:bg-[#1A253D] text-[#9AA6C8] hover:text-[#F5F7FF] border border-[#222E49] transition-colors"
              title="GitHub Release v1.5.0 Details"
            >
              <span>GitHub Release v1.5.0</span>
            </button>
            {/* View Mode Toggle */}
            <div className="flex items-center bg-[#131B2D] border border-[#222E49] rounded-xl p-1 text-xs">
              <button
                onClick={() => setViewMode('launcher')}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg font-medium transition-colors ${
                  viewMode === 'launcher'
                    ? 'bg-[#1E2B47] text-[#6FE7D1] shadow-sm'
                    : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                }`}
              >
                <Smartphone size={14} />
                <span className="hidden md:inline">Launcher</span>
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

            {/* Google Photos Album Button */}
            <button
              onClick={() => setIsPhotoModalOpen(true)}
              className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-gradient-to-r from-[#17254A] to-[#1E3663] hover:from-[#1F3366] hover:to-[#284882] text-[#6FE7D1] border border-[#2E487E] transition-all shadow-sm"
              title="Google Photos Album Wallpapers & Backgrounds"
            >
              <ImageIcon size={14} />
              <span className="hidden sm:inline">Google Photos</span>
            </button>

            <button
              onClick={handleEditFirst}
              className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-[#1B2740] hover:bg-[#253554] text-[#F5F7FF] border border-[#2B3B5C] transition-colors shadow-sm"
              title="Edit primary widget"
            >
              <Sliders size={14} />
              <span>Edit widget</span>
            </button>

            <button
              onClick={handleRefreshAll}
              className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-[#121927] hover:bg-[#1C273E] text-[#9AA6C8] hover:text-[#F5F7FF] border border-[#222E49] transition-colors"
              title="Redraw all widgets"
            >
              <RotateCw size={14} />
              <span className="hidden sm:inline">Refresh all</span>
            </button>

            <button
              onClick={() => setIsFullscreen(!isFullscreen)}
              className="p-2 text-[#9AA6C8] hover:text-[#F5F7FF] hover:bg-[#18233A] rounded-xl transition-colors border border-[#222E49]"
              title={isFullscreen ? 'Exit Fullscreen' : 'Fullscreen Desk Clock'}
            >
              {isFullscreen ? <Minimize2 size={16} /> : <Maximize2 size={16} />}
            </button>
          </div>
        </div>
      </header>

      {/* Status Bar / Toast Notification */}
      {statusMessage && (
        <div className="bg-[#6FE7D1]/15 border-b border-[#6FE7D1]/30 py-2 px-4 text-center text-xs font-semibold text-[#6FE7D1] animate-in slide-in-from-top-2 duration-150 flex items-center justify-center gap-2">
          <CheckCircle2 size={14} />
          <span>{statusMessage}</span>
        </div>
      )}

      {/* Fullscreen Mode */}
      {isFullscreen ? (
        <main className="flex-1 flex flex-col items-center justify-center p-6 relative transition-all duration-300 overflow-hidden">
          {/* Photo or Gradient Background */}
          {wallpaperMode === 'photo' ? (
            <div className="absolute inset-0 z-0">
              <img
                src={currentPhotoUrl}
                alt="Wallpaper"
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

          <button
            onClick={() => setIsFullscreen(false)}
            className="absolute top-6 right-6 z-20 p-3 rounded-full bg-black/60 text-white/80 hover:text-white hover:bg-black/80 backdrop-blur-md transition-all shadow-xl"
            title="Exit Fullscreen (Esc)"
          >
            <Minimize2 size={20} />
          </button>

          {/* Quick photo flick buttons in fullscreen */}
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
                onClick={() => setEditingWidgetId(widgets[0].id)}
                className="shadow-2xl shadow-black/80"
              />
            )}
          </div>

          <div className="relative z-10 mt-6 text-xs text-white/70 font-mono-digits tracking-wider flex items-center gap-2 bg-black/40 backdrop-blur-md px-3 py-1 rounded-full border border-white/10">
            <span>Tap widget to configure</span>
            <span>·</span>
            <span>Day & Date enabled</span>
          </div>
        </main>
      ) : (
        <main className="flex-1 max-w-7xl w-full mx-auto p-4 sm:p-6 lg:p-8 space-y-8">
          {/* Main Informational Card (matching MainActivity & strings.xml) */}
          <div className="bg-[#0E1524] border border-[#1C2740] rounded-2xl p-5 sm:p-6 shadow-xl relative overflow-hidden">
            <div className="absolute top-0 right-0 w-80 h-80 bg-[#6FE7D1]/5 rounded-full blur-3xl pointer-events-none" />
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 relative z-10">
              <div className="space-y-1.5 max-w-2xl">
                <div className="flex items-center gap-2">
                  <span className="w-2 h-2 rounded-full bg-[#6FE7D1] animate-pulse" />
                  <h2 className="text-base font-bold text-[#F5F7FF] tracking-tight">
                    Android 4×2 World Clock Widget
                  </h2>
                  <span className="text-[10px] font-bold bg-[#6FE7D1]/15 text-[#6FE7D1] px-2 py-0.5 rounded-full border border-[#6FE7D1]/20">
                    Day & Date + Photo Backgrounds
                  </span>
                </div>
                <p className="text-xs sm:text-sm text-[#9AA6C8] leading-relaxed">
                  One clean, 24-hour home-screen clock with centered local time, full day and date,
                  plus four secondary city clocks. Connect your Google Photos album, enjoy automatic
                  wallpaper slideshows, and try the translucent Frosted Glass ambient style.
                </p>
              </div>

              {/* Quick Toolbar */}
              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <button
                  onClick={() => setIsPhotoModalOpen(true)}
                  className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl bg-[#1A253C] hover:bg-[#253554] text-[#6FE7D1] border border-[#2B3C5E] transition-colors"
                >
                  <ImageIcon size={14} />
                  <span>Google Photos Album</span>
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

          {/* Home Screen Simulator or Standalone Showcase */}
          {viewMode === 'launcher' ? (
            /* Launcher Simulator */
            <div className="space-y-4">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="flex items-center gap-2 text-sm font-bold text-[#F5F7FF]">
                  <Smartphone size={16} className="text-[#6FE7D1]" />
                  <span>Android Home Screen Simulation</span>
                  {wallpaperMode === 'photo' && currentPhotoItem && (
                    <span className="text-xs font-normal text-[#9AA6C8] hidden md:inline truncate max-w-xs">
                      · {currentPhotoItem.title}
                    </span>
                  )}
                </div>

                {/* Wallpaper Source Switcher & Album Controls */}
                <div className="flex flex-wrap items-center gap-2 text-xs">
                  {/* Mode buttons: Photo vs Solid/Gradient */}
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
                      <span>Google Photos</span>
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
                        title="Previous photo in album"
                      >
                        <ChevronLeft size={15} />
                      </button>
                      <button
                        onClick={() => setIsPhotoModalOpen(true)}
                        className="text-[11px] font-semibold text-[#6FE7D1] px-2 py-0.5 hover:underline"
                        title="Manage Google Photo albums and settings"
                      >
                        Browse Photos
                      </button>
                      <button
                        onClick={handleNextPhoto}
                        className="p-1 hover:bg-[#1E2B47] rounded text-[#9AA6C8] hover:text-[#F5F7FF]"
                        title="Next photo in album"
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

              {/* Android Phone Mockup Frame */}
              <div className="relative rounded-3xl p-4 sm:p-8 min-h-[540px] flex flex-col justify-between border border-[#293656] shadow-2xl transition-all duration-300 overflow-hidden">
                {/* Background rendering (Photo or Gradient) */}
                {wallpaperMode === 'photo' ? (
                  <div className="absolute inset-0 z-0">
                    <img
                      src={currentPhotoUrl}
                      alt="Wallpaper"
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

                {/* Android Status Bar */}
                <div className="relative z-10 flex items-center justify-between text-[11px] font-mono-digits text-white/90 px-3 py-1 mb-6 select-none bg-black/20 backdrop-blur-sm rounded-full border border-white/10">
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
                    <span>●●●</span>
                    <div className="w-5 h-2.5 rounded-sm border border-white/70 flex items-center p-0.5">
                      <div className="w-full h-full bg-white/90 rounded-2xs" />
                    </div>
                  </div>
                </div>

                {/* Widgets Container */}
                <div className="relative z-10 flex-1 flex flex-col items-center justify-center space-y-6 max-w-xl mx-auto w-full">
                  {widgets.map((widget) => (
                    <div key={widget.id} className="w-full relative group">
                      <Widget4x2
                        widget={widget}
                        currentTime={effectiveTime}
                        albums={albums}
                        onClick={() => setEditingWidgetId(widget.id)}
                        className="shadow-2xl shadow-black/70"
                      />

                      {/* Widget overlay controls */}
                      <div className="mt-2.5 flex flex-col gap-1.5 px-2 text-xs text-white/70 bg-black/35 backdrop-blur-md rounded-xl p-2 border border-white/10">
                        <div className="flex items-center justify-between gap-2">
                          <div className="flex items-center gap-1.5 min-w-0">
                            <span className="text-[10px] uppercase tracking-wider font-semibold text-white/70 shrink-0">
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

                          <div className="flex items-center gap-1 shrink-0">
                            <button
                              onClick={() => handleToggleTempUnit(widget.id)}
                              className="text-[10px] font-mono-digits font-bold px-2 py-0.5 rounded-md bg-white/10 hover:bg-white/20 text-[#6FE7D1] transition-colors"
                              title="Toggle °C / °F temperature unit"
                            >
                              °{widget.tempUnit || 'C'}
                            </button>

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

                        {/* Quick Weather Look Switcher when Live Visual Weather theme is active */}
                        {widget.style === 'weather' && (
                          <div className="flex items-center gap-1 flex-wrap pt-1.5 border-t border-white/10">
                            <span className="text-[10px] uppercase tracking-wider font-semibold text-amber-200/90 mr-1">
                              Weather:
                            </span>
                            {(
                              [
                                { id: 'auto', label: 'Live' },
                                { id: 'clear_day', label: '☀️ Sunny' },
                                { id: 'clear_night', label: '🌙 Night' },
                                { id: 'partly_cloudy', label: '⛅ Clouds' },
                                { id: 'cloudy', label: '☁️ Overcast' },
                                { id: 'rain', label: '🌧️ Rain' },
                                { id: 'thunderstorm', label: '⛈️ Storm' },
                                { id: 'snow', label: '❄️ Snow' },
                                { id: 'fog', label: '🌫️ Fog' },
                              ] as { id: WeatherCondition | 'auto'; label: string }[]
                            ).map((cond) => (
                              <button
                                key={cond.id}
                                onClick={() => handleQuickWeatherChange(widget.id, cond.id)}
                                className={`text-[10px] px-2 py-0.5 rounded-md transition-all ${
                                  (widget.simulatedCondition || 'auto') === cond.id
                                    ? 'bg-amber-400/25 text-amber-200 font-bold border border-amber-300/40'
                                    : 'hover:bg-white/10 text-white/65'
                                }`}
                              >
                                {cond.label}
                              </button>
                            ))}
                          </div>
                        )}
                      </div>
                    </div>
                  ))}
                </div>

                {/* Android App Dock (Icons at bottom) */}
                <div className="relative z-10 mt-8 pt-4 flex items-center justify-around max-w-sm mx-auto w-full select-none opacity-85">
                  <div className="w-11 h-11 rounded-2xl bg-[#2563EB]/90 flex items-center justify-center shadow-lg text-white font-bold text-xs backdrop-blur-sm border border-white/20">
                    📞
                  </div>
                  <div className="w-11 h-11 rounded-2xl bg-[#059669]/90 flex items-center justify-center shadow-lg text-white font-bold text-xs backdrop-blur-sm border border-white/20">
                    💬
                  </div>
                  <div className="w-11 h-11 rounded-2xl bg-[#D97706]/90 flex items-center justify-center shadow-lg text-white font-bold text-xs backdrop-blur-sm border border-white/20">
                    🌐
                  </div>
                  <div className="w-11 h-11 rounded-2xl bg-[#4F46E5]/90 flex items-center justify-center shadow-lg text-white font-bold text-xs backdrop-blur-sm border border-white/20">
                    ⚙️
                  </div>
                </div>
              </div>
            </div>
          ) : (
            /* Standalone Grid of Widgets */
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-[#F5F7FF] flex items-center gap-2">
                  <Eye size={16} className="text-[#6FE7D1]" />
                  <span>Standalone Widget Cards</span>
                </h3>
                <span className="text-xs text-[#9AA6C8]">
                  Click any widget to open settings modal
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
                      onClick={() => setEditingWidgetId(widget.id)}
                    />
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Time Simulator & Offset Bar */}
          <div className="bg-[#0E1524] border border-[#1C2740] rounded-2xl p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <div className="w-9 h-9 rounded-xl bg-[#172238] border border-[#26375A] flex items-center justify-center text-[#6FE7D1]">
                <Clock size={18} />
              </div>
              <div>
                <div className="text-xs font-semibold text-[#9AA6C8] uppercase tracking-wider flex items-center gap-2">
                  <span>Live Clock & Day-Date Simulator</span>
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
                title="Shift time (test date roll-overs & timezone day offsets)"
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

          {/* Themes Showcase Strip */}
          <div className="bg-[#0E1524] border border-[#1C2740] rounded-2xl p-5 space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-bold text-[#F5F7FF] flex items-center gap-2">
                  <Sparkles size={16} className="text-[#6FE7D1]" />
                  <span>Widget Themes (Including Google Photo Album & Live Weather)</span>
                </h3>
                <p className="text-xs text-[#9AA6C8] mt-0.5">
                  All 5 canonical design token styles plus rotating photo theme and live visual weather
                </p>
              </div>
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
                  showWeather: true,
                  tempUnit: widgets[0]?.tempUnit || 'C',
                  simulatedCondition: style.id === 'weather' ? (widgets[0]?.simulatedCondition || 'rain') : 'auto',
                }
                const isActive = widgets[0]?.style === style.id

                return (
                  <button
                    key={style.id}
                    onClick={() => {
                      if (widgets[0]) {
                        handleQuickStyleSwitch(widgets[0].id, style.id)
                        setStatusMessage(`Switched primary widget to ${style.label}.`)
                        setTimeout(() => setStatusMessage(null), 2500)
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

          {/* Architecture & Porting Reference */}
          <div className="p-4 rounded-xl bg-[#0B101C] border border-[#172033] text-xs text-[#7A88A8] space-y-1">
            <div className="flex items-center gap-1.5 font-semibold text-[#9AA6C8]">
              <Info size={13} />
              <span>TZ Clock v1.5.0 — 4×2 World Clock, Rotating Photo Albums & Live Weather</span>
            </div>
            <p>
              Features centered 24-hour clock digits in JetBrains Mono, Day & Date display in Manrope,
              four customizable city clocks, live location temperature & weather condition visuals, and automatic rotating photo album backgrounds.
            </p>
          </div>
        </main>
      )}

      {/* Widget Configuration Modal */}
      {editingWidget && (
        <WidgetConfigModal
          isOpen={true}
          widget={editingWidget}
          currentTime={effectiveTime}
          albums={albums}
          onSave={handleSaveWidget}
          onClose={() => setEditingWidgetId(null)}
        />
      )}

      {/* Google Photos Album Management Modal */}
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

      {/* GitHub Release v1.5.0 Modal */}
      <GithubReleaseModal
        isOpen={isReleaseModalOpen}
        onClose={() => setIsReleaseModalOpen(false)}
        onOpenUpdateCenter={() => setIsUpdateModalOpen(true)}
      />

      {/* In-App Update Manager Modal */}
      <UpdateManagerModal
        isOpen={isUpdateModalOpen}
        currentVersion={currentAppVersion}
        currentVersionCode={currentVersionCode}
        onVersionUpdated={(newVer) => setCurrentAppVersion(newVer)}
        onClose={() => setIsUpdateModalOpen(false)}
      />
    </div>
  )
}
