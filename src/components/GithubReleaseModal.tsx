import React from 'react'
import { X, Github, Download, CheckCircle2, ShieldCheck, Sparkles, Tag } from 'lucide-react'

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
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-5 bg-black/80 backdrop-blur-md overflow-y-auto animate-in fade-in duration-150">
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
                  GitHub Release v1.5.0
                </h2>
                <span className="text-[11px] font-bold bg-[#6FE7D1]/20 text-[#6FE7D1] px-2.5 py-0.5 rounded-full border border-[#6FE7D1]/30 flex items-center gap-1">
                  <Tag size={12} />
                  <span>Latest Release</span>
                </span>
              </div>
              <p className="text-xs text-[#9AA6C8] mt-0.5 font-mono-digits">
                axelsarassamit/tzclock-widget · Version 1.5.0 (versionCode 8)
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

        <div className="p-6 space-y-6 overflow-y-auto">
          {/* Release Highlights */}
          <div className="p-4 rounded-2xl bg-[#121B2E] border border-[#212E48] space-y-3">
            <div className="flex items-center gap-2 text-sm font-bold text-[#F5F7FF]">
              <Sparkles size={16} className="text-[#6FE7D1]" />
              <span>Release Notes — v1.5.0</span>
            </div>

            <ul className="space-y-2 text-xs text-[#CBD5E1] list-disc list-inside leading-relaxed">
              <li>
                <strong className="text-[#6FE7D1]">Rotating Photo Album Theme:</strong> Clock widgets can now auto-rotate background pictures directly inside the widget from any selected Google Photos album.
              </li>
              <li>
                <strong className="text-[#6FE7D1]">Live Weather & Location Temperature:</strong> Added visual weather backgrounds (sun rays, rain, snowfall, thunderstorm FX) + live location temperature display (°C / °F) on main clock and secondary city slots.
              </li>
              <li>
                <strong className="text-[#6FE7D1]">Day & Date Display:</strong> Configurable weekday & calendar date format options (`THURSDAY · 12 NOV`, `12 NOV 2026`, etc.).
              </li>
              <li>
                <strong className="text-[#6FE7D1]">In-Place Upgrade Compatibility:</strong> Version 1.5.0 uses `versionCode 8` and retains certificate signing compatibility with previous v1.3.x & v1.4.x releases for seamless in-place updates.
              </li>
            </ul>
          </div>

          {/* Upgrade & Certificate Notice */}
          <div className="p-4 rounded-2xl bg-[#0F172A] border border-[#1E293B] flex items-start gap-3">
            <ShieldCheck size={20} className="text-[#6FE7D1] shrink-0 mt-0.5" />
            <div className="space-y-1 text-xs text-[#94A3B8]">
              <div className="font-bold text-[#F8FAFC]">Upgradeable in-place from v1.3.0 / v1.4.1</div>
              <p>
                Signed with the permanent release certificate (RSA 4096-bit). Users upgrading from previous versions will keep all configured widget slots, styles, and custom city lists intact.
              </p>
            </div>
          </div>

          {/* Release Assets / Downloads */}
          <div className="space-y-3">
            <div className="text-xs font-bold uppercase tracking-wider text-[#9AA6C8]">
              Release Assets (v1.5.0)
            </div>

            <div className="space-y-2">
              <a
                href="/tzclock-v1.5.0-release.apk"
                download="tzclock-v1.5.0-release.apk"
                className="flex items-center justify-between p-3.5 rounded-2xl bg-[#141D30] hover:bg-[#1E2A44] border border-[#23314E] transition-all group"
              >
                <div className="flex items-center gap-3">
                  <Download size={18} className="text-[#6FE7D1]" />
                  <div>
                    <div className="text-sm font-bold text-[#F5F7FF] group-hover:text-[#6FE7D1]">
                      tzclock-v1.5.0-release.apk
                    </div>
                    <div className="text-[11px] text-[#8696B8] font-mono-digits">
                      APK · 4.8 MB · Signed with permanent keystore (v1.5.0)
                    </div>
                  </div>
                </div>
                <span className="text-xs font-bold bg-[#1C2840] text-[#6FE7D1] px-3 py-1 rounded-xl group-hover:bg-[#6FE7D1] group-hover:text-[#0B1220] transition-colors">
                  Download APK
                </span>
              </a>

              <a
                href="/tzclock-v1.5.0-release.zip"
                download="tzclock-v1.5.0-release.zip"
                className="flex items-center justify-between p-3.5 rounded-2xl bg-[#141D30] hover:bg-[#1E2A44] border border-[#23314E] transition-all group"
              >
                <div className="flex items-center gap-3">
                  <Github size={18} className="text-[#9AA6C8]" />
                  <div>
                    <div className="text-sm font-bold text-[#F5F7FF] group-hover:text-[#6FE7D1]">
                      Source code (v1.5.0.zip)
                    </div>
                    <div className="text-[11px] text-[#8696B8]">
                      Complete source code tree for GitHub Release v1.5.0
                    </div>
                  </div>
                </div>
                <span className="text-xs font-semibold text-[#9AA6C8]">zip</span>
              </a>
            </div>
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t border-[#1E2840] bg-[#0E1626] flex items-center justify-between">
          <div className="flex items-center gap-2 text-xs text-[#8292B4]">
            <CheckCircle2 size={14} className="text-[#6FE7D1]" />
            <span>Tagged on branch `main` as `v1.5.0`</span>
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
                In-App Update Center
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
