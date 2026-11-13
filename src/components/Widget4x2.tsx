import React, { useState, useEffect, useMemo } from 'react'
import { WidgetInstance, CityWeatherData, PhotoAlbum } from '../types/widget'
import { WIDGET_STYLES } from '../data/widgetStyles'
import { BUNDLED_DEFAULT_PHOTO } from '../data/photoAlbums'
import {
  formatTime,
  formatWeekday,
  formatDayDate,
  getShortLabel,
  getDayDifference,
  getLocalZoneId,
} from '../data/zoneCatalog'
import {
  fetchCityWeather,
  getSimulatedCityWeather,
  getWeatherIcon,
  getWeatherBackgroundCss,
} from '../data/weatherCatalog'
import { Settings2 } from 'lucide-react'

interface Widget4x2Props {
  widget: WidgetInstance
  currentTime: Date
  albums?: PhotoAlbum[]
  onClick?: () => void
  showEditHint?: boolean
  className?: string
  weatherRefreshNonce?: number
}

export const Widget4x2: React.FC<Widget4x2Props> = ({
  widget,
  currentTime,
  albums = [],
  onClick,
  showEditHint = true,
  className = '',
  weatherRefreshNonce = 0,
}) => {
  const style = WIDGET_STYLES[widget.style] || WIDGET_STYLES.midnight

  const localZone = getLocalZoneId()
  const mainZone = widget.slots[0] // null means local
  const effectiveMainZone = mainZone || localZone
  const use24Hour = widget.use24Hour !== false

  const mainTimeStr = formatTime(currentTime, mainZone, use24Hour)

  // Format day and date according to widget preference
  const showDate = widget.showDate !== false
  const dateFormat = widget.dateFormat || 'weekdayDate'
  const mainDayDateStr = showDate
    ? formatDayDate(currentTime, mainZone, dateFormat)
    : formatWeekday(currentTime, mainZone)

  const mainCityLabel = mainZone ? getShortLabel(mainZone).toUpperCase() : 'LOCAL'

  const secondarySlots = [
    widget.slots[1],
    widget.slots[2],
    widget.slots[3],
    widget.slots[4],
  ]

  // Album photo rotating logic
  const activeAlbum = useMemo(() => {
    if (albums.length === 0) return null
    return albums.find((a) => a.id === widget.photoAlbumId) || albums[0]
  }, [albums, widget.photoAlbumId])

  const albumPhotos = useMemo(() => {
    return activeAlbum?.photos.map((p) => p.url) || []
  }, [activeAlbum])

  const [rotatingPhotoIndex, setRotatingPhotoIndex] = useState(0)
  const [photoLoadFailed, setPhotoLoadFailed] = useState(false)

  // Auto-rotate album photos for this widget
  useEffect(() => {
    if (widget.style !== 'photo' || albumPhotos.length <= 1 || widget.autoRotatePhoto === false) {
      return
    }
    const intervalSec = widget.rotateIntervalSec || 15
    const timer = setInterval(() => {
      setRotatingPhotoIndex((prev) => (prev + 1) % albumPhotos.length)
    }, intervalSec * 1000)
    return () => clearInterval(timer)
  }, [widget.style, widget.autoRotatePhoto, widget.rotateIntervalSec, albumPhotos.length])

  const isPhotoTheme = widget.style === 'photo'
  const resolvedPhotoUrl =
    isPhotoTheme && albumPhotos.length > 0
      ? albumPhotos[rotatingPhotoIndex % albumPhotos.length]
      : widget.photoUrl || BUNDLED_DEFAULT_PHOTO
  const currentPhotoUrl = photoLoadFailed ? BUNDLED_DEFAULT_PHOTO : resolvedPhotoUrl

  useEffect(() => {
    setPhotoLoadFailed(false)
  }, [resolvedPhotoUrl])

  const dimming = widget.photoDimming ?? 0.45
  const blur = widget.photoBlur ?? 0

  // Weather state
  const isWeatherTheme = widget.style === 'weather' || widget.showWeather === true
  const tempUnit = widget.tempUnit || 'C'

  const [mainWeather, setMainWeather] = useState<CityWeatherData>(() =>
    getSimulatedCityWeather(effectiveMainZone, currentTime)
  )
  const [secWeather, setSecWeather] = useState<(CityWeatherData | null)[]>([null, null, null, null])

  const slotsKey = secondarySlots.map((s) => s || '').join('|')

  useEffect(() => {
    if (!isWeatherTheme) return
    let isMounted = true
    const force = weatherRefreshNonce > 0

    if (widget.simulatedCondition && widget.simulatedCondition !== 'auto') {
      const cond = widget.simulatedCondition
      const sim = getSimulatedCityWeather(effectiveMainZone, currentTime)
      sim.condition = cond
      setMainWeather(sim)
    } else {
      fetchCityWeather(effectiveMainZone, currentTime, force).then((data) => {
        if (isMounted) setMainWeather(data)
      })
    }

    setSecWeather([null, null, null, null])
    secondarySlots.forEach((slotZone, idx) => {
      if (slotZone) {
        fetchCityWeather(slotZone, currentTime, force).then((data) => {
          if (isMounted) {
            setSecWeather((prev) => {
              const copy = [...prev]
              copy[idx] = data
              return copy
            })
          }
        })
      }
    })

    return () => {
      isMounted = false
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isWeatherTheme, effectiveMainZone, widget.simulatedCondition, slotsKey, currentTime.getHours(), weatherRefreshNonce])

  const weatherBg = isWeatherTheme ? getWeatherBackgroundCss(mainWeather.condition) : ''
  const tempBadgeColor = isPhotoTheme || isWeatherTheme || style.isDark ? '#FCD34D' : '#087E83'

  return (
    <div
      onClick={onClick}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault()
          onClick?.()
        }
      }}
      aria-label={`TZ Clock widget 4x2 in ${style.label} style. Main time ${mainTimeStr}. Click to configure.`}
      className={`group relative select-none cursor-pointer overflow-hidden transition-all duration-200 transform active:scale-[0.99] hover:shadow-2xl hover:shadow-black/60 ${className}`}
      style={{
        background: isPhotoTheme
          ? '#0B1220'
          : isWeatherTheme
          ? weatherBg
          : style.background,
        border: style.border,
        borderRadius: style.borderRadius,
      }}
    >
      {/* Photo Background Layer for Clock Theme with Album Rotation */}
      {isPhotoTheme && (
        <>
          <img
            key={currentPhotoUrl}
            src={currentPhotoUrl}
            alt="Clock album photo background"
            referrerPolicy="no-referrer"
            onError={() => {
              if (!photoLoadFailed) setPhotoLoadFailed(true)
            }}
            className="absolute inset-0 w-full h-full object-cover transition-all duration-700 pointer-events-none select-none"
            style={{
              filter: blur > 0 ? `blur(${blur}px)` : 'none',
              transform: blur > 0 ? 'scale(1.1)' : 'scale(1)',
            }}
          />
          <div
            className="absolute inset-0 bg-black transition-opacity pointer-events-none"
            style={{ opacity: dimming }}
          />
          <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/25 to-black/40 pointer-events-none" />
        </>
      )}

      {/* Visual Weather FX Background Layer */}
      {isWeatherTheme && (
        <div className="absolute inset-0 pointer-events-none overflow-hidden z-0 opacity-40">
          {mainWeather.condition === 'clear_day' && (
            <div className="absolute -top-10 -right-10 w-48 h-48 rounded-full bg-amber-300/30 blur-2xl animate-pulse" />
          )}
          {mainWeather.condition === 'rain' && (
            <div className="absolute inset-0 bg-[radial-gradient(#93c5fd_1px,transparent_1px)] [background-size:16px_16px] opacity-30 animate-bounce" />
          )}
          {mainWeather.condition === 'snow' && (
            <div className="absolute inset-0 bg-[radial-gradient(#ffffff_2px,transparent_2px)] [background-size:24px_24px] opacity-60 animate-pulse" />
          )}
          {mainWeather.condition === 'thunderstorm' && (
            <div className="absolute inset-0 bg-indigo-500/20 mix-blend-overlay" />
          )}
        </div>
      )}

      {/* Subtle hover edit cue */}
      {showEditHint && (
        <div
          className="absolute top-3 right-3 opacity-0 group-hover:opacity-100 transition-opacity duration-150 rounded-full p-1.5 backdrop-blur-md z-20 flex items-center gap-1.5 text-xs font-medium"
          style={{
            backgroundColor: isPhotoTheme || isWeatherTheme
              ? 'rgba(0,0,0,0.65)'
              : style.isDark
              ? 'rgba(0,0,0,0.5)'
              : 'rgba(255,255,255,0.8)',
            color: style.textPrimary,
            border: `1px solid ${style.divider}`,
          }}
        >
          <Settings2 size={13} />
          <span className="text-[11px] pr-1">Edit</span>
        </div>
      )}

      {/* Widget Container - Standard 4x2 Proportion */}
      <div className="relative z-10 flex flex-col h-full w-full p-3 sm:p-4 min-h-[220px] sm:min-h-[240px] justify-between">
        {/* Hero Area */}
        <div className="flex-1 flex flex-col items-center justify-center pt-2 sm:pt-3 pb-1 relative">
          {/* Main Time (Large JetBrains Mono Bold) */}
          <div
            className="font-mono-digits font-bold text-center tracking-[-0.035em] leading-none"
            style={{
              color: style.accent,
              fontSize: use24Hour ? 'clamp(3.5rem, 11vw, 5.25rem)' : 'clamp(2.5rem, 8.5vw, 4rem)',
              textShadow: isPhotoTheme || isWeatherTheme
                ? '0 2px 24px rgba(0,0,0,0.85), 0 0 16px rgba(111,231,209,0.3)'
                : style.isDark
                ? '0 2px 16px rgba(0,0,0,0.35)'
                : 'none',
            }}
          >
            {mainTimeStr}
          </div>

          {/* Day & Date + Weather Info & Main City Label */}
          <div
            className="flex items-center justify-center gap-2 mt-1.5 sm:mt-2 font-sans-labels uppercase tracking-[0.2em] text-[11px] sm:text-[13px] font-medium text-center px-2 flex-wrap"
            style={{
              color: style.textMuted,
              textShadow: isPhotoTheme || isWeatherTheme ? '0 1px 10px rgba(0,0,0,0.85)' : 'none',
            }}
          >
            <span className="font-semibold">{mainDayDateStr}</span>

            {/* Weather Temperature Badge on Hero Clock */}
            {isWeatherTheme && (
              <>
                <span className="opacity-40">·</span>
                <span
                  className="font-bold flex items-center gap-1 tracking-tight lowercase"
                  style={{ color: tempBadgeColor }}
                >
                  <span>{getWeatherIcon(mainWeather.condition)}</span>
                  <span>
                    {tempUnit === 'C' ? `${mainWeather.tempC}°C` : `${mainWeather.tempF}°F`}
                  </span>
                  <span className="capitalize opacity-90 hidden sm:inline ml-0.5">
                    ({mainWeather.label})
                  </span>
                </span>
              </>
            )}

            {mainZone && (
              <>
                <span className="opacity-40">·</span>
                <span
                  className="tracking-[0.15em] font-bold"
                  style={{ color: style.textPrimary }}
                >
                  {mainCityLabel}
                </span>
              </>
            )}
          </div>
        </div>

        {/* Main Hairline Divider */}
        <div
          className="w-full h-[1px] my-2 transition-colors"
          style={{ backgroundColor: style.divider }}
        />

        {/* Four Secondary City Slots */}
        <div className="grid grid-cols-4 items-stretch h-[54px] sm:h-[58px] relative">
          {secondarySlots.map((zone, idx) => {
            const hasDivider = idx > 0
            if (!zone) {
              return (
                <div key={idx} className="relative flex flex-col items-center justify-center px-1">
                  {hasDivider && (
                    <div
                      className="absolute left-0 top-1/2 -translate-y-1/2 w-[1px] h-[36px]"
                      style={{ backgroundColor: style.divider }}
                    />
                  )}
                  <div className="opacity-0 select-none text-[9px] font-sans-labels">EMPTY</div>
                  <div className="opacity-0 select-none text-[15px] font-mono-digits">--:--</div>
                </div>
              )
            }

            const label = getShortLabel(zone).toUpperCase()
            const time = formatTime(currentTime, zone, use24Hour)
            const dayDiff = getDayDifference(currentTime, zone, effectiveMainZone)
            const weather = secWeather[idx]

            return (
              <div
                key={idx}
                className="relative flex flex-col items-center justify-center px-1 text-center"
              >
                {hasDivider && (
                  <div
                    className="absolute left-0 top-1/2 -translate-y-1/2 w-[1px] h-[36px]"
                    style={{ backgroundColor: style.divider }}
                  />
                )}

                <div
                  className="w-full font-sans-labels uppercase tracking-[0.06em] text-[9px] sm:text-[10px] font-medium truncate px-1 flex items-center justify-center gap-1"
                  style={{
                    color: style.textMuted,
                    textShadow: isPhotoTheme || isWeatherTheme ? '0 1px 8px rgba(0,0,0,0.85)' : 'none',
                  }}
                  title={label}
                >
                  <span className="truncate">{label}</span>
                  {isWeatherTheme && weather && (
                    <span
                      className="text-[9px] font-mono-digits font-semibold shrink-0"
                      style={{ color: tempBadgeColor }}
                    >
                      {tempUnit === 'C' ? `${weather.tempC}°` : `${weather.tempF}°`}
                    </span>
                  )}
                </div>

                <div className="flex items-center justify-center gap-1 mt-0.5 sm:mt-1">
                  <span
                    className={`font-mono-digits font-bold leading-tight ${
                      use24Hour ? 'text-[15px] sm:text-[17px]' : 'text-[12px] sm:text-[14px]'
                    }`}
                    style={{
                      color: style.textPrimary,
                      textShadow: isPhotoTheme || isWeatherTheme ? '0 1px 10px rgba(0,0,0,0.85)' : 'none',
                    }}
                  >
                    {time}
                  </span>
                  {dayDiff && (
                    <span
                      className="text-[9px] font-mono-digits font-semibold px-1 rounded"
                      style={{
                        color: style.accent,
                        backgroundColor: isPhotoTheme || isWeatherTheme
                          ? 'rgba(0,0,0,0.45)'
                          : style.isDark
                          ? 'rgba(255,255,255,0.12)'
                          : 'rgba(0,0,0,0.08)',
                        border: isPhotoTheme || isWeatherTheme ? '1px solid rgba(255,255,255,0.2)' : 'none',
                      }}
                      title={`${dayDiff} relative to main clock`}
                    >
                      {dayDiff}
                    </span>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      </div>
    </div>
  )
}
