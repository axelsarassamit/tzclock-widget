import React from 'react'
import { WidgetInstance } from '../types/widget'
import { WIDGET_STYLES } from '../data/widgetStyles'
import {
  formatTime24,
  formatWeekday,
  formatDayDate,
  getShortLabel,
  getDayDifference,
  getLocalZoneId,
} from '../data/zoneCatalog'
import { Settings2 } from 'lucide-react'

const DEFAULT_CLOCK_PHOTO =
  'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1200&q=80'

interface Widget4x2Props {
  widget: WidgetInstance
  currentTime: Date
  onClick?: () => void
  showEditHint?: boolean
  className?: string
}

export const Widget4x2: React.FC<Widget4x2Props> = ({
  widget,
  currentTime,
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

  const secondarySlots = [
    widget.slots[1],
    widget.slots[2],
    widget.slots[3],
    widget.slots[4],
  ]

  const isPhotoTheme = widget.style === 'photo'
  const photoUrl = widget.photoUrl || DEFAULT_CLOCK_PHOTO
  const dimming = widget.photoDimming ?? 0.45
  const blur = widget.photoBlur ?? 0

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
        background: isPhotoTheme ? '#0B1220' : style.background,
        border: style.border,
        borderRadius: style.borderRadius,
      }}
    >
      {/* Photo Background Layer for Clock Theme */}
      {isPhotoTheme && (
        <>
          <img
            src={photoUrl}
            alt="Clock photo background"
            className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 pointer-events-none select-none"
            style={{
              filter: blur > 0 ? `blur(${blur}px)` : 'none',
              transform: blur > 0 ? 'scale(1.1)' : 'scale(1)',
            }}
          />
          {/* Dimming overlay */}
          <div
            className="absolute inset-0 bg-black transition-opacity pointer-events-none"
            style={{ opacity: dimming }}
          />
          {/* Subtle contrast gradient vignette */}
          <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/20 to-black/40 pointer-events-none" />
        </>
      )}

      {/* Subtle hover edit cue */}
      {showEditHint && (
        <div
          className="absolute top-3 right-3 opacity-0 group-hover:opacity-100 transition-opacity duration-150 rounded-full p-1.5 backdrop-blur-md z-20 flex items-center gap-1.5 text-xs font-medium"
          style={{
            backgroundColor: isPhotoTheme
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
              fontSize: 'clamp(3.75rem, 11vw, 5.25rem)',
              textShadow: isPhotoTheme
                ? '0 2px 24px rgba(0,0,0,0.8), 0 0 16px rgba(111,231,209,0.3)'
                : style.isDark
                ? '0 2px 16px rgba(0,0,0,0.35)'
                : 'none',
            }}
          >
            {mainTimeStr}
          </div>

          {/* Day & Date + Main City Label */}
          <div
            className="flex items-center justify-center gap-2 mt-1 sm:mt-2 font-sans-labels uppercase tracking-[0.22em] text-[11px] sm:text-[13px] font-medium text-center px-2 flex-wrap"
            style={{
              color: style.textMuted,
              textShadow: isPhotoTheme ? '0 1px 10px rgba(0,0,0,0.85)' : 'none',
            }}
          >
            <span className="font-semibold">{mainDayDateStr}</span>
            {mainZone && (
              <>
                <span className="opacity-40">·</span>
                <span className="tracking-[0.15em] font-bold text-white/95">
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
                  {/* Invisible slot keeps grid geometry intact */}
                  <div className="opacity-0 select-none text-[9px] font-sans-labels">EMPTY</div>
                  <div className="opacity-0 select-none text-[15px] font-mono-digits">--:--</div>
                </div>
              )
            }

            const label = getShortLabel(zone).toUpperCase()
            const time = formatTime24(currentTime, zone)
            const dayDiff = getDayDifference(currentTime, zone, effectiveMainZone)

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

                {/* City Label */}
                <div
                  className="w-full font-sans-labels uppercase tracking-[0.075em] text-[9px] sm:text-[10px] font-medium truncate px-1"
                  style={{
                    color: style.textMuted,
                    textShadow: isPhotoTheme ? '0 1px 8px rgba(0,0,0,0.85)' : 'none',
                  }}
                  title={label}
                >
                  {label}
                </div>

                {/* City Time + Day diff */}
                <div className="flex items-center justify-center gap-1 mt-0.5 sm:mt-1">
                  <span
                    className="font-mono-digits font-bold text-[15px] sm:text-[17px] leading-tight"
                    style={{
                      color: style.textPrimary,
                      textShadow: isPhotoTheme ? '0 1px 10px rgba(0,0,0,0.85)' : 'none',
                    }}
                  >
                    {time}
                  </span>
                  {dayDiff && (
                    <span
                      className="text-[9px] font-mono-digits font-semibold px-1 rounded"
                      style={{
                        color: style.accent,
                        backgroundColor: isPhotoTheme
                          ? 'rgba(0,0,0,0.4)'
                          : style.isDark
                          ? 'rgba(255,255,255,0.12)'
                          : 'rgba(0,0,0,0.08)',
                        border: isPhotoTheme ? '1px solid rgba(255,255,255,0.2)' : 'none',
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
