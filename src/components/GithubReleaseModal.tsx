import React from 'react'
import { X, Github, ExternalLink, CheckCircle2, ShieldCheck, Smartphone, Tag } from 'lucide-react'

interface GithubReleaseModalProps {
  isOpen: boolean
  onClose: () => void
  onOpenUpdateCenter?: () => void
}

export const GithubReleaseModal: React.FC<GithubReleaseModalProps> = ({
  isOpen,
  onClose,
  onOpenUpdateCenter,
}) => {
  if (!isOpen) return null

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-5 bg-black/80 backdrop-blur-md overflow-y-auto animate-in fade-in duration-150"
      onClick={onClose}
    >
      <div
        className="bg-[#0B1220] border border-[#25324E] rounded-3xl w-full max-w-2xl shadow-2xl overflow-hidden my-auto flex flex-col max-h-[90vh]"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="px-6 py-4 border-b border-[#1E2840] flex items-center justify-between bg-[#0E1626]">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-[#172238] border border-[#2A3B5C] flex items-center justify-center text-[#F5F7FF] shadow-lg">
              <Github size={20} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-xl font-bold font-sans-labels text-[#F5F7FF] tracking-tight">
                  Release v1.5.1
                </h2>
                <span className="text-xs font-semibold text-[#6FE7D1] flex items-center gap-1">
                  <Tag size={12} />
                  <span>versionCode 9</span>
                </span>
              </div>
              <p className="text-xs text-[#9AA6C8] mt-0.5 font-mono-digits">
                axelsarassamit/tzclock-widget · dev.axels.tzclock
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

        <div className="p-6 space-y-5 overflow-y-auto">
          {/* Release Highlights */}
          <div className="p-4 rounded-2xl bg-[#121B2E] border border-[#212E48] space-y-2.5">
            <div className="text-sm font-bold text-[#F5F7FF]">
              What&apos;s Ready in v1.5.1
            </div>

            <ul className="space-y-2 text-xs text-[#CBD5E1] list-disc list-inside leading-relaxed">
              <li>
                <strong className="text-[#6FE7D1]">Native Android 4×2 Widget Project (android/):</strong> Real Kotlin <code className="text-[#6FE7D1]">AppWidgetProvider</code> using native <code className="text-[#6FE7D1]">TextClock</code>, Jetpack Compose settings companion, DataStore persistence, and WorkManager background weather/photo updates.
              </li>
              <li>
                <strong className="text-[#6FE7D1]">Real Signed APK Pipeline:</strong> GitHub Actions (<code className="text-[#6FE7D1]">.github/workflows/release.yml</code>) compiles, lints, tests, and signs a valid Android APK with JDK 17 + Android SDK and verifies the signature before publishing.
              </li>
              <li>
                <strong className="text-[#6FE7D1]">Offline Installable Phone PWA:</strong> Full Web App Manifest, Service Worker caching, bundled landscape wallpapers, 12h/24h format toggle, city reordering, and Wake Lock keep-awake fullscreen mode.
              </li>
            </ul>
          </div>

          {/* Upgrade & Certificate Notice */}
          <div className="p-4 rounded-2xl bg-[#0F172A] border border-[#1E293B] flex items-start gap-3">
            <ShieldCheck size={20} className="text-[#6FE7D1] shrink-0 mt-0.5" />
            <div className="space-y-1 text-xs text-[#94A3B8]">
              <div className="font-bold text-[#F8FAFC]">Real APK Compilation via Android Studio or GitHub Actions</div>
              <p className="leading-relaxed">
                Android APKs must be compiled and signed by Android Gradle Plugin + Android Build Tools (never raw zip archives). Open the <code className="text-[#6FE7D1]">android/</code> folder in Android Studio to build directly onto your phone, or push tag <code className="text-[#6FE7D1]">v1.5.1</code> to build & publish on GitHub Releases.
              </p>
            </div>
          </div>

          {/* Links */}
          <div className="space-y-2">
            <a
              href="https://github.com/axelsarassamit/tzclock-widget/releases"
              target="_blank"
              rel="noreferrer"
              className="flex items-center justify-between p-3.5 rounded-2xl bg-[#141D30] hover:bg-[#1E2A44] border border-[#23314E] transition-all group"
            >
              <div className="flex items-center gap-3">
                <Smartphone size={18} className="text-[#6FE7D1]" />
                <div>
                  <div className="text-sm font-bold text-[#F5F7FF] group-hover:text-[#6FE7D1]">
                    GitHub Releases — TZClock v1.5.1 APK
                  </div>
                  <div className="text-[11px] text-[#8696B8] font-mono-digits">
                    github.com/axelsarassamit/tzclock-widget/releases
                  </div>
                </div>
              </div>
              <span className="text-xs font-bold bg-[#1C2840] text-[#6FE7D1] px-3 py-1.5 rounded-xl flex items-center gap-1.5 group-hover:bg-[#6FE7D1] group-hover:text-[#0B1220] transition-colors">
                <span>Open</span>
                <ExternalLink size={12} />
              </span>
            </a>

            <a
              href="https://github.com/axelsarassamit/tzclock-widget/actions"
              target="_blank"
              rel="noreferrer"
              className="flex items-center justify-between p-3.5 rounded-2xl bg-[#141D30] hover:bg-[#1E2A44] border border-[#23314E] transition-all group"
            >
              <div className="flex items-center gap-3">
                <Github size={18} className="text-[#9AA6C8]" />
                <div>
                  <div className="text-sm font-bold text-[#F5F7FF] group-hover:text-[#6FE7D1]">
                    GitHub Actions Build Pipeline
                  </div>
                  <div className="text-[11px] text-[#8696B8]">
                    View native Android Gradle CI status & download workflow APK artifacts
                  </div>
                </div>
              </div>
              <ExternalLink size={14} className="text-[#9AA6C8]" />
            </a>
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t border-[#1E2840] bg-[#0E1626] flex items-center justify-between">
          <div className="flex items-center gap-2 text-xs text-[#8292B4]">
            <CheckCircle2 size={14} className="text-[#6FE7D1]" />
            <span>dev.axels.tzclock · v1.5.1 (9)</span>
          </div>

          <div className="flex items-center gap-2">
            {onOpenUpdateCenter && (
              <button
                type="button"
                onClick={() => {
                  onClose()
                  onOpenUpdateCenter()
                }}
                className="px-4 py-2 text-xs font-semibold bg-[#1C2942] hover:bg-[#283A5D] text-[#6FE7D1] border border-[#2D416B] rounded-xl transition-colors"
              >
                Update Center
              </button>
            )}

            <button
              onClick={onClose}
              className="px-5 py-2 text-xs font-bold bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0B1220] rounded-xl shadow-lg transition-all"
            >
              Close
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}
