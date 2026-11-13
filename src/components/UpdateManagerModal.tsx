import React, { useState } from 'react'
import {
  X,
  RefreshCw,
  CheckCircle2,
  ExternalLink,
  ShieldCheck,
  Smartphone,
  ArrowUpCircle,
  Clock,
  AlertCircle,
} from 'lucide-react'

interface UpdateManagerModalProps {
  isOpen: boolean
  currentVersion: string
  currentVersionCode: number
  onClose: () => void
  onVersionUpdated?: (newVersion: string) => void
}

interface ReleaseInfo {
  version: string
  publishedAt: string
  notes: string
  htmlUrl: string
  apkAssetUrl?: string
}

export const UpdateManagerModal: React.FC<UpdateManagerModalProps> = ({
  isOpen,
  currentVersion,
  currentVersionCode,
  onClose,
}) => {
  const [isChecking, setIsChecking] = useState(false)
  const [lastCheckedTime, setLastCheckedTime] = useState<string>('Not checked yet')
  const [updateStatus, setUpdateStatus] = useState<
    'idle' | 'up_to_date' | 'update_available' | 'error'
  >('up_to_date')
  const [errorNote, setErrorNote] = useState<string | null>(null)
  const [latestRelease, setLatestRelease] = useState<ReleaseInfo | null>(null)

  const handleCheckUpdates = async () => {
    setIsChecking(true)
    setErrorNote(null)

    try {
      const res = await fetch(
        'https://api.github.com/repos/axelsarassamit/tzclock-widget/releases/latest',
        { headers: { Accept: 'application/vnd.github+json' } }
      )
      setLastCheckedTime(new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }))

      if (!res.ok) {
        if (res.status === 404) {
          setUpdateStatus('up_to_date')
          setErrorNote('No published GitHub release tag found yet; running local v1.5.1 build.')
        } else {
          throw new Error(`GitHub API status ${res.status}`)
        }
        return
      }

      const data = await res.json()
      const tagName = String(data.tag_name || '').replace(/^v/i, '')
      const apkAsset = Array.isArray(data.assets)
        ? data.assets.find((a: { name?: string }) => a.name?.endsWith('.apk'))
        : undefined

      setLatestRelease({
        version: tagName || currentVersion,
        publishedAt: String(data.published_at || '').slice(0, 10),
        notes: String(data.body || 'New release published on GitHub.'),
        htmlUrl: String(data.html_url || 'https://github.com/axelsarassamit/tzclock-widget/releases'),
        apkAssetUrl: apkAsset?.browser_download_url,
      })

      if (tagName && tagName !== currentVersion && tagName > currentVersion) {
        setUpdateStatus('update_available')
      } else {
        setUpdateStatus('up_to_date')
      }
    } catch {
      setUpdateStatus('error')
      setErrorNote('Could not reach GitHub Releases (offline or rate-limited).')
    } finally {
      setIsChecking(false)
    }
  }

  if (!isOpen) return null

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-5 bg-black/80 backdrop-blur-md overflow-y-auto animate-in fade-in duration-150"
      onClick={onClose}
    >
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
              <h2 className="text-xl font-bold font-sans-labels text-[#F5F7FF] tracking-tight">
                Update Center
              </h2>
              <p className="text-xs text-[#9AA6C8] mt-0.5">
                v{currentVersion} · versionCode {currentVersionCode}
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="text-[#9AA6C8] hover:text-[#F5F7FF] p-2 rounded-xl hover:bg-[#18233A] transition-colors"
            aria-label="Close"
          >
            <X size={20} />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-6 space-y-5 overflow-y-auto">
          <div className="p-4 rounded-2xl bg-[#131C2E] border border-[#22314E] space-y-3">
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="text-xs font-semibold text-[#8292B4] uppercase tracking-wider">
                  Current Build
                </div>
                <div className="text-lg font-bold text-[#F5F7FF] font-mono-digits mt-0.5">
                  TZ Clock v{currentVersion}
                </div>
              </div>

              <button
                type="button"
                onClick={handleCheckUpdates}
                disabled={isChecking}
                className="flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0A0F1D] rounded-xl shadow-lg shadow-[#6FE7D1]/15 transition-all disabled:opacity-50"
              >
                <RefreshCw size={14} className={isChecking ? 'animate-spin' : ''} />
                <span>{isChecking ? 'Checking...' : 'Check GitHub'}</span>
              </button>
            </div>

            <div className="flex items-center justify-between text-xs text-[#8292B4] pt-2 border-t border-[#1E2B44]">
              <span className="flex items-center gap-1">
                <Clock size={12} />
                <span>Last checked: {lastCheckedTime}</span>
              </span>
              <span className="text-[#6FE7D1] font-semibold">dev.axels.tzclock</span>
            </div>
          </div>

          {errorNote && (
            <div className="p-3.5 rounded-2xl bg-[#172033] border border-[#2B3B5E] text-xs text-[#CBD5E1] flex items-start gap-2.5">
              <AlertCircle size={16} className="text-amber-300 shrink-0 mt-0.5" />
              <span>{errorNote}</span>
            </div>
          )}

          {updateStatus === 'up_to_date' && (
            <div className="p-4 rounded-2xl bg-[#0F1E2A] border border-[#1B364A] text-center space-y-2">
              <div className="w-10 h-10 rounded-full bg-[#6FE7D1]/20 text-[#6FE7D1] flex items-center justify-center mx-auto">
                <CheckCircle2 size={24} />
              </div>
              <div className="text-sm font-bold text-[#F5F7FF]">Running v{currentVersion}</div>
              <p className="text-xs text-[#9AA6C8] max-w-sm mx-auto leading-relaxed">
                Your configured timezones, secondary city slots, themes, and custom photo albums are saved locally and automatically preserved across updates.
              </p>
            </div>
          )}

          {updateStatus === 'update_available' && latestRelease && (
            <div className="p-5 rounded-2xl bg-[#142238] border border-[#2B436B] space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-sm font-bold text-[#F5F7FF]">
                  New Release: v{latestRelease.version}
                </span>
                {latestRelease.publishedAt && (
                  <span className="text-xs font-mono-digits text-[#6FE7D1]">
                    {latestRelease.publishedAt}
                  </span>
                )}
              </div>

              <div className="flex items-center gap-2 pt-1">
                <a
                  href={latestRelease.apkAssetUrl || latestRelease.htmlUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="flex-1 flex items-center justify-center gap-1.5 px-4 py-2.5 bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0A0F1D] text-xs font-bold rounded-xl transition-all"
                >
                  <ExternalLink size={14} />
                  <span>{latestRelease.apkAssetUrl ? 'Download Signed APK' : 'Open Release'}</span>
                </a>
              </div>
            </div>
          )}

          <div className="flex items-start gap-2.5 text-xs text-[#8292B4] p-3.5 rounded-xl bg-[#090E1A] border border-[#18233A]">
            <ShieldCheck size={16} className="text-[#6FE7D1] shrink-0 mt-0.5" />
            <p className="leading-relaxed">
              Native Android APK releases (<code className="text-[#6FE7D1]">versionCode 9</code>) preserve in-place upgrades when signed with the same repository keystore (<code className="text-[#6FE7D1]">RELEASE_KEYSTORE_BASE64</code> or project <code className="text-[#6FE7D1]">debug.keystore</code>).
            </p>
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t border-[#1E2B44] bg-[#0A0F1D] flex items-center justify-between text-xs text-[#8292B4]">
          <span className="flex items-center gap-1.5 font-mono-digits">
            <Smartphone size={13} className="text-[#6FE7D1]" />
            <span>dev.axels.tzclock</span>
          </span>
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
