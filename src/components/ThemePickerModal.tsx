import React from 'react'
import { WidgetStyleId } from '../types/widget'
import { ALL_STYLES } from '../data/widgetStyles'
import { X, Check } from 'lucide-react'

interface ThemePickerModalProps {
  isOpen: boolean
  currentStyleId: WidgetStyleId
  onSelectStyle: (styleId: WidgetStyleId) => void
  onClose: () => void
}

export const ThemePickerModal: React.FC<ThemePickerModalProps> = ({
  isOpen,
  currentStyleId,
  onSelectStyle,
  onClose,
}) => {
  if (!isOpen) return null

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 backdrop-blur-sm animate-in fade-in duration-150">
      <div
        className="bg-[#121927] border border-[#25324E] rounded-2xl w-full max-w-md shadow-2xl overflow-hidden flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="px-5 py-4 border-b border-[#25324E] flex items-center justify-between">
          <div>
            <h3 className="text-lg font-bold text-[#F5F7FF] tracking-tight">Choose a visual style</h3>
            <p className="text-xs text-[#9AA6C8] mt-0.5">
              Curated canonical themes & Frosted Glass for photo backgrounds
            </p>
          </div>
          <button
            onClick={onClose}
            className="text-[#9AA6C8] hover:text-[#F5F7FF] p-1.5 rounded-lg hover:bg-[#1C273E] transition-colors"
          >
            <X size={18} />
          </button>
        </div>

        {/* Theme List */}
        <div className="p-4 space-y-2.5 overflow-y-auto max-h-[60vh]">
          {ALL_STYLES.map((style) => {
            const isSelected = style.id === currentStyleId
            return (
              <button
                key={style.id}
                onClick={() => {
                  onSelectStyle(style.id)
                  onClose()
                }}
                className={`w-full text-left p-3.5 rounded-xl border transition-all flex items-center justify-between group ${
                  isSelected
                    ? 'border-[#6FE7D1] ring-2 ring-[#6FE7D1]/30 bg-[#162136]'
                    : 'border-[#25324E] hover:border-[#3E4F75] bg-[#162033]'
                }`}
              >
                <div className="flex items-center gap-3.5">
                  {/* Visual theme mini swatch preview */}
                  <div
                    className="w-14 h-9 rounded-lg flex items-center justify-center border shadow-inner shrink-0 relative overflow-hidden"
                    style={{
                      background: style.isPhoto
                        ? 'url("https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=200&q=70") center/cover'
                        : style.isWeather
                        ? 'linear-gradient(155deg, #0D4782 0%, #1B6EC2 55%, #48A3E8 100%)'
                        : style.background,
                      border: style.border,
                      borderRadius: style.id === 'mono' ? '6px' : '9px',
                    }}
                  >
                    {style.isPhoto && <div className="absolute inset-0 bg-black/40" />}
                    {style.isWeather && (
                      <div className="absolute -top-2 -right-2 w-6 h-6 rounded-full bg-amber-300/60 blur-[3px]" />
                    )}
                    <span
                      className="font-mono-digits font-bold text-xs relative z-10"
                      style={{
                        color: style.accent,
                        textShadow: style.isPhoto || style.isWeather ? '0 1px 4px rgba(0,0,0,0.8)' : 'none',
                      }}
                    >
                      14:32
                    </span>
                  </div>

                  <div>
                    <div className="font-semibold text-sm text-[#F5F7FF] flex items-center gap-2">
                      {style.label}
                      {isSelected && (
                        <span className="text-[10px] font-medium bg-[#6FE7D1]/20 text-[#6FE7D1] px-1.5 py-0.2 rounded">
                          Active
                        </span>
                      )}
                    </div>
                    <div className="flex items-center gap-2 mt-1">
                      {/* Color dots */}
                      <div className="flex items-center gap-1">
                        <span
                          className="w-2.5 h-2.5 rounded-full border border-black/20"
                          style={{ backgroundColor: style.accent }}
                          title={`Accent: ${style.accent}`}
                        />
                        <span
                          className="w-2.5 h-2.5 rounded-full border border-black/20"
                          style={{ backgroundColor: style.textPrimary }}
                          title={`Primary: ${style.textPrimary}`}
                        />
                        <span
                          className="w-2.5 h-2.5 rounded-full border border-black/20"
                          style={{ backgroundColor: style.textMuted }}
                          title={`Muted: ${style.textMuted}`}
                        />
                      </div>
                      <span className="text-[11px] text-[#8695B8]">
                        {style.isDark ? 'Dark surface' : 'Light surface'}
                      </span>
                    </div>
                  </div>
                </div>

                <div className="shrink-0 pl-2">
                  {isSelected ? (
                    <div className="w-6 h-6 rounded-full bg-[#6FE7D1] text-[#0B1220] flex items-center justify-center">
                      <Check size={14} strokeWidth={3} />
                    </div>
                  ) : (
                    <div className="w-6 h-6 rounded-full border border-[#3E4F75] group-hover:border-[#6FE7D1]/50" />
                  )}
                </div>
              </button>
            )
          })}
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
