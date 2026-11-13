import React, { useState, useEffect, useMemo } from 'react'
import { WidgetInstance, CityWeatherData, PhotoAlbum } from '../types/widget'
import { WIDGET_STYLES } from '../data/widgetStyles'
import {
  formatTime24,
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
  getWeatherLabel,
  getWeatherBackgroundCss,
} from '../data/weatherCatalog'
import { WeatherSceneLayer } from './WeatherSceneLayer'
import { Settings2 } from 'lucide-react'

const DEFAULT_CLOCK_PHOTO =
  'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1200&q=80'

interface Widget4x2Props {
  widget: WidgetInstance
  currentTime: Date
  albums?: PhotoAlbum[]
  onClick?: () => void
  showEditHint?: boolean
  className?: string
}

export const Widget4x2: React.FC<Widget4x2Props> = ({
  widget,
  currentTime,
  albums = [],
  onClick,
  showEditHint = true,
  className = '',
}) => {
  const style = WIDGET_STYLES[widget.style] || WIDGET_STYLES.midnight

  const localZone = getLocalZoneId()
  const mainZone = widget.slots[0] // null means local
  const effectiveMainZone = mainZone || localZone

  const mainTimeStr = formatTime24(currentTime, mainZone)

  // Format day and date according to widget preference
  const showDate = widget.showDate !== false
  const dateFormat = widget.dateFormat || 'weekdayDate'
  const mainDayDateStr = showDate
    ? formatDayDate(currentTime, mainZone, dateFormat)
    : formatWeekday(currentTime, mainZone)

  const mainCityLabel = mainZone ? getShortLabel(mainZone).toUpperCase() : 'LOCAL'

  const slot1 = widget.slots[1]
  const slot2 = widget.slots[2]
  const slot3 = widget.slots[3]
  const slot4 = widget.slots[4]

  const secondarySlots = useMemo(
    () => [slot1, slot2, slot3, slot4],
    [slot1, slot2, slot3, slot4]
  )

  // Album photo rotating logic
  const activeAlbum = useMemo(() => {
    if (albums.length === 0) return null
    return albums.find((a) => a.id === widget.photoAlbumId) || albums[0]
  }, [albums, widget.photoAlbumId])

  const albumPhotos = useMemo(() => {
    return activeAlbum?.photos.map((p) => p.url) || []
  }, [activeAlbum])

  const [rotatingPhotoIndex, setRotatingPhotoIndex] = useState(0)

  // Sync rotation index when explicitly picking a photo from the album
  useEffect(() => {
    if (!widget.photoUrl || albumPhotos.length === 0) return
    const matchedIdx = albumPhotos.indexOf(widget.photoUrl)
    if (matchedIdx >= 0) {
      setRotatingPhotoIndex(matchedIdx)
    }
  }, [widget.photoUrl, albumPhotos])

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
  const currentPhotoUrl =
    isPhotoTheme && albumPhotos.length > 0 && widget.autoRotatePhoto !== false
      ? albumPhotos[rotatingPhotoIndex % albumPhotos.length]
      : widget.photoUrl || albumPhotos[0] || DEFAULT_CLOCK_PHOTO

  const dimming = widget.photoDimming ?? 0.45
  const blur = widget.photoBlur ?? 0

  // Visual Weather theme vs Location Temperature display on all themes
  const isWeatherTheme = widget.style === 'weather'
  const showTemperature = isWeatherTheme || widget.showWeather !== false
  const tempUnit = widget.tempUnit || 'C'

  const [mainWeather, setMainWeather] = useState<CityWeatherData>(() =>
    getSimulatedCityWeather(effectiveMainZone, currentTime)
  )
  const [secWeather, setSecWeather] = useState<(CityWeatherData | null)[]>([null, null, null, null])

  const timeHourBucket = Math.floor(currentTime.getTime() / (30 * 60 * 1000))

  // Fetch or simulate weather whenever timezone, simulated time bucket, or condition changes
  useEffect(() => {
    if (!showTemperature && !isWeatherTheme) return
    let isMounted = true
    const simTime = new Date(timeHourBucket * 30 * 60 * 1000)

    if (widget.simulatedCondition && widget.simulatedCondition !== 'auto') {
      const cond = widget.simulatedCondition
      const sim = getSimulatedCityWeather(effectiveMainZone, simTime)
      setMainWeather({
        ...sim,
        condition: cond,
        label: getWeatherLabel(cond),
      })
    } else {
      fetchCityWeather(effectiveMainZone, simTime).then((data) => {
        if (isMounted) setMainWeather(data)
      })
    }

    // Secondary slots weather (clear removed slots cleanly)
    secondarySlots.forEach((slotZone, idx) => {
      if (!slotZone) {
        if (isMounted) {
          setSecWeather((prev) => {
            if (prev[idx] === null) return prev
            const copy = [...prev]
            copy[idx] = null
            return copy
          })
        }
        return
      }
      fetchCityWeather(slotZone, simTime).then((data) => {
        if (isMounted) {
          setSecWeather((prev) => {
            const copy = [...prev]
            copy[idx] = data
            return copy
          })
        }
      })
    })

    return () => {
      isMounted = false
    }
  }, [showTemperature, isWeatherTheme, effectiveMainZone, widget.simulatedCondition, secondarySlots, timeHourBucket])

  const weatherBg = isWeatherTheme ? getWeatherBackgroundCss(mainWeather.condition) : ''
  const useMediaShadow = isPhotoTheme || isWeatherTheme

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
            referrerPolicy="no-referrer"
            alt="Clock album photo background"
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

      {/* Realistic Animated Canvas Weather Simulation for Weather Theme */}
      {isWeatherTheme && <WeatherSceneLayer condition={mainWeather.condition} />}

      {/* Subtle hover edit cue */}
      {showEditHint && (
        <div
          className="absolute top-3 right-3 opacity-0 group-hover:opacity-100 transition-opacity duration-150 rounded-full p-1.5 backdrop-blur-md z-20 flex items-center gap-1.5 text-xs font-medium"
          style={{
            backgroundColor: useMediaShadow
              ? 'rgba(0,0,0,0.65)'
              : style.isDark
                ? 'rgba(0,0,0,0.5)'
                : 'rgba(255,255,255,0.85)',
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
              color: isWeatherTheme ? '#FFFFFF' : style.accent,
              fontSize: 'clamp(3.75rem, 11vw, 5.25rem)',
              textShadow: useMediaShadow
                ? '0 2px 24px rgba(0,0,0,0.82), 0 0 18px rgba(0,0,0,0.45)'
                : style.isDark
                  ? '0 2px 16px rgba(0,0,0,0.35)'
                  : 'none',
            }}
          >
            {mainTimeStr}
          </div>

          {/* Day & Date + Temperature + Main City Label */}
          <div
            className="flex items-center justify-center gap-2 mt-1 sm:mt-2 font-sans-labels uppercase tracking-[0.18em] text-[11px] sm:text-[13px] font-medium text-center px-2 flex-wrap"
            style={{
              color: isWeatherTheme ? 'rgba(241, 245, 249, 0.92)' : style.textMuted,
              textShadow: useMediaShadow ? '0 1px 10px rgba(0,0,0,0.85)' : 'none',
            }}
          >
            <span className="font-semibold">{mainDayDateStr}</span>

            {/* Location Temperature (shown on BOTH normal versions and weather version) */}
            {showTemperature && (
              <>
                <span aria-hidden="true" className="opacity-45">·</span>
                <span
                  className="font-mono-digits font-bold flex items-center gap-1 tracking-normal"
                  style={{
                    color: isWeatherTheme
                      ? '#FDE047'
                      : style.isDark
                        ? style.accent
                        : style.textPrimary,
                  }}
                >
                  <span aria-hidden="true">{getWeatherIcon(mainWeather.condition)}</span>
                  <span>
                    {tempUnit === 'C' ? `${mainWeather.tempC}°C` : `${mainWeather.tempF}°F`}
                  </span>
                  {isWeatherTheme && (
                    <span className="font-sans-labels font-medium text-[11px] opacity-95 hidden sm:inline ml-0.5 normal-case tracking-normal">
                      · {mainWeather.label}
                    </span>
                  )}
                </span>
              </>
            )}

            {mainZone && (
              <>
                <span aria-hidden="true" className="opacity-45">·</span>
                <span
                  className="tracking-[0.15em] font-bold"
                  style={{ color: isWeatherTheme ? '#FFFFFF' : style.textPrimary }}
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
            const time = formatTime24(currentTime, zone)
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

                {/* City Label + Location Temperature */}
                <div
                  className="w-full font-sans-labels uppercase tracking-[0.06em] text-[9px] sm:text-[10px] font-medium px-1 flex items-center justify-center gap-1 min-w-0"
                  style={{
                    color: isWeatherTheme ? 'rgba(226, 232, 240, 0.9)' : style.textMuted,
                    textShadow: useMediaShadow ? '0 1px 8px rgba(0,0,0,0.85)' : 'none',
                  }}
                  title={
                    weather
                      ? `${label} · ${tempUnit === 'C' ? `${weather.tempC}°C` : `${weather.tempF}°F`} (${weather.label})`
                      : label
                  }
                >
                  <span className="truncate">{label}</span>
                  {showTemperature && weather && (
                    <span
                      className="text-[9px] font-mono-digits font-semibold shrink-0"
                      style={{
                        color: isWeatherTheme ? '#FDE047' : style.accent,
                      }}
                    >
                      {tempUnit === 'C' ? `${weather.tempC}°` : `${weather.tempF}°`}
                    </span>
                  )}
                </div>

                {/* City Time + Day diff */}
                <div className="flex items-center justify-center gap-1 mt-0.5 sm:mt-1">
                  <span
                    className="font-mono-digits font-bold text-[15px] sm:text-[17px] leading-tight"
                    style={{
                      color: isWeatherTheme ? '#FFFFFF' : style.textPrimary,
                      textShadow: useMediaShadow ? '0 1px 10px rgba(0,0,0,0.85)' : 'none',
                    }}
                  >
                    {time}
                  </span>
                  {dayDiff && (
                    <span
                      className="text-[9px] font-mono-digits font-semibold px-1 rounded"
                      style={{
                        color: isWeatherTheme ? '#FFFFFF' : style.accent,
                        backgroundColor: useMediaShadow
                          ? 'rgba(0,0,0,0.45)'
                          : style.isDark
                            ? 'rgba(255,255,255,0.12)'
                            : 'rgba(0,0,0,0.08)',
                        border: useMediaShadow ? '1px solid rgba(255,255,255,0.2)' : 'none',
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
