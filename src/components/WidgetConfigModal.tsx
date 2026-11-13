import React, { useState, useEffect } from 'react'
import {
  WidgetInstance,
  WidgetStyleId,
  WidgetDateFormat,
  PhotoAlbum,
  TempUnit,
  WeatherCondition,
} from '../types/widget'
import { WIDGET_STYLES } from '../data/widgetStyles'
import { getShortLabel, formatTime, formatDayDate } from '../data/zoneCatalog'
import { BUNDLED_DEFAULT_PHOTO } from '../data/photoAlbums'
import { ZonePickerModal } from './ZonePickerModal'
import { ThemePickerModal } from './ThemePickerModal'
import { Widget4x2 } from './Widget4x2'
import {
  Pencil,
  X,
  Check,
  RotateCcw,
  Calendar,
  Image as ImageIcon,
  Sliders,
  CloudSun,
  Shuffle,
  ArrowUp,
  ArrowDown,
  Clock,
} from 'lucide-react'
import { DEFAULT_SLOTS } from '../utils/storage'

interface WidgetConfigModalProps {
  isOpen: boolean
  widget: WidgetInstance
  albums: PhotoAlbum[]
  currentTime: Date
  onSave: (updatedWidget: WidgetInstance) => void
  onClose: () => void
}

export const WidgetConfigModal: React.FC<WidgetConfigModalProps> = ({
  isOpen,
  widget,
  albums,
  currentTime,
  onSave,
  onClose,
}) => {
  const [stagedStyle, setStagedStyle] = useState<WidgetStyleId>(widget.style)
  const [stagedSlots, setStagedSlots] = useState<
    [string | null, string | null, string | null, string | null, string | null]
  >([...widget.slots])
  const [stagedUse24Hour, setStagedUse24Hour] = useState<boolean>(widget.use24Hour !== false)
  const [stagedShowDate, setStagedShowDate] = useState<boolean>(widget.showDate !== false)
  const [stagedDateFormat, setStagedDateFormat] = useState<WidgetDateFormat>(
    widget.dateFormat || 'weekdayDate'
  )

  const defaultPhoto = albums[0]?.photos[0]?.url || BUNDLED_DEFAULT_PHOTO

  const [stagedPhotoUrl, setStagedPhotoUrl] = useState<string>(widget.photoUrl || defaultPhoto)
  const [selectedAlbumId, setSelectedAlbumId] = useState<string>(
    widget.photoAlbumId || albums[0]?.id || ''
  )
  const [stagedPhotoDimming, setStagedPhotoDimming] = useState<number>(widget.photoDimming ?? 0.45)
  const [stagedPhotoBlur, setStagedPhotoBlur] = useState<number>(widget.photoBlur ?? 0)
  const [stagedAutoRotate, setStagedAutoRotate] = useState<boolean>(widget.autoRotatePhoto !== false)
  const [stagedRotateInterval, setStagedRotateInterval] = useState<number>(
    widget.rotateIntervalSec || 15
  )

  const [stagedTempUnit, setStagedTempUnit] = useState<TempUnit>(widget.tempUnit || 'C')
  const [stagedSimulatedCondition, setStagedSimulatedCondition] = useState<WeatherCondition | 'auto'>(
    widget.simulatedCondition || 'auto'
  )

  const [activePickerSlot, setActivePickerSlot] = useState<number | null>(null)
  const [isThemePickerOpen, setIsThemePickerOpen] = useState(false)

  useEffect(() => {
    if (isOpen) {
      setStagedStyle(widget.style)
      setStagedSlots([...widget.slots])
      setStagedUse24Hour(widget.use24Hour !== false)
      setStagedShowDate(widget.showDate !== false)
      setStagedDateFormat(widget.dateFormat || 'weekdayDate')
      setStagedPhotoUrl(widget.photoUrl || defaultPhoto)
      setSelectedAlbumId(widget.photoAlbumId || albums[0]?.id || '')
      setStagedPhotoDimming(widget.photoDimming ?? 0.45)
      setStagedPhotoBlur(widget.photoBlur ?? 0)
      setStagedAutoRotate(widget.autoRotatePhoto !== false)
      setStagedRotateInterval(widget.rotateIntervalSec || 15)
      setStagedTempUnit(widget.tempUnit || 'C')
      setStagedSimulatedCondition(widget.simulatedCondition || 'auto')
      setActivePickerSlot(null)
      setIsThemePickerOpen(false)
    }
  }, [isOpen, widget, defaultPhoto, albums])

  if (!isOpen) return null

  const stagedWidget: WidgetInstance = {
    ...widget,
    style: stagedStyle,
    slots: stagedSlots,
    use24Hour: stagedUse24Hour,
    showDate: stagedShowDate,
    dateFormat: stagedDateFormat,
    photoUrl: stagedPhotoUrl,
    photoAlbumId: selectedAlbumId,
    photoDimming: stagedPhotoDimming,
    photoBlur: stagedPhotoBlur,
    autoRotatePhoto: stagedAutoRotate,
    rotateIntervalSec: stagedRotateInterval,
    showWeather: stagedStyle === 'weather',
    tempUnit: stagedTempUnit,
    simulatedCondition: stagedSimulatedCondition,
  }

  const handleSave = () => {
    onSave(stagedWidget)
    onClose()
  }

  const handleResetDefaults = () => {
    setStagedStyle('midnight')
    setStagedSlots([...DEFAULT_SLOTS])
    setStagedUse24Hour(true)
    setStagedShowDate(true)
    setStagedDateFormat('weekdayDate')
    setStagedPhotoUrl(defaultPhoto)
    setStagedPhotoDimming(0.45)
    setStagedPhotoBlur(0)
    setStagedAutoRotate(true)
    setStagedRotateInterval(15)
    setStagedTempUnit('C')
    setStagedSimulatedCondition('auto')
  }

  const handleSlotSelect = (slotIndex: number, zoneId: string | null) => {
    const updated = [...stagedSlots] as [
      string | null,
      string | null,
      string | null,
      string | null,
      string | null,
    ]
    updated[slotIndex] = zoneId
    setStagedSlots(updated)
  }

  const handleClearSlot = (slotIndex: number) => {
    const updated = [...stagedSlots] as [
      string | null,
      string | null,
      string | null,
      string | null,
      string | null,
    ]
    updated[slotIndex] = null
    setStagedSlots(updated)
  }

  const handleMoveSlot = (fromIdx: number, toIdx: number) => {
    if (toIdx < 1 || toIdx > 4) return
    const updated = [...stagedSlots] as [
      string | null,
      string | null,
      string | null,
      string | null,
      string | null,
    ]
    const tmp = updated[fromIdx]
    updated[fromIdx] = updated[toIdx]
    updated[toIdx] = tmp
    setStagedSlots(updated)
  }

  const currentStyleConfig = WIDGET_STYLES[stagedStyle] || WIDGET_STYLES.midnight
  const activeAlbum = albums.find((a) => a.id === selectedAlbumId) || albums[0]

  const getSlotDisplay = (slotIndex: number) => {
    const zone = stagedSlots[slotIndex]
    if (slotIndex > 0 && !zone) {
      return { label: 'Hidden slot', time: '' }
    }
    const label = zone ? getShortLabel(zone) : 'Local'
    const time = formatTime(currentTime, zone, stagedUse24Hour)
    return { label, time }
  }

  const DATE_FORMAT_OPTIONS: { id: WidgetDateFormat; label: string; sample: string }[] = [
    {
      id: 'weekdayDate',
      label: 'Weekday & Date',
      sample: formatDayDate(currentTime, stagedSlots[0], 'weekdayDate'),
    },
    {
      id: 'dayDateYear',
      label: 'Full Date with Year',
      sample: formatDayDate(currentTime, stagedSlots[0], 'dayDateYear'),
    },
    {
      id: 'short',
      label: 'Compact Date',
      sample: formatDayDate(currentTime, stagedSlots[0], 'short'),
    },
    {
      id: 'weekdayOnly',
      label: 'Weekday Only',
      sample: formatDayDate(currentTime, stagedSlots[0], 'weekdayOnly'),
    },
  ]

  const WEATHER_CONDITIONS: { id: WeatherCondition | 'auto'; label: string; icon: string }[] = [
    { id: 'auto', label: 'Live Weather (API)', icon: '🌐' },
    { id: 'clear_day', label: 'Sunny', icon: '☀️' },
    { id: 'clear_night', label: 'Clear Night', icon: '🌙' },
    { id: 'partly_cloudy', label: 'Partly Cloudy', icon: '⛅' },
    { id: 'rain', label: 'Rain', icon: '🌧️' },
    { id: 'thunderstorm', label: 'Thunderstorm', icon: '⛈️' },
    { id: 'snow', label: 'Snow', icon: '❄️' },
  ]

  return (
    <>
      <div className="fixed inset-0 z-40 flex items-center justify-center p-3 sm:p-4 bg-black/80 backdrop-blur-md overflow-y-auto animate-in fade-in duration-150">
        <div
          className="bg-[#0B1220] border border-[#25324E] rounded-3xl w-full max-w-xl shadow-2xl overflow-hidden my-auto flex flex-col"
          onClick={(e) => e.stopPropagation()}
        >
          {/* Header */}
          <div className="px-6 pt-5 pb-3 border-b border-[#1E2840] flex items-start justify-between">
            <div>
              <h2 className="text-2xl font-bold font-sans-labels text-[#F5F7FF] tracking-tight">
                Configure 4×2 Widget
              </h2>
              <p className="text-xs text-[#9AA6C8] mt-1 leading-relaxed">
                Choose theme, time format, rotating photo album, weather visuals, and reorder your cities.
              </p>
            </div>
            <button
              onClick={onClose}
              className="text-[#9AA6C8] hover:text-[#F5F7FF] p-2 rounded-lg hover:bg-[#18233A] transition-colors"
              aria-label="Close"
            >
              <X size={20} />
            </button>
          </div>

          <div className="p-5 sm:p-6 space-y-5 overflow-y-auto max-h-[calc(85vh-140px)]">
            {/* Live Interactive Preview */}
            <div>
              <div className="flex items-center justify-between text-xs font-semibold text-[#9AA6C8] uppercase tracking-wider mb-2">
                <span>Live Preview (4×2)</span>
                <span className="text-[11px] text-[#6FE7D1]">{currentStyleConfig.label}</span>
              </div>
              <div className="p-3 rounded-2xl bg-[#080D17] border border-[#1C263D] flex justify-center">
                <Widget4x2
                  widget={stagedWidget}
                  currentTime={currentTime}
                  albums={albums}
                  showEditHint={false}
                  className="w-full max-w-md shadow-lg"
                />
              </div>
            </div>

            <div className="space-y-3">
              {/* Row: Visual Style */}
              <div className="flex items-center justify-between p-3.5 sm:p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] hover:border-[#38486F] transition-all">
                <div className="flex-1 min-w-0 pr-2">
                  <div className="text-[11px] font-semibold uppercase tracking-[0.07em] text-[#9AA6C8]">
                    Visual style
                  </div>
                  <div className="text-base font-bold text-[#F5F7FF] mt-0.5 truncate flex items-center gap-2">
                    <span>{currentStyleConfig.label}</span>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setIsThemePickerOpen(true)}
                  className="w-10 h-10 rounded-xl bg-[#1D2840] hover:bg-[#263554] text-[#F5F7FF] flex items-center justify-center transition-colors shadow-sm"
                  title="Change visual style"
                >
                  <Pencil size={17} />
                </button>
              </div>

              {/* Dedicated Clock Photo Album Rotation Controls */}
              {stagedStyle === 'photo' && (
                <div className="p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] space-y-3.5 animate-in fade-in">
                  <div className="flex items-center justify-between gap-2 flex-wrap">
                    <div className="flex items-center gap-2">
                      <ImageIcon size={16} className="text-[#6FE7D1]" />
                      <span className="text-xs font-bold text-[#F5F7FF]">
                        Rotating Photo Album Background
                      </span>
                    </div>
                    <label className="flex items-center gap-1.5 text-xs text-[#9AA6C8] cursor-pointer">
                      <Shuffle size={13} className={stagedAutoRotate ? 'text-[#6FE7D1]' : ''} />
                      <span>Auto-Rotate Pictures</span>
                      <input
                        type="checkbox"
                        checked={stagedAutoRotate}
                        onChange={(e) => setStagedAutoRotate(e.target.checked)}
                        className="w-4 h-4 rounded text-[#6FE7D1] focus:ring-[#6FE7D1] bg-[#1D2840]"
                      />
                    </label>
                  </div>

                  {/* Album selector tabs */}
                  <div className="flex items-center gap-1.5 overflow-x-auto pb-1 text-xs">
                    {albums.map((album) => (
                      <button
                        key={album.id}
                        type="button"
                        onClick={() => {
                          setSelectedAlbumId(album.id)
                          if (album.photos[0]) {
                            setStagedPhotoUrl(album.photos[0].url)
                          }
                        }}
                        className={`px-2.5 py-1.5 rounded-lg font-medium whitespace-nowrap transition-colors ${
                          selectedAlbumId === album.id
                            ? 'bg-[#6FE7D1] text-[#0B1220] font-bold'
                            : 'bg-[#1D2840] text-[#9AA6C8] hover:text-[#F5F7FF]'
                        }`}
                      >
                        {album.title.split(' ')[0]} ({album.photos.length})
                      </button>
                    ))}
                  </div>

                  {/* Photos grid */}
                  <div className="grid grid-cols-4 gap-2">
                    {activeAlbum?.photos.map((photo) => {
                      const isSelected = stagedPhotoUrl === photo.url
                      return (
                        <button
                          key={photo.id}
                          type="button"
                          onClick={() => setStagedPhotoUrl(photo.url)}
                          className={`relative rounded-xl overflow-hidden aspect-video border transition-all ${
                            isSelected
                              ? 'border-[#6FE7D1] ring-2 ring-[#6FE7D1]/50 scale-[1.03]'
                              : 'border-[#293656] hover:border-[#4A5D88] opacity-75 hover:opacity-100'
                          }`}
                        >
                          <img
                            src={photo.url}
                            alt={photo.title}
                            referrerPolicy="no-referrer"
                            className="w-full h-full object-cover"
                          />
                          {isSelected && (
                            <div className="absolute top-1 right-1 w-4 h-4 rounded-full bg-[#6FE7D1] text-[#0B1220] flex items-center justify-center">
                              <Check size={10} strokeWidth={3} />
                            </div>
                          )}
                        </button>
                      )
                    })}
                  </div>

                  {/* Rotation Interval, Dimming and Blur Sliders */}
                  <div className="pt-2 border-t border-[#1F2C47] space-y-2 text-xs text-[#9AA6C8]">
                    {stagedAutoRotate && (
                      <div className="flex items-center justify-between">
                        <span>Rotation Interval:</span>
                        <select
                          value={stagedRotateInterval}
                          onChange={(e) => setStagedRotateInterval(Number(e.target.value))}
                          className="bg-[#111726] border border-[#2A3756] text-[#F5F7FF] text-xs rounded-lg px-2.5 py-1 focus:outline-none focus:border-[#6FE7D1]"
                        >
                          <option value={5}>Every 5 seconds</option>
                          <option value={10}>Every 10 seconds</option>
                          <option value={15}>Every 15 seconds</option>
                          <option value={30}>Every 30 seconds</option>
                          <option value={60}>Every 1 minute</option>
                        </select>
                      </div>
                    )}

                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-1.5">
                          <Sliders size={12} />
                          <span>Dimming:</span>
                        </div>
                        <input
                          type="range"
                          min="0.15"
                          max="0.80"
                          step="0.05"
                          value={stagedPhotoDimming}
                          onChange={(e) => setStagedPhotoDimming(Number(e.target.value))}
                          className="w-24 accent-[#6FE7D1]"
                        />
                        <span className="font-mono-digits text-[#F5F7FF] w-7">
                          {Math.round(stagedPhotoDimming * 100)}%
                        </span>
                      </div>

                      <div className="flex items-center justify-between gap-2">
                        <span>Blur:</span>
                        <input
                          type="range"
                          min="0"
                          max="10"
                          step="1"
                          value={stagedPhotoBlur}
                          onChange={(e) => setStagedPhotoBlur(Number(e.target.value))}
                          className="w-24 accent-[#6FE7D1]"
                        />
                        <span className="font-mono-digits text-[#F5F7FF] w-7">
                          {stagedPhotoBlur}px
                        </span>
                      </div>
                    </div>
                  </div>
                </div>
              )}

              {/* Dedicated Live Weather Theme Controls */}
              {stagedStyle === 'weather' && (
                <div className="p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] space-y-3 animate-in fade-in">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <CloudSun size={16} className="text-amber-300" />
                      <span className="text-xs font-bold text-[#F5F7FF]">
                        Weather Theme & Temperature
                      </span>
                    </div>

                    <div className="flex items-center bg-[#111726] p-0.5 rounded-lg border border-[#2A3756] text-xs">
                      <button
                        type="button"
                        onClick={() => setStagedTempUnit('C')}
                        className={`px-2.5 py-1 rounded font-bold ${
                          stagedTempUnit === 'C'
                            ? 'bg-[#6FE7D1] text-[#0B1220]'
                            : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                        }`}
                      >
                        °C
                      </button>
                      <button
                        type="button"
                        onClick={() => setStagedTempUnit('F')}
                        className={`px-2.5 py-1 rounded font-bold ${
                          stagedTempUnit === 'F'
                            ? 'bg-[#6FE7D1] text-[#0B1220]'
                            : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                        }`}
                      >
                        °F
                      </button>
                    </div>
                  </div>

                  <div className="text-xs text-[#9AA6C8]">
                    Select live Open-Meteo API weather or preview a weather visual:
                  </div>

                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-2 pt-1">
                    {WEATHER_CONDITIONS.map((cond) => (
                      <button
                        key={cond.id}
                        type="button"
                        onClick={() => setStagedSimulatedCondition(cond.id)}
                        className={`p-2 rounded-xl border text-xs flex items-center gap-2 transition-all ${
                          stagedSimulatedCondition === cond.id
                            ? 'bg-[#1E2B47] border-[#6FE7D1] text-[#F5F7FF] font-bold'
                            : 'bg-[#111726] border-[#232F4A] text-[#9AA6C8] hover:text-[#F5F7FF]'
                        }`}
                      >
                        <span>{cond.icon}</span>
                        <span className="truncate">{cond.label}</span>
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {/* Row: Time Format (24h / 12h) */}
              <div className="p-3.5 sm:p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Clock size={15} className="text-[#6FE7D1]" />
                  <span className="text-[11px] font-semibold uppercase tracking-[0.07em] text-[#9AA6C8]">
                    Time Format
                  </span>
                </div>
                <div className="flex items-center bg-[#111726] p-1 rounded-xl border border-[#2A3756] text-xs">
                  <button
                    type="button"
                    onClick={() => setStagedUse24Hour(true)}
                    className={`px-3 py-1 rounded-lg font-semibold transition-colors ${
                      stagedUse24Hour
                        ? 'bg-[#6FE7D1] text-[#0B1220]'
                        : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                    }`}
                  >
                    24-Hour
                  </button>
                  <button
                    type="button"
                    onClick={() => setStagedUse24Hour(false)}
                    className={`px-3 py-1 rounded-lg font-semibold transition-colors ${
                      !stagedUse24Hour
                        ? 'bg-[#6FE7D1] text-[#0B1220]'
                        : 'text-[#9AA6C8] hover:text-[#F5F7FF]'
                    }`}
                  >
                    12-Hour
                  </button>
                </div>
              </div>

              {/* Row: Day & Date Display */}
              <div className="p-3.5 sm:p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] space-y-2.5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <Calendar size={15} className="text-[#6FE7D1]" />
                    <div className="text-[11px] font-semibold uppercase tracking-[0.07em] text-[#9AA6C8]">
                      Day & Date Display
                    </div>
                  </div>
                  <label className="flex items-center gap-2 cursor-pointer select-none">
                    <span className="text-xs text-[#9AA6C8]">Show Date</span>
                    <input
                      type="checkbox"
                      checked={stagedShowDate}
                      onChange={(e) => setStagedShowDate(e.target.checked)}
                      className="w-4 h-4 rounded text-[#6FE7D1] focus:ring-[#6FE7D1] focus:ring-offset-0 bg-[#1D2840] border-[#2A3756]"
                    />
                  </label>
                </div>

                {stagedShowDate && (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 pt-1">
                    {DATE_FORMAT_OPTIONS.map((opt) => (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setStagedDateFormat(opt.id)}
                        className={`text-left p-2.5 rounded-xl border text-xs transition-all ${
                          stagedDateFormat === opt.id
                            ? 'bg-[#1E2B47] border-[#6FE7D1] text-[#F5F7FF]'
                            : 'bg-[#111726] border-[#232F4A] text-[#9AA6C8] hover:text-[#F5F7FF] hover:border-[#34446B]'
                        }`}
                      >
                        <div className="font-semibold">{opt.label}</div>
                        <div className="text-[11px] font-mono-digits text-[#6FE7D1] mt-0.5 truncate">
                          {opt.sample}
                        </div>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Row 0: Main Clock */}
              <div className="flex items-center justify-between p-3.5 sm:p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] hover:border-[#38486F] transition-all">
                <div className="flex-1 min-w-0 pr-2">
                  <div className="text-[11px] font-semibold uppercase tracking-[0.07em] text-[#9AA6C8]">
                    Main clock
                  </div>
                  <div className="text-base font-bold text-[#F5F7FF] mt-0.5 flex items-center gap-2">
                    <span className="truncate">{getSlotDisplay(0).label}</span>
                    <span className="font-mono-digits text-sm text-[#6FE7D1] font-semibold">
                      · {getSlotDisplay(0).time}
                    </span>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setActivePickerSlot(0)}
                  className="w-10 h-10 rounded-xl bg-[#1D2840] hover:bg-[#263554] text-[#F5F7FF] flex items-center justify-center transition-colors shadow-sm"
                  title="Change main timezone"
                >
                  <Pencil size={17} />
                </button>
              </div>

              {/* Rows 1..4: Secondary Cities with Reorder */}
              {[1, 2, 3, 4].map((slotIdx) => {
                const display = getSlotDisplay(slotIdx)
                const isHidden = !stagedSlots[slotIdx]

                return (
                  <div
                    key={slotIdx}
                    className="flex items-center justify-between p-3.5 sm:p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] hover:border-[#38486F] transition-all"
                  >
                    <div className="flex-1 min-w-0 pr-2">
                      <div className="text-[11px] font-semibold uppercase tracking-[0.07em] text-[#9AA6C8]">
                        City {slotIdx}
                      </div>
                      <div className="text-base font-bold mt-0.5 flex items-center gap-2">
                        <span
                          className={`truncate ${
                            isHidden ? 'text-[#677494] font-normal italic' : 'text-[#F5F7FF]'
                          }`}
                        >
                          {display.label}
                        </span>
                        {display.time && (
                          <span className="font-mono-digits text-sm text-[#9AA6C8] font-semibold">
                            · {display.time}
                          </span>
                        )}
                      </div>
                    </div>

                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        disabled={slotIdx === 1}
                        onClick={() => handleMoveSlot(slotIdx, slotIdx - 1)}
                        className="w-8 h-9 rounded-lg text-[#9AA6C8] hover:text-[#F5F7FF] hover:bg-[#1D2840] disabled:opacity-25 flex items-center justify-center transition-colors"
                        title="Move left"
                      >
                        <ArrowUp size={15} />
                      </button>
                      <button
                        type="button"
                        disabled={slotIdx === 4}
                        onClick={() => handleMoveSlot(slotIdx, slotIdx + 1)}
                        className="w-8 h-9 rounded-lg text-[#9AA6C8] hover:text-[#F5F7FF] hover:bg-[#1D2840] disabled:opacity-25 flex items-center justify-center transition-colors"
                        title="Move right"
                      >
                        <ArrowDown size={15} />
                      </button>
                      <button
                        type="button"
                        onClick={() => setActivePickerSlot(slotIdx)}
                        className="w-10 h-10 rounded-xl bg-[#1D2840] hover:bg-[#263554] text-[#F5F7FF] flex items-center justify-center transition-colors shadow-sm"
                        title={`Change City ${slotIdx}`}
                      >
                        <Pencil size={17} />
                      </button>
                      {!isHidden && (
                        <button
                          type="button"
                          onClick={() => handleClearSlot(slotIdx)}
                          className="w-9 h-10 rounded-xl text-[#9AA6C8] hover:text-[#FF6B6B] hover:bg-[#2D1B22] flex items-center justify-center transition-colors text-xl font-bold"
                          title={`Remove City ${slotIdx}`}
                        >
                          ×
                        </button>
                      )}
                    </div>
                  </div>
                )
              })}
            </div>

            <div className="flex justify-start">
              <button
                type="button"
                onClick={handleResetDefaults}
                className="text-xs text-[#8291B4] hover:text-[#F5F7FF] flex items-center gap-1.5 py-1 transition-colors"
              >
                <RotateCcw size={13} />
                <span>Reset to factory defaults</span>
              </button>
            </div>
          </div>

          {/* Action Footer */}
          <div className="px-6 py-4 border-t border-[#1E2840] bg-[#0E1524] flex items-center justify-end gap-3">
            <button
              type="button"
              onClick={onClose}
              className="px-5 py-2.5 text-sm font-semibold text-[#9AA6C8] hover:text-[#F5F7FF] rounded-xl hover:bg-[#18233A] transition-colors"
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={handleSave}
              className="px-6 py-2.5 text-sm font-bold bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0B1220] rounded-xl shadow-lg shadow-[#6FE7D1]/20 transition-all flex items-center gap-2"
            >
              <Check size={16} strokeWidth={2.5} />
              <span>Save</span>
            </button>
          </div>
        </div>
      </div>

      {activePickerSlot !== null && (
        <ZonePickerModal
          isOpen={true}
          slotIndex={activePickerSlot}
          currentZone={stagedSlots[activePickerSlot]}
          currentTime={currentTime}
          onSelectZone={(zone) => handleSlotSelect(activePickerSlot, zone)}
          onClose={() => setActivePickerSlot(null)}
        />
      )}

      {isThemePickerOpen && (
        <ThemePickerModal
          isOpen={true}
          currentStyleId={stagedStyle}
          onSelectStyle={(newStyle) => setStagedStyle(newStyle)}
          onClose={() => setIsThemePickerOpen(false)}
        />
      )}
    </>
  )
}
