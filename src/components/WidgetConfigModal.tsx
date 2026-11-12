import React, { useState, useEffect, useMemo } from 'react'
import { WidgetInstance, WidgetStyleId, WidgetDateFormat, PhotoAlbum } from '../types/widget'
import { WIDGET_STYLES } from '../data/widgetStyles'
import { getShortLabel, formatTime24, formatDayDate } from '../data/zoneCatalog'
import { loadCustomAlbums } from '../data/photoAlbums'
import { ZonePickerModal } from './ZonePickerModal'
import { ThemePickerModal } from './ThemePickerModal'
import { Widget4x2 } from './Widget4x2'
import { Pencil, X, Check, RotateCcw, Calendar, Image as ImageIcon, Sliders } from 'lucide-react'
import { DEFAULT_SLOTS } from '../utils/storage'

interface WidgetConfigModalProps {
  isOpen: boolean
  widget: WidgetInstance
  currentTime: Date
  onSave: (updatedWidget: WidgetInstance) => void
  onClose: () => void
}

export const WidgetConfigModal: React.FC<WidgetConfigModalProps> = ({
  isOpen,
  widget,
  currentTime,
  onSave,
  onClose,
}) => {
  // Staged state for transactional edits (matching Android WidgetConfigActivity)
  const [stagedStyle, setStagedStyle] = useState<WidgetStyleId>(widget.style)
  const [stagedSlots, setStagedSlots] = useState<
    [string | null, string | null, string | null, string | null, string | null]
  >([...widget.slots])
  const [stagedShowDate, setStagedShowDate] = useState<boolean>(widget.showDate !== false)
  const [stagedDateFormat, setStagedDateFormat] = useState<WidgetDateFormat>(
    widget.dateFormat || 'weekdayDate'
  )

  // Photo background theme staged state
  const albums: PhotoAlbum[] = useMemo(() => loadCustomAlbums(), [])
  const defaultPhoto = albums[0]?.photos[0]?.url || 'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1200&q=80'
  
  const [stagedPhotoUrl, setStagedPhotoUrl] = useState<string>(widget.photoUrl || defaultPhoto)
  const [selectedAlbumId, setSelectedAlbumId] = useState<string>(
    widget.photoAlbumId || albums[0]?.id || ''
  )
  const [stagedPhotoDimming, setStagedPhotoDimming] = useState<number>(widget.photoDimming ?? 0.45)
  const [stagedPhotoBlur, setStagedPhotoBlur] = useState<number>(widget.photoBlur ?? 0)

  // Sub-dialogs state
  const [activePickerSlot, setActivePickerSlot] = useState<number | null>(null)
  const [isThemePickerOpen, setIsThemePickerOpen] = useState(false)

  // Sync staged state whenever widget changes or modal opens
  useEffect(() => {
    if (isOpen) {
      setStagedStyle(widget.style)
      setStagedSlots([...widget.slots])
      setStagedShowDate(widget.showDate !== false)
      setStagedDateFormat(widget.dateFormat || 'weekdayDate')
      setStagedPhotoUrl(widget.photoUrl || defaultPhoto)
      setSelectedAlbumId(widget.photoAlbumId || albums[0]?.id || '')
      setStagedPhotoDimming(widget.photoDimming ?? 0.45)
      setStagedPhotoBlur(widget.photoBlur ?? 0)
      setActivePickerSlot(null)
      setIsThemePickerOpen(false)
    }
  }, [isOpen, widget, defaultPhoto, albums])

  if (!isOpen) return null

  // Preview instance using staged state
  const stagedWidget: WidgetInstance = {
    ...widget,
    style: stagedStyle,
    slots: stagedSlots,
    showDate: stagedShowDate,
    dateFormat: stagedDateFormat,
    photoUrl: stagedPhotoUrl,
    photoAlbumId: selectedAlbumId,
    photoDimming: stagedPhotoDimming,
    photoBlur: stagedPhotoBlur,
  }

  const handleSave = () => {
    onSave(stagedWidget)
    onClose()
  }

  const handleResetDefaults = () => {
    setStagedStyle('midnight')
    setStagedSlots([...DEFAULT_SLOTS])
    setStagedShowDate(true)
    setStagedDateFormat('weekdayDate')
    setStagedPhotoUrl(defaultPhoto)
    setStagedPhotoDimming(0.45)
    setStagedPhotoBlur(0)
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

  const currentStyleConfig = WIDGET_STYLES[stagedStyle]
  const activeAlbum = albums.find((a) => a.id === selectedAlbumId) || albums[0]

  const getSlotDisplay = (slotIndex: number) => {
    const zone = stagedSlots[slotIndex]
    if (slotIndex > 0 && !zone) {
      return { label: '— hidden —', time: '' }
    }
    const label = zone ? getShortLabel(zone) : 'Local'
    const time = formatTime24(currentTime, zone)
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
      label: 'Weekday Only (Original)',
      sample: formatDayDate(currentTime, stagedSlots[0], 'weekdayOnly'),
    },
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
                Your clock
              </h2>
              <p className="text-xs text-[#9AA6C8] mt-1 leading-relaxed">
                Choose a theme, customize the clock background photo, and set up your four cities.
              </p>
            </div>
            <button
              onClick={onClose}
              className="text-[#9AA6C8] hover:text-[#F5F7FF] p-1.5 rounded-lg hover:bg-[#18233A] transition-colors"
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
                  showEditHint={false}
                  className="w-full max-w-md shadow-lg"
                />
              </div>
            </div>

            {/* Config Rows (matching R.layout.activity_widget_config & config_row_background) */}
            <div className="space-y-3">
              {/* Row: Visual Style */}
              <div className="flex items-center justify-between p-3.5 sm:p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] hover:border-[#38486F] transition-all">
                <div className="flex-1 min-w-0 pr-2">
                  <div className="text-[11px] font-semibold uppercase tracking-[0.07em] text-[#9AA6C8]">
                    Visual style
                  </div>
                  <div className="text-base font-bold text-[#F5F7FF] mt-0.5 truncate flex items-center gap-2">
                    <span>{currentStyleConfig.label}</span>
                    {currentStyleConfig.isPhoto && (
                      <span className="text-[10px] font-semibold bg-[#6FE7D1]/20 text-[#6FE7D1] px-1.5 py-0.5 rounded">
                        Photo Theme
                      </span>
                    )}
                  </div>
                </div>
                <button
                  onClick={() => setIsThemePickerOpen(true)}
                  className="w-10 h-10 rounded-xl bg-[#1D2840] hover:bg-[#263554] text-[#F5F7FF] flex items-center justify-center transition-colors shadow-sm"
                  title="Change visual style"
                >
                  <Pencil size={17} />
                </button>
              </div>

              {/* Dedicated Clock Photo Background Controls (When Photo Style is Active) */}
              {stagedStyle === 'photo' && (
                <div className="p-4 rounded-2xl bg-[#141C2E] border border-[#232F4A] space-y-3.5 animate-in fade-in">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <ImageIcon size={16} className="text-[#6FE7D1]" />
                      <span className="text-xs font-bold text-[#F5F7FF]">
                        Clock Album Background
                      </span>
                    </div>
                    <span className="text-[10px] text-[#9AA6C8]">
                      Applied directly inside the clock
                    </span>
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
                        className={`px-2.5 py-1 rounded-lg font-medium whitespace-nowrap transition-colors ${
                          selectedAlbumId === album.id
                            ? 'bg-[#6FE7D1] text-[#0B1220] font-bold'
                            : 'bg-[#1D2840] text-[#9AA6C8] hover:text-[#F5F7FF]'
                        }`}
                      >
                        {album.title.split(' ')[0]}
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

                  {/* Dimming and Blur Sliders for the Clock */}
                  <div className="pt-2 border-t border-[#1F2C47] grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs text-[#9AA6C8]">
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
              )}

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
                  onClick={() => setActivePickerSlot(0)}
                  className="w-10 h-10 rounded-xl bg-[#1D2840] hover:bg-[#263554] text-[#F5F7FF] flex items-center justify-center transition-colors shadow-sm"
                  title="Change main timezone"
                >
                  <Pencil size={17} />
                </button>
              </div>

              {/* Rows 1..4: Secondary Cities */}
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

                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        onClick={() => setActivePickerSlot(slotIdx)}
                        className="w-10 h-10 rounded-xl bg-[#1D2840] hover:bg-[#263554] text-[#F5F7FF] flex items-center justify-center transition-colors shadow-sm"
                        title={`Change City ${slotIdx}`}
                      >
                        <Pencil size={17} />
                      </button>
                      {!isHidden && (
                        <button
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

            {/* Quick reset */}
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

          {/* Action Footer (matching R.id.configSave and R.id.configCancel) */}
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

      {/* Timezone search / selection modal */}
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

      {/* Theme picker modal */}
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
