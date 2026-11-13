import React, { useState } from 'react'
import { Download, Smartphone, X } from 'lucide-react'
import { usePWAInstall } from '../hooks/usePWAInstall'

export const PWAInstallButton: React.FC = () => {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall()
  const [showGuide, setShowGuide] = useState(false)

  if (isInstalled) {
    return null
  }

  if (isInstallable) {
    return (
      <button
        type="button"
        onClick={install}
        className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold rounded-xl bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0B1220] transition-colors shadow-sm whitespace-nowrap shrink-0"
        title="Install TZ Clock on your phone or desktop"
      >
        <Download size={14} strokeWidth={2.5} />
        <span>Install App</span>
      </button>
    )
  }

  return (
    <>
      <button
        type="button"
        onClick={() => setShowGuide(true)}
        className="flex items-center gap-1.5 px-3 py-2 text-xs font-semibold rounded-xl bg-[#17233B] hover:bg-[#203152] text-[#6FE7D1] border border-[#2B3E63] transition-colors whitespace-nowrap shrink-0"
        title="Install TZ Clock on your phone"
      >
        <Smartphone size={14} />
        <span className="hidden sm:inline">{isIOS ? 'Add to Home' : 'Phone Setup'}</span>
      </button>

      {showGuide && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-md"
          onClick={() => setShowGuide(false)}
        >
          <div
            className="w-full max-w-md rounded-3xl bg-[#0D1424] border border-[#25324E] p-6 shadow-2xl space-y-4"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-[#F5F7FF]">Install TZ Clock on Phone</h3>
              <button
                type="button"
                onClick={() => setShowGuide(false)}
                className="p-2 text-[#9AA6C8] hover:text-[#F5F7FF] rounded-xl hover:bg-[#18233A]"
                aria-label="Close"
              >
                <X size={18} />
              </button>
            </div>

            {isIOS ? (
              <div className="space-y-2 text-sm text-[#CBD5E1] leading-relaxed">
                <p>To install TZ Clock as a standalone clock app on iPhone or iPad:</p>
                <ol className="list-decimal list-inside space-y-1.5 text-xs text-[#9AA6C8]">
                  <li>Tap the <strong>Share</strong> icon in the Safari toolbar.</li>
                  <li>Scroll down and choose <strong>Add to Home Screen</strong>.</li>
                  <li>Launch from your home screen and enable Fullscreen Keep-Awake mode.</li>
                </ol>
              </div>
            ) : (
              <div className="space-y-3 text-xs text-[#CBD5E1] leading-relaxed">
                <p>
                  <strong>Option 1 — Standalone Web Clock (Instant):</strong> Open this app URL in Chrome on Android, tap the browser menu (⋮), and choose <strong>Add to Home screen / Install app</strong>. It works offline with Wake Lock support.
                </p>
                <p>
                  <strong>Option 2 — Native Android 4×2 Home-Screen Widget APK:</strong> The complete native Kotlin AppWidget project (<code className="text-[#6FE7D1]">android/</code>) is included in the repository and compiles via Gradle / GitHub Actions into a signed <code className="text-[#6FE7D1]">dev.axels.tzclock</code> v1.5.1 APK.
                </p>
              </div>
            )}

            <button
              type="button"
              onClick={() => setShowGuide(false)}
              className="w-full py-2.5 rounded-xl bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0B1220] text-xs font-bold transition-colors"
            >
              Got it
            </button>
          </div>
        </div>
      )}
    </>
  )
}
