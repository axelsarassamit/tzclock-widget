import React, { useState, useMemo } from 'react'
import {
  getAllSortedZones,
  getShortLabel,
  getOffsetLabel,
  formatTime24,
  FAVORITE_ZONES,
} from '../data/zoneCatalog'
import { Search, X, Check, Smartphone, Globe } from 'lucide-react'

interface ZonePickerModalProps {
  isOpen: boolean
  slotIndex: number // 0 = main, 1..4 = secondary
  currentZone: string | null
  currentTime: Date
  onSelectZone: (zone: string | null) => void
  onClose: () => void
}

export const ZonePickerModal: React.FC<ZonePickerModalProps> = ({
  isOpen,
  slotIndex,
  currentZone,
  currentTime,
  onSelectZone,
  onClose,
}) => {
  const [searchQuery, setSearchQuery] = useState('')

  const allZones = useMemo(() => getAllSortedZones(), [])

  const filteredZones = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    if (!q) return allZones
    return allZones.filter((zone) => {
      const city = getShortLabel(zone).toLowerCase()
      const raw = zone.toLowerCase()
      return raw.includes(q) || city.includes(q)
    })
  }, [allZones, searchQuery])

  if (!isOpen) return null

  const isMainSlot = slotIndex === 0
  const title = isMainSlot ? 'Pick main timezone' : 'Pick timezone'

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 backdrop-blur-sm animate-in fade-in duration-150">
      <div
        className="bg-[#121927] border border-[#25324E] rounded-2xl w-full max-w-lg shadow-2xl flex flex-col max-h-[85vh] overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="px-5 py-4 border-b border-[#25324E] flex items-center justify-between">
          <div>
            <h3 className="text-lg font-bold text-[#F5F7FF] tracking-tight">{title}</h3>
            <p className="text-xs text-[#9AA6C8] mt-0.5">
              {isMainSlot
                ? 'Select a fixed home city or use device local time'
                : `Select a city for Slot ${slotIndex}`}
            </p>
          </div>
          <button
            onClick={onClose}
            className="text-[#9AA6C8] hover:text-[#F5F7FF] p-1.5 rounded-lg hover:bg-[#1C273E] transition-colors"
            aria-label="Close"
          >
            <X size={18} />
          </button>
        </div>

        {/* Search Bar */}
        <div className="p-4 border-b border-[#25324E]/60 bg-[#0F1524]/60">
          <div className="relative">
            <Search
              size={16}
              className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#9AA6C8]"
            />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search timezones (e.g. Tokyo, London, New York, UTC)"
              autoFocus
              className="w-full bg-[#18233A] border border-[#2D3C5E] text-[#F5F7FF] placeholder-[#6F7D9E] rounded-xl pl-9 pr-9 py-2.5 text-sm focus:outline-none focus:border-[#6FE7D1] focus:ring-1 focus:ring-[#6FE7D1] transition-all"
            />
            {searchQuery && (
              <button
                onClick={() => setSearchQuery('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-[#9AA6C8] hover:text-[#F5F7FF]"
              >
                <X size={15} />
              </button>
            )}
          </div>

          {/* Option for slot 0: Use phone's current timezone */}
          {isMainSlot && (
            <button
              onClick={() => {
                onSelectZone(null)
                onClose()
              }}
              className={`w-full mt-2.5 flex items-center justify-between px-3.5 py-2.5 rounded-xl border transition-colors ${
                currentZone === null
                  ? 'bg-[#6FE7D1]/10 border-[#6FE7D1]/50 text-[#6FE7D1]'
                  : 'bg-[#18233A] border-[#25324E] text-[#9AA6C8] hover:text-[#F5F7FF] hover:border-[#38486E]'
              }`}
            >
              <div className="flex items-center gap-2.5 text-xs font-semibold">
                <Smartphone size={15} />
                <span>Use device's current timezone (Local)</span>
              </div>
              {currentZone === null && <Check size={16} />}
            </button>
          )}
        </div>

        {/* List of Timezones */}
        <div className="overflow-y-auto flex-1 divide-y divide-[#1D273E] px-2 py-1">
          {filteredZones.length === 0 ? (
            <div className="py-12 text-center text-sm text-[#9AA6C8]">
              No timezones matching &quot;{searchQuery}&quot;
            </div>
          ) : (
            filteredZones.map((zone) => {
              const isSelected = currentZone === zone
              const isFav = FAVORITE_ZONES.includes(zone) && !searchQuery
              const short = getShortLabel(zone)
              const time = formatTime24(currentTime, zone)
              const offset = getOffsetLabel(zone, currentTime)

              return (
                <button
                  key={zone}
                  onClick={() => {
                    onSelectZone(zone)
                    onClose()
                  }}
                  className={`w-full flex items-center justify-between px-3.5 py-2.5 rounded-xl transition-all text-left ${
                    isSelected
                      ? 'bg-[#6FE7D1]/15 text-[#F5F7FF]'
                      : 'hover:bg-[#1A243A] text-[#E0E6F5]'
                  }`}
                >
                  <div className="flex items-center gap-2.5 min-w-0 pr-2">
                    <Globe
                      size={14}
                      className={isSelected ? 'text-[#6FE7D1]' : 'text-[#6F7D9E] shrink-0'}
                    />
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        <span className="font-semibold text-sm truncate">{short}</span>
                        {isFav && (
                          <span className="text-[10px] px-1.5 py-0.5 rounded bg-[#25324E] text-[#9AA6C8]">
                            Quick pick
                          </span>
                        )}
                      </div>
                      <div className="text-[11px] text-[#8695B8] truncate">{zone}</div>
                    </div>
                  </div>

                  <div className="flex items-center gap-3 shrink-0 text-right">
                    <div className="text-right">
                      <div className="font-mono-digits font-bold text-sm text-[#F5F7FF]">
                        {time}
                      </div>
                      <div className="text-[10px] font-mono-digits text-[#8695B8]">{offset}</div>
                    </div>
                    {isSelected && (
                      <Check size={16} className="text-[#6FE7D1] shrink-0" />
                    )}
                  </div>
                </button>
              )
            })
          )}
        </div>

        {/* Footer */}
        <div className="px-5 py-3 border-t border-[#25324E] bg-[#0E1523] flex justify-end">
          <button
            onClick={onClose}
            className="px-4 py-2 text-sm font-medium text-[#9AA6C8] hover:text-[#F5F7FF] rounded-lg transition-colors"
          >
            Cancel
          </button>
        </div>
      </div>
    </div>
  )
}
