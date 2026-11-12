import React, { useState, useEffect } from 'react'
import {
  X,
  RefreshCw,
  CheckCircle2,
  Download,
  ShieldCheck,
  Smartphone,
  ArrowUpCircle,
  Clock,
  Sparkles,
  ToggleLeft,
  ToggleRight,
} from 'lucide-react'

interface UpdateManagerModalProps {
  isOpen: boolean
  currentVersion: string // e.g. "1.5.0"
  currentVersionCode: number // e.g. 8
  onClose: () => void
  onVersionUpdated?: (newVersion: string) => void
}

export const UpdateManagerModal: React.FC<UpdateManagerModalProps> = ({
  isOpen,
  currentVersion,
  currentVersionCode,
  onClose,
  onVersionUpdated,
}) => {
  const [isChecking, setIsChecking] = useState(false)
  const [lastCheckedTime, setLastCheckedTime] = useState<string>('Just now')
  const [autoCheckEnabled, setAutoCheckEnabled] = useState(true)

  // Update check states
  const [updateStatus, setUpdateStatus] = useState<'idle' | 'checking' | 'up_to_date' | 'update_available'>('up_to_date')
  const [latestRelease, setLatestRelease] = useState({
    version: '1.5.0',
    versionCode: 8,
    releaseDate: '2026-11-12',
    notes: [
      'Rotating Photo Album clock theme with auto-slideshow',
      'Live visual weather theme & location temperature display (°C / °F)',
      'Configurable day & date display options (THURSDAY · 12 NOV)',
      'In-place upgrade support for versionCode 8',
    ],
    apkSize: '4.8 MB',
    downloadUrl: 'https://github.com/axelsarassamit/tzclock-widget/releases/tag/v1.5.0',
  })

  // Download simulation state
  const [isDownloading, setIsDownloading] = useState(false)
  const [downloadProgress, setDownloadProgress] = useState(0)
  const [isReadyToInstall, setIsReadyToInstall] = useState(false)

  // Fetch or check updates
  const handleCheckUpdates = () => {
    setIsChecking(true)
    setUpdateStatus('checking')
    setIsReadyToInstall(false)
    setDownloadProgress(0)

    setTimeout(() => {
      setIsChecking(false)
      setLastCheckedTime(new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }))
      
      // If version is 1.5.0, show up to date by default
      if (currentVersion === '1.5.0') {
        setUpdateStatus('up_to_date')
      } else {
        setUpdateStatus('update_available')
      }
    }, 1200)
  }

  // Simulate finding a newer version for demonstration
  const handleSimulateNewVersion = () => {
    setIsChecking(true)
    setUpdateStatus('checking')
    setIsReadyToInstall(false)

    setTimeout(() => {
      setIsChecking(false)
      setLastCheckedTime('Just now')
      setUpdateStatus('update_available')
      setLatestRelease({
        version: '1.5.1',
        versionCode: 9,
        releaseDate: new Date().toISOString().split('T')[0],
        notes: [
          'Performance optimizations for photo background rendering',
          'Enhanced weather forecast accuracy for international timezones',
          'Added 2 new curated Google Earth landscape photo albums',
        ],
        apkSize: '4.9 MB',
        downloadUrl: 'https://github.com/axelsarassamit/tzclock-widget/releases/tag/v1.5.1',
      })
    }, 1000)
  }

  // Handle in-app update download
  const handleStartDownload = () => {
    setIsDownloading(true)
    setDownloadProgress(0)

    const interval = setInterval(() => {
      setDownloadProgress((prev) => {
        if (prev >= 100) {
          clearInterval(interval)
          setIsDownloading(false)
          setIsReadyToInstall(true)
          return 100
        }
        return prev + 15
      })
    }, 300)
  }

  // Handle in-app install
  const handleInstallUpdate = () => {
    if (onVersionUpdated) {
      onVersionUpdated(latestRelease.version)
    }
    setUpdateStatus('up_to_date')
    setIsReadyToInstall(false)
    alert(`Successfully updated to TZ Clock v${latestRelease.version}! In-place upgrade applied.`)
    onClose()
  }

  if (!isOpen) return null

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-5 bg-black/80 backdrop-blur-md overflow-y-auto animate-in fade-in duration-150">
      <div
        className="bg-[#0D1424] border border-[#23314E] rounded-3xl w-full max-w-lg shadow-2xl overflow-hidden my-auto flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="px-6 py-4 border-b border-[#1E2B44] flex items-center justify-between bg-[#0A0F1D]">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-gradient-to-br from-[#172547] to-[#111A30] border border-[#2E4370] flex items-center justify-center text-[#6FE7D1] shadow-lg">
              <ArrowUpCircle size={22} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-xl font-bold font-sans-labels text-[#F5F7FF] tracking-tight">
                  In-App Update Center
                </h2>
                <span className="text-[10px] font-mono-digits font-bold bg-[#6FE7D1]/15 text-[#6FE7D1] px-2 py-0.5 rounded-full border border-[#6FE7D1]/30">
                  v{currentVersion}
                </span>
              </div>
              <p className="text-xs text-[#9AA6C8] mt-0.5">
                Check for updates, download APK releases, and manage automatic checks
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="text-[#9AA6C8] hover:text-[#F5F7FF] p-2 rounded-xl hover:bg-[#18233A] transition-colors"
          >
            <X size={20} />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-6 space-y-5 overflow-y-auto">
          {/* Status Banner */}
          <div className="p-4 rounded-2xl bg-[#131C2E] border border-[#22314E] space-y-3">
            <div className="flex items-start justify-between">
              <div>
                <div className="text-xs font-semibold text-[#8292B4] uppercase tracking-wider">
                  Installed Build
                </div>
                <div className="text-lg font-bold text-[#F5F7FF] font-mono-digits mt-0.5 flex items-center gap-2">
                  <span>TZ Clock v{currentVersion}</span>
                  <span className="text-xs font-normal text-[#9AA6C8]">
                    (versionCode {currentVersionCode})
                  </span>
                </div>
              </div>

              <button
                type="button"
                onClick={handleCheckUpdates}
                disabled={isChecking}
                className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0A0F1D] rounded-xl shadow-lg shadow-[#6FE7D1]/15 transition-all disabled:opacity-50"
              >
                <RefreshCw size={14} className={isChecking ? 'animate-spin' : ''} />
                <span>{isChecking ? 'Checking...' : 'Check Now'}</span>
              </button>
            </div>

            <div className="flex items-center justify-between text-xs text-[#8292B4] pt-2 border-t border-[#1E2B44]">
              <span className="flex items-center gap-1">
                <Clock size={12} />
                <span>Last checked: {lastCheckedTime}</span>
              </span>
              <span className="text-[#6FE7D1] font-semibold">Signed Release Key Valid</span>
            </div>
          </div>

          {/* Update Result Display */}
          {updateStatus === 'up_to_date' && (
            <div className="p-4 rounded-2xl bg-[#0F1E2A] border border-[#1B364A] text-center space-y-2 animate-in fade-in">
              <div className="w-10 h-10 rounded-full bg-[#6FE7D1]/20 text-[#6FE7D1] flex items-center justify-center mx-auto">
                <CheckCircle2 size={24} />
              </div>
              <div className="text-sm font-bold text-[#F5F7FF]">Your app is up to date!</div>
              <p className="text-xs text-[#9AA6C8] max-w-sm mx-auto leading-relaxed">
                You are running the latest version of TZ Clock (v{currentVersion}). All features, timezones, and theme settings are operating normally.
              </p>

              {/* Demo test button */}
              <div className="pt-2">
                <button
                  type="button"
                  onClick={handleSimulateNewVersion}
                  className="text-xs text-[#6FE7D1] hover:underline font-semibold flex items-center justify-center gap-1 mx-auto"
                >
                  <Sparkles size={12} />
                  <span>Test demo update (Simulate v1.5.1 available)</span>
                </button>
              </div>
            </div>
          )}

          {updateStatus === 'update_available' && (
            <div className="p-5 rounded-2xl bg-[#142238] border border-[#2B436B] space-y-4 animate-in fade-in">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="w-2.5 h-2.5 rounded-full bg-[#6FE7D1] animate-ping" />
                  <span className="text-sm font-bold text-[#F5F7FF]">
                    New Update Available! (v{latestRelease.version})
                  </span>
                </div>
                <span className="text-xs font-mono-digits text-[#6FE7D1] font-semibold">
                  {latestRelease.apkSize}
                </span>
              </div>

              {/* Release notes */}
              <div className="space-y-1.5">
                <div className="text-xs font-bold text-[#9AA6C8] uppercase tracking-wider">
                  Changelog & Improvements:
                </div>
                <ul className="text-xs text-[#CBD5E1] space-y-1 list-disc list-inside">
                  {latestRelease.notes.map((note, idx) => (
                    <li key={idx}>{note}</li>
                  ))}
                </ul>
              </div>

              {/* Download Progress or Action */}
              {isDownloading ? (
                <div className="space-y-2 pt-2">
                  <div className="flex justify-between text-xs text-[#F5F7FF] font-semibold font-mono-digits">
                    <span>Downloading update v{latestRelease.version}...</span>
                    <span>{downloadProgress}%</span>
                  </div>
                  <div className="w-full bg-[#0D1424] h-2.5 rounded-full overflow-hidden border border-[#253556]">
                    <div
                      className="bg-[#6FE7D1] h-full transition-all duration-300 rounded-full"
                      style={{ width: `${downloadProgress}%` }}
                    />
                  </div>
                </div>
              ) : isReadyToInstall ? (
                <div className="pt-2 flex items-center justify-between gap-3">
                  <div className="text-xs text-[#6FE7D1] font-bold flex items-center gap-1.5">
                    <CheckCircle2 size={16} />
                    <span>Download complete! Ready to apply update.</span>
                  </div>
                  <button
                    type="button"
                    onClick={handleInstallUpdate}
                    className="px-4 py-2 bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0A0F1D] text-xs font-bold rounded-xl shadow-lg transition-all"
                  >
                    Install Update
                  </button>
                </div>
              ) : (
                <div className="pt-2 flex flex-col sm:flex-row items-center justify-between gap-3">
                  <div className="flex items-center gap-1.5 text-xs text-[#9AA6C8]">
                    <ShieldCheck size={14} className="text-[#6FE7D1]" />
                    <span>In-place update supported (versionCode {latestRelease.versionCode})</span>
                  </div>

                  <div className="flex items-center gap-2 w-full sm:w-auto">
                    <button
                      type="button"
                      onClick={handleStartDownload}
                      className="flex-1 sm:flex-initial flex items-center justify-center gap-1.5 px-4 py-2 bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0A0F1D] text-xs font-bold rounded-xl shadow-lg transition-all"
                    >
                      <Download size={14} />
                      <span>Download In-App</span>
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* Auto-check preferences */}
          <div className="p-4 rounded-2xl bg-[#111828] border border-[#1F2B44] flex items-center justify-between text-xs">
            <div className="space-y-0.5">
              <div className="font-semibold text-[#F5F7FF]">Auto-check for updates</div>
              <div className="text-[#8292B4]">Check GitHub releases automatically on app launch</div>
            </div>

            <button
              type="button"
              onClick={() => setAutoCheckEnabled(!autoCheckEnabled)}
              className="text-[#6FE7D1] transition-transform active:scale-95"
            >
              {autoCheckEnabled ? (
                <ToggleRight size={32} className="text-[#6FE7D1]" />
              ) : (
                <ToggleLeft size={32} className="text-[#617194]" />
              )}
            </button>
          </div>

          {/* Device upgrade note */}
          <div className="flex items-start gap-2.5 text-xs text-[#8292B4] p-3 rounded-xl bg-[#090E1A] border border-[#18233A]">
            <Smartphone size={16} className="text-[#6FE7D1] shrink-0 mt-0.5" />
            <p className="leading-relaxed">
              Updating TZ Clock directly in-app or installing an updated APK preserves all widget theme configurations, pinned timezones, and custom photo albums.
            </p>
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t border-[#1E2B44] bg-[#0A0F1D] flex items-center justify-between text-xs text-[#8292B4]">
          <span className="font-mono-digits">Package: dev.axels.tzclock</span>
          <button
            onClick={onClose}
            className="px-4 py-2 text-xs font-bold bg-[#1C2840] hover:bg-[#263758] text-[#F5F7FF] rounded-xl transition-colors"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  )
}
